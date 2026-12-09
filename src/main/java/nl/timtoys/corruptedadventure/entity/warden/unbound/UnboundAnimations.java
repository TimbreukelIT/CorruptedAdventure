package nl.timtoys.corruptedadventure.entity.warden.unbound;

import software.bernie.geckolib.animation.RawAnimation;

/**
 * The Unbound Warden's animations ({@code animations/entity/unbound_warden.animation.json}, written by
 * tools/textures/unbound_warden_animations.py). The body controller picks the statue, the wake, a stance or death from
 * the synced state and phase; the server triggers attacks and phase changes on the action controller.
 */
public final class UnboundAnimations {
    public static final String BODY = "body";
    public static final String ACTION = "action";
    public static final String SWEEP = "sweep";
    public static final String CHAIN_THROW = "chain_throw";
    public static final String MANTLE_SWEEP = "mantle_sweep";
    public static final String PLATE_THROW = "plate_throw";
    public static final String UNBIND = "unbind";
    public static final String SINK = "sink";
    public static final String SLAM = "slam";

    static final RawAnimation DORMANT = loop("dormant");
    static final RawAnimation WAKE = RawAnimation.begin().thenPlayAndHold("animation.unbound_warden.wake");
    static final RawAnimation IDLE = loop("idle");
    static final RawAnimation IDLE_SUNK = loop("idle_sunk");
    static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold("animation.unbound_warden.death");

    private UnboundAnimations() {
    }

    private static RawAnimation loop(String name) {
        return RawAnimation.begin().thenLoop("animation.unbound_warden." + name);
    }

    static RawAnimation once(String name) {
        return RawAnimation.begin().thenPlay("animation.unbound_warden." + name);
    }
}
