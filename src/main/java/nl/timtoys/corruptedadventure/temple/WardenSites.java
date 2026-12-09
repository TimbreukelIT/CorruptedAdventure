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
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.ring.RingLayout;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.IntSupplier;

/**
 * The natural place of each temple of the running world: a pure function of the seed, the ring layout and the temple
 * design, so worldgen, the arena and (phase 5) the warden compass agree. A world remembers what was found
 * ({@link WardenSiteStore}), so a slow locator runs once per world and not after every start.
 */
public final class WardenSites {
    private static final Map<WardenKind, SiteSpot> SPOTS = new ConcurrentHashMap<>();
    private static final Map<Long, Integer> SURFACE = new ConcurrentHashMap<>();
    private static final Map<Long, Integer> FLOOR = new ConcurrentHashMap<>();
    /** One search per kind at a time: the other worldgen threads wait for it instead of repeating it. */
    private static final Object[] LOCKS = new Object[WardenKind.values().length];

    static {
        for (int i = 0; i < LOCKS.length; i++) {
            LOCKS[i] = new Object();
        }
    }

    private WardenSites() {
    }

    public static void register(IEventBus gameBus) {
        WardenSiteStore.register(gameBus);
        gameBus.addListener((ServerStoppedEvent event) -> {
            SPOTS.clear();
            SURFACE.clear();
            FLOOR.clear();
        });
    }

    /** The column and front of the temple of {@code kind}. Thread-safe. */
    public static SiteSpot spot(WardenKind kind, long seed) {
        SiteSpot known = SPOTS.get(kind);
        if (known != null) {
            return known;
        }
        // Not computeIfAbsent: a locator may take a while, and must not block the map for the other kinds.
        synchronized (LOCKS[kind.ordinal()]) {
            known = SPOTS.get(kind);
            if (known == null) {
                known = WardenSiteStore.get(kind, seed);
                if (known == null) {
                    known = kind.temple().locate(new SpotContext(kind, seed, RingLayout.current()));
                    WardenSiteStore.put(kind, seed, known);
                }
                SPOTS.put(kind, known);
            }
        }
        return known;
    }

    /** The generator's height of a column, asked once per world ({@code OCEAN_FLOOR_WG} apart from the surface). */
    public static int sampled(Heightmap.Types type, int x, int z, IntSupplier generator) {
        Map<Long, Integer> cache = type == Heightmap.Types.OCEAN_FLOOR_WG ? FLOOR : SURFACE;
        long key = ChunkPos.asLong(x, z);
        Integer known = cache.get(key);
        if (known == null) {
            known = generator.getAsInt();
            cache.put(key, known);
        }
        return known;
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
