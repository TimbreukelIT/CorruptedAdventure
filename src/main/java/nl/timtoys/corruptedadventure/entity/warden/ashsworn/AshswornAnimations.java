package nl.timtoys.corruptedadventure.entity.warden.ashsworn;

import software.bernie.geckolib.animation.RawAnimation;

/** The animations of {@code ashsworn.animation.json} (tools/textures/ashsworn_animations.py) and their controllers. */
public final class AshswornAnimations {
    public static final String BODY = "body";
    public static final String ACTIONS = "actions";
    public static final String CLOAK = "cloak";
    public static final String HATCH = "hatch";

    public static final RawAnimation SLEEP = loop("sleep");
    public static final RawAnimation AWAKEN = hold("awaken");
    public static final RawAnimation IDLE = loop("idle");
    public static final RawAnimation WALK = loop("walk");
    public static final RawAnimation DEATH = hold("death");
    public static final RawAnimation SWEEP = once("sweep");
    public static final RawAnimation SLAM = once("slam");
    public static final RawAnimation GRAB = once("grab");
    public static final RawAnimation PLANT = once("plant");
    public static final RawAnimation ROAR = once("roar");
    public static final RawAnimation CLOAK_CALM = loop("cloak");
    public static final RawAnimation CLOAK_WILD = loop("cloak_wild");
    public static final RawAnimation CLOAK_RISE = hold("cloak_rise");
    public static final RawAnimation HATCH_OPEN = hold("hatch_open");

    private AshswornAnimations() {
    }

    private static RawAnimation loop(String name) {
        return RawAnimation.begin().thenLoop("animation.ashsworn." + name);
    }

    private static RawAnimation once(String name) {
        return RawAnimation.begin().thenPlay("animation.ashsworn." + name);
    }

    private static RawAnimation hold(String name) {
        return RawAnimation.begin().thenPlayAndHold("animation.ashsworn." + name);
    }
}
