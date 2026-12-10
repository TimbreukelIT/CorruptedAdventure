package nl.timtoys.corruptedadventure.entity.warden.unbound;

import nl.timtoys.corruptedadventure.entity.warden.motion.WardenControllers;
import software.bernie.geckolib.animation.RawAnimation;

/**
 * The Unbound Warden's clips ({@code animations/entity/unbound_warden.animation.json}, exported from
 * {@code art/blockbench/unbound_warden.bbmodel}). One {@code body} controller plays them all (MOTION MB-8): the statue,
 * the wake and the stance of the phase (standing, drifting, hanging) from the synced state, and the server's triggered
 * attacks and phase clips. The attacks of phases 2 and 3 are the standing clips moved onto the drifting ({@code _drift})
 * or hanging ({@code _sunk}) pose, so each starts and ends in the stance it is played from. Names here are trigger names
 * (the last segment of the clip name).
 */
public final class UnboundAnimations {
    public static final String BODY = WardenControllers.BODY;
    /** The overlay of the flinch on a doubled hit; it keys only bones and channels the body clips leave alone. */
    public static final String REACT = "react";
    public static final String PREFIX = "animation.unbound_warden.";

    public static final String SWEEP = "sweep";
    public static final String SWEEP_DRIFT = "sweep_drift";
    public static final String CHAIN_THROW = "chain_throw";
    public static final String CHAIN_THROW_DRIFT = "chain_throw_drift";
    public static final String CHAIN_THROW_SUNK = "chain_throw_sunk";
    public static final String MANTLE_SWEEP = "mantle_sweep";
    public static final String MANTLE_SWEEP_DRIFT = "mantle_sweep_drift";
    public static final String MANTLE_SWEEP_SUNK = "mantle_sweep_sunk";
    public static final String PLATE_THROW = "plate_throw";
    public static final String PLATE_THROW_DRIFT = "plate_throw_drift";
    public static final String PLATE_THROW_SUNK = "plate_throw_sunk";
    public static final String SLAM = "slam";
    public static final String UNBIND = "unbind";
    public static final String SINK = "sink";
    public static final String FLINCH = "flinch";

    static final RawAnimation DORMANT = loop("dormant");
    static final RawAnimation WAKE = RawAnimation.begin().thenPlayAndHold(PREFIX + "wake");
    static final RawAnimation IDLE = loop("idle");
    static final RawAnimation DRIFT = loop("drift");
    static final RawAnimation IDLE_SUNK = loop("idle_sunk");
    static final RawAnimation DEATH = RawAnimation.begin().thenPlayAndHold(PREFIX + "death");

    private UnboundAnimations() {
    }

    private static RawAnimation loop(String name) {
        return RawAnimation.begin().thenLoop(PREFIX + name);
    }

    static RawAnimation once(String name) {
        return RawAnimation.begin().thenPlay(PREFIX + name);
    }
}
