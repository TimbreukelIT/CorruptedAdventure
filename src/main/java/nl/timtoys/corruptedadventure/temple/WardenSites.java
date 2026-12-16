package nl.timtoys.corruptedadventure.temple;

import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelHeightAccessor;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.LevelResource;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.server.ServerAboutToStartEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.ring.RingLayout;
import org.jetbrains.annotations.Nullable;

import java.nio.file.Path;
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
     * What is known of the running world: its seed, its stored spots, the search of each kind's spot (one per kind;
     * whoever asks while it runs waits for it) and the heights of its overworld's terrain. A search keeps the world it
     * was started for, and heights are remembered by the terrain they were asked of, not by seed: a thread of a world
     * that just closed, a sweep or another dimension never fills the running world's memory or file, even when the
     * next world has the same seed (and other ring settings).
     */
    private static final class Known {
        final long seed;
        final WardenSiteStore store;
        final Map<WardenKind, CompletableFuture<SiteSpot>> spots = new ConcurrentHashMap<>();
        final Map<Long, Integer> surface = new ConcurrentHashMap<>();
        final Map<Long, Integer> floor = new ConcurrentHashMap<>();
        /** The overworld's terrain, whose heights are remembered; null until the overworld loads. */
        @Nullable
        volatile RandomState terrain;

        Known(long seed, WardenSiteStore store) {
            this.seed = seed;
            this.store = store;
        }
    }

    /** Null without a running server. */
    @Nullable
    private static volatile Known world;

    private WardenSites() {
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener((ServerAboutToStartEvent event) -> {
            MinecraftServer server = event.getServer();
            started(server.getWorldData().worldGenOptions().seed(), server.getWorldPath(LevelResource.ROOT));
        });
        // HIGH: before DungeonPreparation (LOW) starts the searches that ask the heights.
        gameBus.addListener(EventPriority.HIGH, (LevelEvent.Load event) -> {
            if (event.getLevel() instanceof ServerLevel level && Level.OVERWORLD.equals(level.dimension())) {
                overworldLoaded(level.getChunkSource().randomState());
            }
        });
        gameBus.addListener((ServerStoppedEvent event) -> stopped());
    }

    /** A world of {@code seed} starts, saved in {@code worldRoot}. */
    static void started(long seed, Path worldRoot) {
        world = new Known(seed, WardenSiteStore.open(worldRoot, seed));
    }

    /** The running world's overworld has this terrain. */
    static void overworldLoaded(RandomState terrain) {
        Known known = world;
        if (known != null) {
            known.terrain = terrain;
        }
    }

    static void stopped() {
        Known known = world;
        world = null;
        if (known != null) {
            known.store.close();
        }
    }

    /** Whether {@code seed} is the running world's: only its spots are remembered (its heights: {@link #remembers}). */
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
        return prepare(kind, new SpotContext(kind, overworld.getSeed(), RingLayout.current(), overworld), executor);
    }

    /** As {@link #prepare(WardenKind, ServerLevel, Executor)}, with the search's context made. */
    static CompletableFuture<SiteSpot> prepare(WardenKind kind, SpotContext context, Executor executor) {
        Known known = world;
        if (known == null || known.seed != context.seed()) {
            throw new IllegalStateException("No running world of seed " + context.seed());
        }
        CompletableFuture<SiteSpot> spot = known.spots.get(kind);
        return spot != null ? spot : search(known, kind, context, executor);
    }

    private static CompletableFuture<SiteSpot> search(Known known, WardenKind kind, SpotContext context, Executor executor) {
        CompletableFuture<SiteSpot> mine = new CompletableFuture<>();
        CompletableFuture<SiteSpot> other = known.spots.putIfAbsent(kind, mine);
        if (other != null) {
            return other;
        }
        try {
            executor.execute(() -> {
                try {
                    // This search's own world's store, whichever world runs by the time the spot is found.
                    SiteSpot spot = known.store.get(kind);
                    if (spot == null) {
                        spot = kind.temple().locate(context);
                        known.store.put(kind, spot);
                    }
                    mine.complete(spot);
                } catch (Throwable e) {
                    abandon(known, kind, mine, e);
                }
            });
        } catch (Throwable e) {
            // No thread to search on: left in place, everyone who asks for this spot would wait for ever.
            abandon(known, kind, mine, e);
        }
        return mine;
    }

    /** A search that failed: the next one to ask searches again, as it would have without this search. */
    private static void abandon(Known known, WardenKind kind, CompletableFuture<SiteSpot> search, Throwable error) {
        known.spots.remove(kind, search);
        search.completeExceptionally(error);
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

    /** Whether heights of {@code terrain} are remembered: only of the running world's overworld. */
    public static boolean remembers(@Nullable RandomState terrain) {
        Known known = world;
        return known != null && terrain != null && known.terrain == terrain;
    }

    /**
     * The generator's height of a column of {@code terrain}, asked once per running world if it is that world's
     * overworld ({@code OCEAN_FLOOR_WG} apart from the surface); of any other terrain asked every time.
     */
    public static int sampled(@Nullable RandomState terrain, Heightmap.Types type, int x, int z, IntSupplier generator) {
        Known known = world;
        if (known == null || terrain == null || known.terrain != terrain) {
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
