package nl.timtoys.corruptedadventure.dungeon.plan;

import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import nl.timtoys.corruptedadventure.temple.HeightContext;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.WardenSites;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * The natural terrain from the chunk generator, asked on a raster of {@value #STEP} blocks and interpolated between:
 * a block or two off on rough ground, cheap enough for an embedding (a few hundred questions). The running world's probe
 * shares the height cache of {@link WardenSites} (the temples ask the same columns); one for another seed keeps its
 * own.
 */
public final class GeneratorProbe implements TerrainProbe {
    private static final int STEP = 8;

    private final WardenSite anchor;
    private final HeightContext heights;
    /** The world whose shared heights are asked; unused with a memory of its own. */
    private final long seed;
    private final Map<Long, Integer> surface;
    private final Map<Long, Integer> floor;

    private GeneratorProbe(WardenSite anchor, HeightContext heights, long seed, boolean shared) {
        this.anchor = anchor;
        this.heights = heights;
        this.seed = seed;
        this.surface = shared ? null : new ConcurrentHashMap<>();
        this.floor = shared ? null : new ConcurrentHashMap<>();
    }

    /**
     * For the world of {@code seed}: the generator's heights are remembered per running world
     * ({@link WardenSites#sampled}); for another seed only by this probe.
     */
    public static GeneratorProbe of(WardenSite anchor, HeightContext heights, long seed) {
        return new GeneratorProbe(anchor, heights, seed, WardenSites.isCurrent(seed));
    }

    /** For a seed whose terrain is not the running world's (a sweep): its own memory. */
    public static GeneratorProbe isolated(WardenSite anchor, HeightContext heights) {
        return new GeneratorProbe(anchor, heights, 0L, false);
    }

    @Override
    public int surface(int x, int z) {
        return interpolate(x, z, Heightmap.Types.WORLD_SURFACE_WG);
    }

    @Override
    public int floor(int x, int z) {
        return interpolate(x, z, Heightmap.Types.OCEAN_FLOOR_WG);
    }

    private int interpolate(int x, int z, Heightmap.Types type) {
        BlockPos world = anchor.world(x, 0, z);
        int x0 = Math.floorDiv(world.getX(), STEP) * STEP;
        int z0 = Math.floorDiv(world.getZ(), STEP) * STEP;
        double height = Mth.lerp2((world.getX() - x0) / (double) STEP, (world.getZ() - z0) / (double) STEP,
                sample(type, x0, z0), sample(type, x0 + STEP, z0), sample(type, x0, z0 + STEP),
                sample(type, x0 + STEP, z0 + STEP));
        return (int) Math.round(height) - anchor.origin().getY();
    }

    private int sample(Heightmap.Types type, int x, int z) {
        boolean surfaceType = type == Heightmap.Types.WORLD_SURFACE_WG;
        if (surface == null) {
            return WardenSites.sampled(seed, type, x, z, () -> surfaceType ? heights.surface(x, z) : heights.floor(x, z));
        }
        Map<Long, Integer> cache = surfaceType ? surface : floor;
        long key = ChunkPos.asLong(x, z);
        Integer known = cache.get(key);
        if (known == null) {
            known = surfaceType ? heights.surface(x, z) : heights.floor(x, z);
            cache.put(key, known);
        }
        return known;
    }
}
