package nl.timtoys.corruptedadventure.client.entity.warden.motion;

import nl.timtoys.corruptedadventure.entity.warden.motion.SpringChain;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenRig;

import java.util.List;

/**
 * The starting values of the wardens' spring chains (MOTION MB-11), so the four rigs begin alike; a warden's stream
 * tunes its own with a {@link SpringChain} of its own. Units as in {@link SpringChain}: stiffness per tick², damping
 * the share lost per tick, lag in ticks, drives in degrees per (degree/tick × block) and per block/tick².
 */
public final class Springs {
    private Springs() {
    }

    /**
     * A strip of heavy cloth (mantle, cloak, veil): slow (a swing of about 28 ticks), well damped, its end a beat and a
     * half behind per bone, at most 12° per bone; the clip can fade it with {@link WardenRig#CTRL_CLOTH}.
     */
    public static SpringChain cloth(List<String> bones) {
        return new SpringChain(bones, 0.05F, 0.12F, 1.5F, 0.5F, 300.0F, 12.0F, WardenRig.CTRL_CLOTH);
    }

    /** {@link #cloth} for a long, heavy mantle that hangs to the ground: slower, more behind per bone. */
    public static SpringChain heavyCloth(List<String> bones) {
        return new SpringChain(bones, 0.035F, 0.1F, 2.0F, 0.4F, 260.0F, 10.0F, WardenRig.CTRL_CLOTH);
    }

    /** Something that hangs on a chain or hook (lantern, jug): swings longer and further, always on. */
    public static SpringChain pendulum(List<String> bones) {
        return new SpringChain(bones, 0.07F, 0.06F, 1.0F, 0.6F, 400.0F, 18.0F, null);
    }
}
