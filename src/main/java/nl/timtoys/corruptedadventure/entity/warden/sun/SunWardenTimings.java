package nl.timtoys.corruptedadventure.entity.warden.sun;

import nl.timtoys.corruptedadventure.entity.warden.motion.WardenControllers;

/**
 * Ticks of the Sun Warden's clips that are not attacks (those are {@link SunWardenMotion}'s specs). The clips come from
 * {@code art/blockbench/sun_warden.bbmodel}; the break ticks are marked there too.
 */
public final class SunWardenTimings {
    public static final int WAKE = 60;
    /** The statue's crust is gone from this tick of the awakening on. */
    public static final int WAKE_CRUMBLE = 24;
    public static final int DEATH = 60;
    /** {@code phase_2} and {@code phase_3}; they blend in like every interrupter. */
    public static final int PHASE_CLIP = 60;
    /** Ticks from the phase change to the end of its clip: no attacks, no damage. */
    public static final int PHASE_CHANGE = WardenControllers.INTERRUPT_BLEND + PHASE_CLIP;
    /** The glaive hits the floor in {@code phase_2}: the new skin, the dunes and the falling pillars start here. */
    public static final int DUNE_BREAK = WardenControllers.INTERRUPT_BLEND + 22;
    /** The disc breaks in {@code phase_3}: the white eyes and the storm start here. */
    public static final int SUN_BREAK = WardenControllers.INTERRUPT_BLEND + 18;
    /** The roar of {@code phase_2} and of {@code phase_3} (its mouth opens; it shakes to tick 52). */
    public static final int DUNE_ROAR = WardenControllers.INTERRUPT_BLEND + 34;
    public static final int SUN_ROAR = WardenControllers.INTERRUPT_BLEND + 30;
    /** {@code rise} after a stun, blend included: no attacks and no walking until it stands. */
    public static final int RISE = WardenControllers.INTERRUPT_BLEND + 20;

    private SunWardenTimings() {
    }
}
