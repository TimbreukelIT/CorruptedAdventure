package nl.timtoys.corruptedadventure.entity.warden.sun;

import nl.timtoys.corruptedadventure.entity.warden.motion.WardenAttackSpec;

import java.util.List;

/**
 * The Sun Warden's attacks as the server times them (MOTION §3 M2), and the glaive's path through each damage window.
 * The clips in {@code art/blockbench/sun_warden.bbmodel} carry a {@code contact} marker on each spec's first damage tick;
 * {@code AnimationContactTest} and {@code anim_lint.py} keep the two together. Public for those checks.
 */
public final class SunWardenMotion {
    /** Phase 1: one low sweep from its glaive side (its left) to the other; three sectors, 22 to 24. */
    public static final WardenAttackSpec SWEEP = WardenAttackSpec.of(SunWardenAnimations.SWEEP, 48, 22, 48).window(24);
    /** The {@code sweep_rage} clip whole: the sweep of phases 2 and 3 with a shorter tell (15 ticks). */
    public static final WardenAttackSpec SWEEP_RAGE =
            WardenAttackSpec.of(SunWardenAnimations.SWEEP_RAGE, 40, 15, 40).window(17);
    /**
     * The sweep of phases 2 and 3 ({@code sweep_rage}), always the opening of a string: it hands over to the backhand on
     * tick {@link #STRING_HANDOVER}. Without a backhand it stands still until the clip is over.
     */
    public static final int STRING_HANDOVER = 19;
    public static final WardenAttackSpec SWEEP_STRING = new WardenAttackSpec(SunWardenAnimations.SWEEP_RAGE, 40,
            SWEEP_RAGE.lockTick(), 15, 17, STRING_HANDOVER, WardenAttackSpec.TRACK_DEG_PER_TICK, 0, 0.0F);
    /** The backhand from the sweep's follow-through, back to its glaive side; the aim stays where the sweep put it. */
    public static final WardenAttackSpec SWEEP_RETURN =
            WardenAttackSpec.of(SunWardenAnimations.SWEEP_RETURN, 30, 6, 30).window(8).track(0.0F);
    public static final WardenAttackSpec THROW = WardenAttackSpec.of(SunWardenAnimations.THROW, 40, 19, 38);
    public static final WardenAttackSpec SPIKES = WardenAttackSpec.of(SunWardenAnimations.SPIKES, 44, 20, 44);
    public static final WardenAttackSpec STORM_CALL = WardenAttackSpec.of(SunWardenAnimations.STORM_CALL, 60, 30, 60);
    /** From phase 2, at a fighter who stays behind it: it strikes back with the glaive's foot without turning. */
    public static final WardenAttackSpec REAR_STRIKE =
            WardenAttackSpec.of(SunWardenAnimations.REAR_STRIKE, 36, 14, 36).track(0.0F);
    /** Phase 3: crouch, lunge four blocks and sweep on the way (five sectors, 16 to 20). */
    public static final WardenAttackSpec LUNGE_SWEEP =
            WardenAttackSpec.of(SunWardenAnimations.LUNGE_SWEEP, 50, 16, 50).window(20);
    /** Blocks the lunge carries it forward, over ticks 16 to 19. */
    public static final double LUNGE_DISTANCE = 4.0;

    /** Every attack spec, for the contact test. */
    public static final List<WardenAttackSpec> SPECS =
            List.of(SWEEP, SWEEP_RAGE, SWEEP_STRING, SWEEP_RETURN, THROW, SPIKES, STORM_CALL, REAR_STRIKE, LUNGE_SWEEP);

    /** The clips the server triggers on the body controller (besides {@code death}). */
    public static final List<String> TRIGGERED = List.of(SunWardenAnimations.SWEEP, SunWardenAnimations.SWEEP_RAGE,
            SunWardenAnimations.SWEEP_RETURN, SunWardenAnimations.THROW, SunWardenAnimations.SPIKES,
            SunWardenAnimations.STORM_CALL, SunWardenAnimations.REAR_STRIKE, SunWardenAnimations.LUNGE_SWEEP,
            SunWardenAnimations.STAGGER_IN, SunWardenAnimations.RISE, SunWardenAnimations.PHASE_2,
            SunWardenAnimations.PHASE_3);
    /** Every clip of the body controller (the state's and the triggered); the overlays key other bones or channels. */
    public static final List<String> BODY_CLIPS = java.util.stream.Stream.concat(
            java.util.stream.Stream.of("statue", "wake", "idle", "walk", "stunned", "death"), TRIGGERED.stream()).toList();
    public static final List<String> AMBIENT_CLIPS = List.of("ambient");
    public static final List<String> GUARD_CLIPS = List.of("heart_open");

    /*
     * The glaive per damage tick, measured on the clips in Blockbench (the tip's angle, distance and height, the hand's
     * distance and height, ticks 21-24 of sweep and so on). Angles: degrees from the aim, positive toward its left, the
     * glaive side. Remeasure after changing a clip's contact ticks.
     */

    /** {@link #SWEEP}, ticks 22, 23 and 24. */
    public static final List<GlaiveArc> SWEEP_ARCS = List.of(
            new GlaiveArc(100.0F, 38.4F, 3.7F, 4.3F, 10.9F, 0.84F),
            new GlaiveArc(38.4F, -26.8F, 3.6F, 4.7F, 10.3F, 0.83F),
            new GlaiveArc(-26.8F, -86.8F, 2.9F, 5.0F, 9.4F, 0.93F));
    /** {@link #SWEEP_RAGE}: the same clip on a shorter clock, so the same path. */
    public static final List<GlaiveArc> SWEEP_RAGE_ARCS = SWEEP_ARCS;
    /** {@link #SWEEP_RETURN}, ticks 6, 7 and 8: from its right back to its glaive side. */
    public static final List<GlaiveArc> SWEEP_RETURN_ARCS = List.of(
            new GlaiveArc(-94.0F, -34.0F, 2.8F, 5.1F, 9.4F, 0.93F),
            new GlaiveArc(-34.0F, 30.3F, 3.7F, 5.1F, 10.3F, 0.86F),
            new GlaiveArc(30.3F, 88.1F, 3.8F, 4.8F, 10.7F, 0.89F));
    /** {@link #LUNGE_SWEEP}, ticks 16 to 20, measured from where it stands on that tick. */
    public static final List<GlaiveArc> LUNGE_ARCS = List.of(
            new GlaiveArc(120.0F, 75.0F, 3.7F, 4.3F, 10.9F, 0.89F),
            new GlaiveArc(75.0F, 30.6F, 3.9F, 4.8F, 10.5F, 0.86F),
            new GlaiveArc(30.6F, -13.9F, 3.2F, 5.0F, 9.7F, 0.91F),
            new GlaiveArc(-13.9F, -59.0F, 2.7F, 5.1F, 9.2F, 0.9F),
            new GlaiveArc(-59.0F, -94.3F, 2.5F, 5.0F, 9.0F, 0.97F));
    /** {@link #REAR_STRIKE}: the glaive's foot rams down behind it, within this cone and reach. */
    public static final float REAR_CONE_DEG = 60.0F;
    public static final double REAR_REACH = 7.0;

    /** Where the sand fist leaves the hand on the release tick, in blocks: to its right, up, forward. */
    public static final double ORB_RIGHT = 4.6;
    public static final double ORB_UP = 5.6;
    public static final double ORB_FORWARD = 4.5;

    private SunWardenMotion() {
    }
}
