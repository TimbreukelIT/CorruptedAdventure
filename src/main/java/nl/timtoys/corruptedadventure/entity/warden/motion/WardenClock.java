package nl.timtoys.corruptedadventure.entity.warden.motion;

/**
 * The clip clock of the warden controllers (MOTION MB-8): pure and unit-testable.
 * <p>
 * GeckoLib only advances a controller while the entity renders. A warden behind the player would start its attack at
 * frame 0 when it comes into view, while the server already counts. So a triggered clip starts at the ticks the server
 * is already into it, counted from the moment the client got the trigger.
 */
public final class WardenClock {
    /** No trigger waiting. */
    public static final int NO_TRIGGER = -1;
    /** Events further than this behind the clip time were jumped over by a catch-up and are not played. */
    public static final double STALE_TICKS = 2.0;

    private WardenClock() {
    }

    /**
     * Clip time at the first frame of a triggered clip: the client ticks since the trigger came in, minus the blend in
     * front of it; never negative, and 0 without a trigger.
     */
    public static double catchUp(int now, int triggerTick, int blendIn) {
        if (triggerTick < 0) {
            return 0.0;
        }
        return Math.max(0, now - triggerTick - Math.max(0, blendIn));
    }

    /** Whether a keyframe event at {@code keyTick} is a leftover of a catch-up at clip time {@code clipTick}. */
    public static boolean isStale(double keyTick, double clipTick) {
        return clipTick - keyTick > STALE_TICKS;
    }
}
