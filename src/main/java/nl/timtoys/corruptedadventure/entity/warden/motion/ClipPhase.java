package nl.timtoys.corruptedadventure.entity.warden.motion;

/**
 * The time of one clip (MOTION MB-8): it grows with the render tick times the speed, and never counts a stretch twice.
 * While the game is frozen the partial tick stays at 1.0 and then falls back to the rest; only time past the furthest
 * tick seen counts, else every {@code /tick step} would run the clip a tick ahead.
 */
public final class ClipPhase {
    private double phase;
    private double last = Double.NaN;

    /** A new clip at render tick {@code tick}, already {@code start} ticks in. */
    public double restart(double tick, double start) {
        last = tick;
        phase = start;
        return phase;
    }

    /** On to render tick {@code tick} at {@code speed}; the clip time. */
    public double advance(double tick, double speed) {
        if (Double.isNaN(last)) {
            last = tick;
        } else if (tick > last) {
            phase += (tick - last) * speed;
            last = tick;
        }
        return phase;
    }

    /** The clip time it last returned. */
    public double time() {
        return phase;
    }
}
