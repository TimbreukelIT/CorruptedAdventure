package nl.timtoys.corruptedadventure.entity.warden.sun;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The animations in {@code animations/entity/sun_warden.animation.json}: the body loop follows the synced state, the
 * server triggers the attacks, the ambient controller keeps the disc and the storm turning, the guard controller opens
 * the lower arms when the seal heart lies bare.
 */
final class SunWardenAnimations {
    static final String BODY = "body";
    static final String ACTION = "action";
    static final String AMBIENT = "ambient";
    static final String GUARD = "guard";
    static final String SWEEP = "sweep";
    static final String THROW = "throw";
    static final String SPIKES = "spikes";
    static final String STORM_CALL = "storm_call";
    static final String ROAR = "roar";

    static final RawAnimation STATUE = RawAnimation.begin().thenLoop("statue");
    static final RawAnimation IDLE = RawAnimation.begin().thenLoop("idle");
    static final RawAnimation WALK = RawAnimation.begin().thenLoop("walk");
    static final RawAnimation STUNNED = RawAnimation.begin().thenLoop("stunned");
    static final RawAnimation WAKE = RawAnimation.begin().thenPlayAndHold("wake");
    static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("death");
    static final RawAnimation AMBIENT_LOOP = RawAnimation.begin().thenLoop("ambient");
    static final RawAnimation HEART_OPEN = RawAnimation.begin().thenLoop("heart_open");

    private SunWardenAnimations() {
    }
}
