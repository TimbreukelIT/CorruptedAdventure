package nl.timtoys.corruptedadventure.temple.blend;

import net.minecraft.util.Mth;
import net.minecraft.world.level.levelgen.RandomSupport;

/** Seeded value noise for the blend: pure per position, values in [0, 1). */
public record BlendNoise(long seed) {
    /** One independent value per block column; {@code salt} tells uses apart. */
    public double hash(int x, int z, int salt) {
        long mixed = RandomSupport.mixStafford13(seed + salt * 0x9E3779B97F4A7C15L);
        mixed = RandomSupport.mixStafford13(mixed ^ (x * 0x632BE59BD9B4E019L) ^ Long.rotateLeft(z * 0x8CB92BA72F3D8DD7L, 32));
        return (mixed >>> 11) * 0x1.0p-53;
    }

    /** Smooth noise with features of about {@code scale} blocks. */
    public double at(int x, int z, double scale, int salt) {
        double px = x / scale;
        double pz = z / scale;
        int x0 = Mth.floor(px);
        int z0 = Mth.floor(pz);
        double tx = Mth.smoothstep(px - x0);
        double tz = Mth.smoothstep(pz - z0);
        return Mth.lerp2(tx, tz, hash(x0, z0, salt), hash(x0 + 1, z0, salt), hash(x0, z0 + 1, salt), hash(x0 + 1, z0 + 1, salt));
    }
}
