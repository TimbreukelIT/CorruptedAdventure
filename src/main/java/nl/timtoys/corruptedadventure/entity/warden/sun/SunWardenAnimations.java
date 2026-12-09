package nl.timtoys.corruptedadventure.entity.warden.sun;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The animations in {@code animations/entity/sun_warden.animation.json} (source {@code art/blockbench/sun_warden.bbmodel}),
 * in the MOTION MB-8 layout: the body controller plays the state's clip and every clip the server triggers (attacks,
 * stagger, rise, phase breaks, death); two overlays keep what the body never keys: the ambient loop the disc, shards,
 * mantle, sand swirl and the orb's spin, the guard the lower arms over the seal heart.
 */
final class SunWardenAnimations {
    static final String AMBIENT = "ambient";
    static final String GUARD = "guard";
    static final String SWEEP = "sweep";
    static final String SWEEP_RAGE = "sweep_rage";
    static final String SWEEP_RETURN = "sweep_return";
    static final String THROW = "throw";
    static final String SPIKES = "spikes";
    static final String STORM_CALL = "storm_call";
    static final String REAR_STRIKE = "rear_strike";
    static final String LUNGE_SWEEP = "lunge_sweep";
    static final String STAGGER_IN = "stagger_in";
    static final String RISE = "rise";
    static final String PHASE_2 = "phase_2";
    static final String PHASE_3 = "phase_3";
    static final String WALK_CLIP = "walk";

    static final RawAnimation STATUE = RawAnimation.begin().thenLoop("statue");
    static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    static final RawAnimation WALK = RawAnimation.begin().thenLoop(WALK_CLIP);
    static final RawAnimation STUNNED = RawAnimation.begin().thenLoop("stunned");
    static final RawAnimation WAKE = RawAnimation.begin().thenPlayAndHold("wake");
    static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");
    static final RawAnimation AMBIENT_LOOP = RawAnimation.begin().thenLoop("ambient");
    static final RawAnimation HEART_OPEN = RawAnimation.begin().thenLoop("heart_open");

    private SunWardenAnimations() {
    }
}
