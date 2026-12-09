package nl.timtoys.corruptedadventure.entity.warden.motion;

import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;

/**
 * What a warden fills in per attack (MOTION MB-1); the runner does the timing, the turning and the root motion. All ticks
 * are clip time (runner ticks minus the spec's blend); nothing is called during the blend except {@link #begin}.
 * Hit shapes and effects stay with the warden.
 */
public interface WardenMoves<W extends SealWarden> {
    /** The attack starts (the clip is triggered). */
    default void begin(W warden, WardenAttackSpec spec) {
    }

    /** Every tick before the damage window: the telegraph (server particles, sounds). */
    default void tell(W warden, int t) {
    }

    /** At the lock: the aim is final; freeze the telegraph (a glint, a short sound). */
    default void lock(W warden, float aimYaw) {
    }

    /**
     * Every tick of the damage window: the hit area of this moment, so the window follows the blade.
     *
     * @param index 0 on the first damage tick, then 1, 2, ...
     */
    void land(W warden, int t, int index);

    /**
     * Root motion of tick {@code t} in blocks, local to the aim: x to its left, z forward, y ignored. The runner moves
     * it with collisions, inside the arena, and stops the steps of this attack at the first blocked one.
     */
    default Vec3 step(W warden, int t) {
        return Vec3.ZERO;
    }

    /** It ended: {@code completed} false when it was broken off. */
    default void end(W warden, boolean completed) {
    }
}
