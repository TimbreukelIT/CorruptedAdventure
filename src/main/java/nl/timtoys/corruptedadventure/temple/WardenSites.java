package nl.timtoys.corruptedadventure.temple;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.ring.RingLayout;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executor;
import java.util.function.IntSupplier;

/**
 * The natural place of each temple of the running world: a pure function of the seed, the ring layout and the temple
 * design, so worldgen, the arena and (phase 5) the warden compass agree. A world remembers what was found
 * ({@link WardenSiteStore}), so a slow locator runs once per world and not after every start.
 */
public final class WardenSites {
    /**
     * What is known of the running world: its seed, the search of each kind's spot (one per kind; whoever asks while it
     * runs waits for it) and the generator's heights. Another seed (a worker of a world that just closed, a sweep) is
     * answered without it, so it never fills the running world's memory with another terrain.
     */
    private record Known(long seed, Map<WardenKind, CompletableFuture<SiteSpot>> spots, Map<Long, Integer> surface,
                         Map<Long, Integer> floor) {
        Known(long seed) {
            this(seed, new ConcurrentHashMap<>(), new ConcurrentHashMap<>(), new ConcurrentHashMap<>());
        }
    }

    /** Null without a running server. */
    @Nullable
    private static volatile Known world;

    private WardenSites() {
    }

    public static void register(IEventBus gameBus) {
        WardenSiteStore.register(gameBus);
        gameBus.addListener((ServerAboutToStartEvent event) ->
                world = new Known(event.getServer().getWorldData().worldGenOptions().seed()));
        gameBus.addListener((ServerStoppedEvent event) -> world = null);
    }

    /** Whether {@code seed} is the running world's: only its spots and heights are remembered. */
    public static boolean isCurrent(long seed) {
        Known known = world;
        return known != null && known.seed == seed;
    }

    /** The column and front of the temple of {@code kind}. Thread-safe; waits while another thread searches it. */
    public static SiteSpot spot(WardenKind kind, long seed) {
        Known known = world;
        if (known == null || known.seed != seed) {
            return kind.temple().locate(new SpotContext(kind, seed, RingLayout.current()));
        }
        CompletableFuture<SiteSpot> spot = known.spots.get(kind);
        if (spot == null) {
            spot = search(known, kind, new SpotContext(kind, seed, RingLayout.current()), Runnable::run);
        }
        return await(spot);
    }

    /**
     * Starts the search of {@code kind}'s spot in the running world on {@code executor}, unless it is known or under
     * way. Whoever asks for the spot afterwards waits for this search instead of making its own. Server thread, before
     * the overworld's first chunk.
     */
    public static CompletableFuture<SiteSpot> prepare(WardenKind kind, ServerLevel overworld, Executor executor) {
        long seed = overworld.getSeed();
        Known known = world;
        if (known == null || known.seed != seed) {
            throw new IllegalStateException("No running world of seed " + seed);
        }
        CompletableFuture<SiteSpot> spot = known.spots.get(kind);
        return spot != null ? spot : search(known, kind, new SpotContext(kind, seed, RingLayout.current(), overworld), executor);
    }

    private static CompletableFuture<SiteSpot> search(Known known, WardenKind kind, SpotContext context, Executor executor) {
        CompletableFuture<SiteSpot> mine = new CompletableFuture<>();
        CompletableFuture<SiteSpot> other = known.spots.putIfAbsent(kind, mine);
        if (other != null) {
            return other;
        }
        executor.execute(() -> {
            try {
                SiteSpot spot = WardenSiteStore.get(kind, known.seed);
                if (spot == null) {
                    spot = kind.temple().locate(context);
                    WardenSiteStore.put(kind, known.seed, spot);
                }
                mine.complete(spot);
            } catch (Throwable e) {
                // The next one to ask searches again, as it would have without this search.
                known.spots.remove(kind, mine);
                mine.completeExceptionally(e);
            }
        });
        return mine;
    }

    /** The value of a search, its own exception rethrown as the caller would have seen it searching itself. */
    public static <T> T await(CompletableFuture<T> future) {
        try {
            return future.join();
        } catch (CompletionException e) {
            if (e.getCause() instanceof RuntimeException runtime) {
                throw runtime;
            }
            if (e.getCause() instanceof Error error) {
                throw error;
            }
            throw e;
        }
    }

    /**
     * The generator's height of a column of the world of {@code seed}, asked once per running world
     * ({@code OCEAN_FLOOR_WG} apart from the surface); for another seed asked every time.
     */
    public static int sampled(long seed, Heightmap.Types type, int x, int z, IntSupplier generator) {
        Known known = world;
        if (known == null || known.seed != seed) {
            return generator.getAsInt();
        }
        Map<Long, Integer> cache = type == Heightmap.Types.OCEAN_FLOOR_WG ? known.floor : known.surface;
        long key = ChunkPos.asLong(x, z);
        Integer height = cache.get(key);
        if (height == null) {
            height = generator.getAsInt();
            cache.put(key, height);
        }
        return height;
    }

    /**
     * Whether the column lies within {@code margin} blocks of a temple's {@link TempleDesign#treeClearance()}, so
     * worldgen keeps trees away. Thread-safe.
     */
    public static boolean keptClear(long seed, int x, int z, int margin) {
        for (WardenKind kind : WardenKind.values()) {
            SiteSpot spot = spot(kind, seed);
            if (Math.abs(x - spot.x()) > TempleLayout.MAX_REACH + margin || Math.abs(z - spot.z()) > TempleLayout.MAX_REACH + margin) {
                continue;
            }
            BoundingBox box = new WardenSite(new BlockPos(spot.x(), 0, spot.z()), spot.facing()).world(kind.temple().treeClearance());
            if (Math.hypot(Math.max(0, Math.max(box.minX() - x, x - box.maxX())),
                    Math.max(0, Math.max(box.minZ() - z, z - box.maxZ()))) <= margin) {
                return true;
            }
        }
        return false;
    }

    public static WardenSite site(WardenKind kind, long seed, ChunkGenerator generator, RandomState random,
                                  LevelHeightAccessor heights) {
        SiteSpot spot = spot(kind, seed);
        int y = kind.temple().originY(new HeightContext(spot, generator, random, heights));
        return new WardenSite(new BlockPos(spot.x(), y, spot.z()), spot.facing());
    }

    public static WardenSite site(WardenKind kind, ServerLevel overworld) {
        return site(kind, overworld.getSeed(), overworld.getChunkSource().getGenerator(),
                overworld.getChunkSource().randomState(), overworld);
    }
}
