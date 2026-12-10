package nl.timtoys.corruptedadventure.client.entity.warden.motion;

/**
 * Lets the model climb a step instead of popping up (MOTION MB-11, y-smoothing): with a step height of 1.5 the entity
 * goes up a block in a tick or two; the drawn height follows at most {@link #MAX_RISE} blocks per tick. Only upward
 * and only on the ground: a fall, a float or a teleport is followed at once.
 */
final class StepSmoother {
    /** Blocks per tick the model may rise while it catches up. */
    static final double MAX_RISE = 0.25;
    /** A jump up larger than this is a teleport, not a step. */
    static final double SNAP = 2.0;

    private StepSmoother() {
    }

    /** The drawn height after {@code dt} ticks, from the drawn height before and the entity's real one. */
    static double follow(double drawn, double actual, double dt, boolean onGround) {
        double rise = actual - drawn;
        if (!onGround || rise <= 0.0 || rise > SNAP) {
            return actual;
        }
        return Math.min(actual, drawn + MAX_RISE * Math.max(0.0, dt));
    }
}
