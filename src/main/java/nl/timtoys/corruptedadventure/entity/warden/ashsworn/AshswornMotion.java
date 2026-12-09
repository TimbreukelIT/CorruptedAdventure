package nl.timtoys.corruptedadventure.entity.warden.ashsworn;

import nl.timtoys.corruptedadventure.entity.warden.motion.WardenAttackSpec;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenControllers;

import java.util.List;
import java.util.stream.Stream;

/**
 * The Ashsworn's attacks as the server times them (MOTION §3 M3), and where his sword passes in each damage window. The
 * clips in {@code art/blockbench/ashsworn.bbmodel} carry a {@code contact} marker on each spec's first damage tick;
 * {@code AnimationContactTest} and {@code anim_lint.py} keep the two together. Public for those checks.
 */
public final class AshswornMotion {
    /** The flat cut from his right across his front to his left: four ticks of blade, 27 to 30. */
    public static final WardenAttackSpec SWEEP = WardenAttackSpec.of(AshswornAnimations.SWEEP, 56, 27, 56).window(30);
    /** Up over his crown, down into the floor; the shock runs out over six ticks (33 to 38), the seal opens on 33. */
    public static final WardenAttackSpec SLAM = WardenAttackSpec.of(AshswornAnimations.SLAM, 84, 33, 84).window(38);
    /** The grip follows its prey slowly: its line on the floor must stay readable. */
    public static final float GRAB_TRACK = 2.0F;
    public static final int GRAB_LOCK = 17;
    public static final int GRAB_HAUL = 24;
    public static final WardenAttackSpec GRAB =
            new WardenAttackSpec(AshswornAnimations.GRAB, 46, GRAB_LOCK, GRAB_HAUL, GRAB_HAUL, 46, GRAB_TRACK, 0, 0.0F);
    /**
     * The grip of phases 2 and 3, the opening of a string: it hands over to {@link #GRAB_TO_SLAM} on tick
     * {@link #GRAB_HANDOVER}, with whoever it hauled in landing at his feet.
     */
    public static final int GRAB_HANDOVER = 32;
    public static final WardenAttackSpec GRAB_STRING = new WardenAttackSpec(AshswornAnimations.GRAB, 46, GRAB_LOCK,
            GRAB_HAUL, GRAB_HAUL, GRAB_HANDOVER, GRAB_TRACK, 0, 0.0F);
    /** From the grip's end pose up to the slam's apex (12 ticks), then the slam from there: blow on 21. */
    public static final WardenAttackSpec GRAB_TO_SLAM =
            WardenAttackSpec.of(AshswornAnimations.GRAB_TO_SLAM, 72, 21, 72).window(26);
    /** Phase 2 on, at whoever keeps behind him: the sword round his back from his right to his left, without a turn. */
    public static final WardenAttackSpec BACKHAND =
            WardenAttackSpec.of(AshswornAnimations.BACKHAND, 44, 22, 44).window(25).track(0.0F);

    /** Every attack spec, for the contact test. */
    public static final List<WardenAttackSpec> SPECS = List.of(SWEEP, SLAM, GRAB, GRAB_STRING, GRAB_TO_SLAM, BACKHAND);

    /** The phase clips (they blend in like every interrupter) and the ticks the arena changes on. */
    public static final int PLANT_LENGTH = 75;
    /** {@code plant}: the sword strikes the floor; the channels break open from here, ring by ring. */
    public static final int PLANT_HIT = 39;
    public static final int ROAR_LENGTH = 66;
    /** {@code roar}: the peak of the roar; the water gate breaks. */
    public static final int ROAR_PEAK = 30;
    public static final int DEATH_LENGTH = 100;

    /** The clips the server triggers on the body controller (besides {@code death}). */
    public static final List<String> TRIGGERED = List.of(AshswornAnimations.SWEEP, AshswornAnimations.SLAM,
            AshswornAnimations.GRAB, AshswornAnimations.GRAB_TO_SLAM, AshswornAnimations.BACKHAND, AshswornAnimations.PLANT,
            AshswornAnimations.ROAR);
    /** Every clip of the body controller (the state's and the triggered); the overlays key other bones. */
    public static final List<String> BODY_CLIPS = Stream.concat(
            Stream.of("sleep", "awaken", "idle", "walk", "walk_p3", "turn_l", "turn_r", WardenControllers.DEATH),
            TRIGGERED.stream()).toList();
    public static final List<String> CLOAK_CLIPS = List.of("cloak", "cloak_wild", "cloak_rise");
    public static final List<String> HATCH_CLIPS = List.of("hatch_open", "hatch_close");

    /*
     * The sword per damage tick, measured on the clips in Blockbench (the tip's angle, distance and height, the hand's
     * distance and height). Angles: degrees from the aim, positive toward his left; the sword is in his right hand.
     * Remeasure after changing a clip's contact ticks.
     */

    /**
     * {@link #SWEEP}, ticks 27 to 30: from his right across his front to his left. The blade runs from the hand (~5 high)
     * down to the tip (~1.2 to 2 high), so it only reaches a standing prey in the last blocks before the tip. On tick 31
     * the tip has risen past a head (2.2): the follow-through no longer hurts.
     */
    public static final List<SwordArc> SWEEP_ARCS = List.of(
            new SwordArc(-110.0F, -70.0F, 3.7F, 5.0F, 9.0F, 1.2F),
            new SwordArc(-70.0F, -26.0F, 3.7F, 5.4F, 8.7F, 1.3F),
            new SwordArc(-26.0F, 18.0F, 3.3F, 5.7F, 8.2F, 1.7F),
            new SwordArc(18.0F, 60.0F, 2.7F, 5.9F, 7.7F, 2.0F));
    /** {@link #BACKHAND}, ticks 22 to 25: he spins to his right, the sword round his back from his right to his left. */
    public static final List<SwordArc> BACKHAND_ARCS = List.of(
            new SwordArc(-100.0F, -140.0F, 3.5F, 4.9F, 8.9F, 1.3F),
            new SwordArc(-140.0F, -180.0F, 3.5F, 4.9F, 9.0F, 1.3F),
            new SwordArc(180.0F, 140.0F, 3.5F, 4.8F, 9.0F, 1.3F),
            new SwordArc(140.0F, 105.0F, 3.3F, 4.7F, 8.8F, 1.4F));

    /** Where the slam's blade strikes the floor (its tip on tick 33), blocks in front of his feet; the shock runs out from there. */
    public static final double SLAM_FORWARD = 6.5;
    /** The shock's radius on the blow; it grows to the config's {@code slamRadius} on the window's last tick. */
    public static final double WAVE_START = 3.0;
    /** {@link #GRAB_TO_SLAM} strikes the same spot as the slam. */
    public static final double GRAB_SLAM_FORWARD = SLAM_FORWARD;

    /** Root motion (MOTION §5.0 Q3): blocks forward on each of the last four ticks before a blow (one block in all). */
    public static final double STEP = 0.25;
    public static final int STEP_TICKS = 4;

    private AshswornMotion() {
    }

    /**
     * The outer radius of the slam's shock on damage tick {@code index} of a window of {@code count} ticks: {@code start}
     * on the blow, {@code reach} on the last tick. The shock of tick {@code index} hits between the radius of the tick
     * before (0 on the blow) and this one, so each distance is reached once.
     */
    public static double waveRadius(int index, int count, double start, double reach) {
        if (count <= 1) {
            return reach;
        }
        return start + (reach - start) * Math.min(index, count - 1) / (count - 1);
    }
}
