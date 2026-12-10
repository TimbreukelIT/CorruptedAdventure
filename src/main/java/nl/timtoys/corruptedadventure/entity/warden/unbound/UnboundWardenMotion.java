package nl.timtoys.corruptedadventure.entity.warden.unbound;

import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenAttackSpec;

import java.util.List;
import java.util.stream.Stream;

/**
 * The Unbound Warden's attacks as the server times them (MOTION §3 M4), and where his sword and hands are on their
 * frames. The clips in {@code art/blockbench/unbound_warden.bbmodel} carry a {@code contact} marker on each spec's
 * first damage tick; {@code AnimationContactTest} and {@code anim_lint.py} keep the two together. Every attack has a
 * standing clip (phase 1), a drifting one (phase 2) and a hanging one (phase 3) where it is used there; the three share
 * their ticks. Public for those checks.
 */
public final class UnboundWardenMotion {
    /** The sword arc from his right across to his left: three sectors, 28 to 30 (phases 1 and 2). */
    public static final WardenAttackSpec SWEEP = WardenAttackSpec.of(UnboundAnimations.SWEEP, 48, 28, 48).window(30);
    public static final WardenAttackSpec SWEEP_DRIFT =
            WardenAttackSpec.of(UnboundAnimations.SWEEP_DRIFT, 48, 28, 48).window(30);
    /**
     * The chain leaves his left hand on 20 and runs out over 20 to 22; on 23 it pulls in whoever it caught. The aim
     * freezes on 13.
     */
    public static final WardenAttackSpec CHAIN = WardenAttackSpec.of(UnboundAnimations.CHAIN_THROW, 48, 20, 48).window(23);
    public static final WardenAttackSpec CHAIN_DRIFT =
            WardenAttackSpec.of(UnboundAnimations.CHAIN_THROW_DRIFT, 48, 20, 48).window(23);
    public static final WardenAttackSpec CHAIN_SUNK =
            WardenAttackSpec.of(UnboundAnimations.CHAIN_THROW_SUNK, 48, 20, 48).window(23);
    /** The mantle is flung on 30 and a ring of poison mist runs out from him (the wave outlives the clip). */
    public static final WardenAttackSpec MANTLE = WardenAttackSpec.of(UnboundAnimations.MANTLE_SWEEP, 60, 30, 60);
    public static final WardenAttackSpec MANTLE_DRIFT = WardenAttackSpec.of(UnboundAnimations.MANTLE_SWEEP_DRIFT, 60, 30, 60);
    public static final WardenAttackSpec MANTLE_SUNK = WardenAttackSpec.of(UnboundAnimations.MANTLE_SWEEP_SUNK, 60, 30, 60);
    /** A plate of his harness leaves his left hand on 20 (phases 2 and 3; the standing clip is their source). */
    public static final WardenAttackSpec PLATE = WardenAttackSpec.of(UnboundAnimations.PLATE_THROW, 40, 20, 40);
    public static final WardenAttackSpec PLATE_DRIFT = WardenAttackSpec.of(UnboundAnimations.PLATE_THROW_DRIFT, 40, 20, 40);
    public static final WardenAttackSpec PLATE_SUNK = WardenAttackSpec.of(UnboundAnimations.PLATE_THROW_SUNK, 40, 20, 40);
    /**
     * Phase 3: the sword comes down out of the pit on the mark, which grows from 30 to 32; it stays stuck in the platform
     * until 42 (the best moment for the seal lock).
     */
    public static final WardenAttackSpec SLAM = WardenAttackSpec.of(UnboundAnimations.SLAM, 56, 30, 56).window(32);

    /** Every attack spec, for the contact test. */
    public static final List<WardenAttackSpec> SPECS = List.of(SWEEP, SWEEP_DRIFT, CHAIN, CHAIN_DRIFT, CHAIN_SUNK, MANTLE,
            MANTLE_DRIFT, MANTLE_SUNK, PLATE, PLATE_DRIFT, PLATE_SUNK, SLAM);

    /** The clips the server triggers on the body controller (besides {@code death}). */
    public static final List<String> TRIGGERED = Stream.concat(SPECS.stream().map(WardenAttackSpec::clip),
            Stream.of(UnboundAnimations.UNBIND, UnboundAnimations.SINK)).toList();
    /** Every clip of the body controller (the state's and the triggered); the react overlay keys other channels. */
    public static final List<String> BODY_CLIPS = Stream.concat(
            Stream.of("dormant", "wake", "idle", "drift", "idle_sunk", "death"), TRIGGERED.stream()).toList();
    public static final List<String> REACT_CLIPS = List.of(UnboundAnimations.FLINCH);

    /*
     * Measured on the clips in Blockbench (the blade's point and the hilt, the left hand, per frame). Angles: degrees from
     * the aim, positive toward his left; distances and heights in blocks from his feet. Sector t runs from the point's
     * angle on t-1 to the one on t; its blade is the mean of the two frames. Remeasure after changing a clip.
     */

    /** {@link #SWEEP}, ticks 28, 29 and 30: low across his front, from behind his right to his left. */
    public static final List<SwordArc> SWEEP_ARCS = List.of(
            new SwordArc(-94.9F, -40.1F, 4.17F, 4.72F, 7.75F, 0.68F),
            new SwordArc(-40.1F, 14.5F, 4.16F, 4.95F, 7.68F, 0.74F),
            new SwordArc(14.5F, 68.5F, 3.98F, 5.08F, 7.42F, 0.99F));
    /** {@link #SWEEP_DRIFT}: the same arc drifting (he hangs higher and leans on). */
    public static final List<SwordArc> SWEEP_DRIFT_ARCS = List.of(
            new SwordArc(-89.2F, -36.6F, 4.36F, 5.02F, 8.34F, 1.34F),
            new SwordArc(-36.6F, 16.9F, 4.24F, 5.19F, 7.94F, 1.15F),
            new SwordArc(16.9F, 71.3F, 3.98F, 5.27F, 7.40F, 1.19F));
    /** How far the point reaches on the sweep, blocks from his middle. */
    public static final double SWEEP_REACH = 7.75;
    /** The height of a fighter the sweep is measured for (a player). */
    public static final double FIGHTER_HEIGHT = 1.8;
    /**
     * Standing: from here out the blade comes down to a fighter's head in every sector (nearer, it passes over them),
     * and out to here every sector still reaches.
     */
    public static final double SWEEP_INNER = SwordArc.innerEdge(SWEEP_ARCS, FIGHTER_HEIGHT);
    public static final double SWEEP_OUTER = SwordArc.outerEdge(SWEEP_ARCS);
    /** Drifting the same (he hangs higher, so the blade comes down farther out). */
    public static final double SWEEP_DRIFT_INNER = SwordArc.innerEdge(SWEEP_DRIFT_ARCS, FIGHTER_HEIGHT);
    public static final double SWEEP_DRIFT_OUTER = SwordArc.outerEdge(SWEEP_DRIFT_ARCS);
    /** Drifting, the sweep carries him at most this far forward into the blow (ticks 25-28). */
    public static final double SWEEP_DRIFT_STEP = 0.8;

    /** His left hand on the chain's release tick (20): standing, drifting, hanging; x left, y up, z forward. */
    public static final List<Vec3> CHAIN_HANDS = List.of(
            new Vec3(-0.55, 8.60, 3.31), new Vec3(-0.87, 8.75, 3.34), new Vec3(-1.12, 8.26, 2.93));
    /** His left hand on the plate's release tick (20), the same way. */
    public static final List<Vec3> PLATE_HANDS = List.of(
            new Vec3(-0.40, 7.55, 2.86), new Vec3(-0.49, 7.69, 3.00), new Vec3(-0.68, 7.64, 3.10));
    /**
     * Where the slam's point lands, blocks in front of him (horizontal, from his middle), 5.3 above his feet: in the
     * platform's floor while he hangs 5.5 below it. The mark keeps near it.
     */
    public static final double SLAM_REACH = 9.3;

    private UnboundWardenMotion() {
    }

    /** Phase {@code phase}'s sweep comes down to a fighter from this distance out (nearer, it passes over them) ... */
    public static double sweepInner(int phase) {
        return phase == 2 ? SWEEP_DRIFT_INNER : SWEEP_INNER;
    }

    /** ... and reaches them out to this distance, with the drifting step into the blow. */
    public static double sweepOuter(int phase) {
        return phase == 2 ? SWEEP_DRIFT_OUTER + SWEEP_DRIFT_STEP : SWEEP_OUTER;
    }
}
