package nl.timtoys.corruptedadventure.entity.warden.motion;

import net.minecraft.util.Mth;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;

/**
 * Chooses the gait clip with hysteresis (MOTION MB-5), from how its legs move ({@code walkAnimation}, made from the
 * position change, so it also works when it glides) and how its body turns, not from its velocity. A plain field of the
 * warden; only the client's predicate reads it.
 */
public final class GaitTracker {
    /** Walking starts above this leg speed and stops below {@link #WALK_OFF}. */
    static final float WALK_ON = 0.15F;
    static final float WALK_OFF = 0.08F;
    /** Turning on the spot above this many degrees a tick, and keeps turning down to {@link #TURN_OFF}. */
    static final float TURN_ON = 1.5F;
    static final float TURN_OFF = 0.75F;

    public enum Gait {
        STILL,
        WALK,
        /** Turning on the spot; yaw falls (counter-clockwise seen from above). */
        TURN_LEFT,
        /** Turning on the spot; yaw rises. */
        TURN_RIGHT
    }

    private Gait gait = Gait.STILL;

    /** Once a tick. */
    public Gait update(SealWarden warden) {
        gait = classify(gait, warden.walkAnimation.speed(), Mth.wrapDegrees(warden.yBodyRot - warden.yBodyRotO));
        return gait;
    }

    public Gait gait() {
        return gait;
    }

    static Gait classify(Gait previous, float limbSpeed, float yawSpeed) {
        boolean walking = limbSpeed > (previous == Gait.WALK ? WALK_OFF : WALK_ON);
        if (walking) {
            return Gait.WALK;
        }
        boolean turning = previous == Gait.TURN_LEFT || previous == Gait.TURN_RIGHT;
        if (Math.abs(yawSpeed) > (turning ? TURN_OFF : TURN_ON)) {
            return yawSpeed > 0.0F ? Gait.TURN_RIGHT : Gait.TURN_LEFT;
        }
        return Gait.STILL;
    }
}
