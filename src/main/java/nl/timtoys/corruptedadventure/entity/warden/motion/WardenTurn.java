package nl.timtoys.corruptedadventure.entity.warden.motion;

import net.minecraft.util.Mth;

/**
 * Turning with a capped speed and a capped change of speed (MOTION MB-2): a giant starts to turn, turns, and slows down
 * onto its target instead of snapping. Pure and unit-testable; the warden owns one and is the only one that sets its yaw.
 */
public final class WardenTurn {
    /** Closer than this and slow enough, it settles exactly on the target. */
    private static final float SETTLE_DEG = 0.5F;

    private float omega;

    /**
     * One tick of turning from {@code currentYaw} toward {@code targetYaw}.
     *
     * @return the new yaw; it never turns more than {@code maxDegPerTick} in a tick
     */
    public float step(float currentYaw, float targetYaw, float maxDegPerTick, float maxAccel) {
        float max = Math.max(0.0F, maxDegPerTick);
        float accel = Math.max(1.0E-3F, maxAccel);
        float delta = Mth.wrapDegrees(targetYaw - currentYaw);
        float distance = Math.abs(delta);
        if (distance <= SETTLE_DEG && Math.abs(omega) <= accel) {
            omega = 0.0F;
            return distance <= max ? Mth.wrapDegrees(targetYaw) : currentYaw;
        }
        // The fastest speed from which it still stops on the target, slowing by accel a tick (v + (v - a) + ... = d).
        float stoppable = (float) (accel * (Math.sqrt(0.25 + 2.0 * distance / accel) - 0.5));
        float desired = Math.copySign(Math.min(Math.min(max, stoppable), distance), delta);
        float next = Mth.clamp(omega + Mth.clamp(desired - omega, -accel, accel), -max, max);
        // Never past the target: a step that would cross it lands on it.
        if (delta >= 0.0F ? next > delta && next > 0.0F : next < delta && next < 0.0F) {
            next = delta;
        }
        omega = next;
        return Mth.wrapDegrees(currentYaw + next);
    }

    /** Degrees it turned in the last step (signed). */
    public float omega() {
        return omega;
    }

    /** It stands still: the next turn starts from rest. */
    public void stop() {
        omega = 0.0F;
    }
}
