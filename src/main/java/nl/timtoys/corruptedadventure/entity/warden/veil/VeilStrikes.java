package nl.timtoys.corruptedadventure.entity.warden.veil;

import net.minecraft.world.phys.Vec3;

/**
 * Plain geometry on the ground plane for The Veil Warden's arena (the pedestals' light, the flash and the slam); the
 * blades' paths are {@link VeilBlade}.
 */
public final class VeilStrikes {
    private VeilStrikes() {
    }

    /** Whether the two stand within {@code radius} of each other on the ground plane. */
    public static boolean near(Vec3 a, Vec3 b, double radius) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return dx * dx + dz * dz <= radius * radius;
    }
}
