package nl.timtoys.corruptedadventure.dungeon.field;

import net.minecraft.util.Mth;

/**
 * Smooth value noise between 0 and 1 for dungeon variation (weathering, wear, patches): a lattice of hashed values
 * every {@code scale} blocks, smoothly interpolated. Pure, cheap and thread-safe; the one noise new dungeon code uses.
 */
public final class DungeonNoise implements Field {
    private final long seed;
    private final double scale;

    public DungeonNoise(long seed, double scale) {
        this.seed = seed;
        this.scale = scale;
    }

    @Override
    public float at(int x, int y, int z) {
        double fx = x / scale;
        double fy = y / scale;
        double fz = z / scale;
        int x0 = Mth.floor(fx);
        int y0 = Mth.floor(fy);
        int z0 = Mth.floor(fz);
        double tx = smooth(fx - x0);
        double ty = smooth(fy - y0);
        double tz = smooth(fz - z0);
        double bottom = Mth.lerp2(tx, tz, value(x0, y0, z0), value(x0 + 1, y0, z0), value(x0, y0, z0 + 1),
                value(x0 + 1, y0, z0 + 1));
        double top = Mth.lerp2(tx, tz, value(x0, y0 + 1, z0), value(x0 + 1, y0 + 1, z0), value(x0, y0 + 1, z0 + 1),
                value(x0 + 1, y0 + 1, z0 + 1));
        return (float) Mth.lerp(ty, bottom, top);
    }

    /** A value between 0 and 1 for one block, no smoothing: for per-block choices. */
    public float hash(int x, int y, int z) {
        return value(x, y, z);
    }

    private float value(int x, int y, int z) {
        long h = Mth.getSeed(x, y, z) ^ seed;
        h = (h ^ (h >>> 33)) * 0xFF51AFD7ED558CCDL;
        h = (h ^ (h >>> 33)) * 0xC4CEB9FE1A85EC53L;
        h ^= h >>> 33;
        return (h >>> 40) / (float) (1L << 24);
    }

    private static double smooth(double t) {
        return t * t * (3.0 - 2.0 * t);
    }
}
