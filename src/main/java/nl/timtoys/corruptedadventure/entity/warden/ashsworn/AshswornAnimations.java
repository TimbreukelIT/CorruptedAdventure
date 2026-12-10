package nl.timtoys.corruptedadventure.entity.warden.ashsworn;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The animations in {@code animations/entity/ashsworn.animation.json} (source {@code art/blockbench/ashsworn.bbmodel}),
 * in the MOTION MB-8 layout: the body controller plays the state's clip and every clip the server triggers (attacks,
 * phase clips, death); two overlays key what the body never keys: the cloak's strips and the seal heart's hatch.
 * Trigger names are the last segment of the clip names.
 */
public final class AshswornAnimations {
    static final String PREFIX = "animation.ashsworn.";
    static final String CLOAK = "cloak";
    static final String HATCH = "hatch";

    public static final String SWEEP = "sweep";
    public static final String SLAM = "slam";
    public static final String GRAB = "grab";
    /** From the grab's haul straight up to the slam's apex, and the slam from there (phase 2 on). */
    public static final String GRAB_TO_SLAM = "grab_to_slam";
    /** The swing round his back at whoever keeps behind him (phase 2 on). */
    public static final String BACKHAND = "backhand";
    /** Phase 2: he recoils, then drives the sword into the floor with both hands and the channels break open. */
    public static final String PLANT = "plant";
    /** Phase 3: he recoils, tears at his breast and roars; the water gate breaks. */
    public static final String ROAR = "roar";

    static final RawAnimation SLEEP = loop("sleep");
    static final RawAnimation AWAKEN = hold("awaken");
    /** His fighting stance; every attack starts and ends in its pose. */
    static final RawAnimation STANCE = loop("idle");
    static final RawAnimation WALK = loop("walk");
    /** Phase 3: hunched, the sword dragging, shorter steps. */
    static final RawAnimation WALK_P3 = loop("walk_p3");
    static final RawAnimation TURN_LEFT = loop("turn_l");
    static final RawAnimation TURN_RIGHT = loop("turn_r");
    static final RawAnimation DEATH = hold("death");
    static final RawAnimation CLOAK_CALM = loop("cloak");
    static final RawAnimation CLOAK_WILD = loop("cloak_wild");
    static final RawAnimation CLOAK_RISE = hold("cloak_rise");
    static final RawAnimation HATCH_OPEN = hold("hatch_open");
    static final RawAnimation HATCH_CLOSE = once("hatch_close");

    private AshswornAnimations() {
    }

    /** A clip played once, by its trigger name. */
    static RawAnimation once(String name) {
        return RawAnimation.begin().thenPlay(PREFIX + name);
    }

    static RawAnimation hold(String name) {
        return RawAnimation.begin().thenPlayAndHold(PREFIX + name);
    }

    private static RawAnimation loop(String name) {
        return RawAnimation.begin().thenLoop(PREFIX + name);
    }
}
