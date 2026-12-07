package nl.timtoys.corruptedadventure.entity.warden.sun;

/** Ticks of the Sun Warden's animations; they match {@code tools/textures/sun_warden_animations.py}. */
public final class SunWardenTimings {
    public static final int WAKE = 60;
    /** The statue's crust is gone from this tick of the awakening on. */
    public static final int WAKE_CRUMBLE = 24;
    public static final int ROAR = 40;
    public static final int DEATH = 60;
    public static final int SWEEP = 44;
    public static final int SWEEP_HIT = 24;
    public static final int THROW = 40;
    public static final int THROW_RELEASE = 20;
    public static final int SPIKES = 40;
    public static final int SPIKES_STRIKE = 20;
    public static final int STORM_CALL = 60;
    public static final int STORM_GUST = 30;

    private SunWardenTimings() {
    }
}
