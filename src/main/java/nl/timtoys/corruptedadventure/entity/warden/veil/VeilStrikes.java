package nl.timtoys.corruptedadventure.entity.warden.veil;

import net.minecraft.world.phys.Vec3;

/**
 * The shapes of The Veil Warden's blows, as pure geometry on the ground plane. {@code facing} is a horizontal unit vector.
 */
public final class VeilStrikes {
    private VeilStrikes() {
    }

    /** Whether {@code target} stands within the arc of {@code halfAngle} degrees round {@code facing}. */
    public static boolean inArc(Vec3 from, Vec3 facing, Vec3 target, double radius, double halfAngle) {
        double dx = target.x - from.x;
        double dz = target.z - from.z;
        double distance = Math.sqrt(dx * dx + dz * dz);
        if (distance > radius) {
            return false;
        }
        if (distance < 1.5) {
            return true;
        }
        return (dx * facing.x + dz * facing.z) / distance >= Math.cos(Math.toRadians(halfAngle));
    }

    /** Whether {@code target} stands in the lane of {@code length} ahead, {@code halfWidth} to either side. */
    public static boolean inLane(Vec3 from, Vec3 facing, Vec3 target, double length, double halfWidth) {
        double dx = target.x - from.x;
        double dz = target.z - from.z;
        double ahead = dx * facing.x + dz * facing.z;
        double beside = Math.abs(dx * facing.z - dz * facing.x);
        return ahead >= -0.5 && ahead <= length && beside <= halfWidth;
    }

    /** Whether the two stand within {@code radius} of each other on the ground plane. */
    public static boolean near(Vec3 a, Vec3 b, double radius) {
        double dx = a.x - b.x;
        double dz = a.z - b.z;
        return dx * dx + dz * dz <= radius * radius;
    }
}
