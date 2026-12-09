package nl.timtoys.corruptedadventure.entity.warden.veil;

import nl.timtoys.corruptedadventure.entity.warden.motion.WardenAttackSpec;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenControllers;

import java.util.List;
import java.util.stream.Stream;

/**
 * The Veil Warden's attacks as the server times them (MOTION §3 M1), and the sword's and staff's path through each damage
 * window. The clips in {@code art/blockbench/the_veil_warden.bbmodel} carry a {@code contact} marker on each spec's first
 * damage tick; {@code AnimationContactTest} and {@code anim_lint.py} keep the two together. Public for those checks.
 * <p>
 * Clips that may follow another blow in a string ({@link #SWEEP}, {@link #THRUST}, {@link #SLAM}) start with a short
 * blend, so a string flows from the last blow's pose; their ticks are clip time, the runner adds the blend.
 */
public final class VeilWardenMotion {
    public static final String SWEEP_CLIP = "sweep";
    public static final String SWEEP_RAGE_CLIP = "sweep_rage";
    public static final String THRUST_CLIP = "thrust";
    public static final String FLASH_CLIP = "flash";
    public static final String STRIKE_CLIP = "strike";
    public static final String SLAM_CLIP = "slam";
    public static final String REAR_CLIP = "rear_sweep";
    public static final String DISSOLVE_CLIP = "dissolve";
    public static final String PHASE_2_CLIP = "phase_shift_2";
    public static final String PHASE_3_CLIP = "phase_shift_3";
    /** The clip of dying, under the shared trigger name {@link WardenControllers#DEATH}. */
    public static final String SLUMP_CLIP = "slump";

    /** Blend in front of a blow that may come out of another one (sweep, thrust, slam). */
    public static final int STRING_BLEND = 4;

    /** Phase 1, and the second blow of a phase 2 string: the wide sword sweep from its left (sword side) to its right. */
    public static final WardenAttackSpec SWEEP =
            WardenAttackSpec.of(SWEEP_CLIP, 44, 24, 44).window(26).blend(STRING_BLEND);
    /** Phase 3: the same sweep, faster ({@code sweep_rage}), always the opening of a string. */
    public static final WardenAttackSpec SWEEP_RAGE = WardenAttackSpec.of(SWEEP_RAGE_CLIP, 38, 21, 38).window(23);
    /** The tick the rage sweep hands over to the slam; without a slam it stands until its clip is over. */
    public static final int RAGE_HANDOVER = 28;
    public static final WardenAttackSpec SWEEP_RAGE_STRING = new WardenAttackSpec(SWEEP_RAGE_CLIP, 38,
            SWEEP_RAGE.lockTick(), 21, 23, RAGE_HANDOVER, WardenAttackSpec.TRACK_DEG_PER_TICK, 0, 0.0F);
    /** The staff's thrust with a lunge (two blocks); phase 1, and the second blow of a phase 2 string. */
    public static final WardenAttackSpec THRUST =
            WardenAttackSpec.of(THRUST_CLIP, 36, 20, 36).window(21).blend(STRING_BLEND);
    /** Blocks the thrust's lunge carries it forward, over ticks 17 to 20. */
    public static final double THRUST_LUNGE = 2.0;
    /** The lantern flash: a burst round it that needs a line of sight, so it does not turn (a pillar shields you). */
    public static final WardenAttackSpec FLASH = WardenAttackSpec.of(FLASH_CLIP, 48, 30, 48).lock(0).track(0.0F);
    /** Phase 2: the blow out of the mist; it opens a string. Frame 0 is the dissolve's last pose. */
    public static final WardenAttackSpec STRIKE = WardenAttackSpec.of(STRIKE_CLIP, 40, 24, 40).window(25);
    /** The tick the strike hands over to its second blow. */
    public static final int STRIKE_HANDOVER = 30;
    public static final WardenAttackSpec STRIKE_STRING = new WardenAttackSpec(STRIKE_CLIP, 40, STRIKE.lockTick(), 24,
            25, STRIKE_HANDOVER, WardenAttackSpec.TRACK_DEG_PER_TICK, 0, 0.0F);
    /** Blocks the strike carries it forward out of the mist, over ticks 21 to 24. */
    public static final double STRIKE_LUNGE = 1.0;
    /**
     * Phase 3: the two-handed blow that leaves the core low and open; the shock runs out from where the sword lands
     * over three ticks. It stays bent over (the punish window) until {@link #SLAM_UP_AGAIN}.
     */
    public static final WardenAttackSpec SLAM =
            WardenAttackSpec.of(SLAM_CLIP, 80, 24, 80).window(26).blend(STRING_BLEND);
    public static final int SLAM_UP_AGAIN = 68;
    /** Blocks the slam carries it forward, over ticks 21 to 24. */
    public static final double SLAM_STEP = 1.0;
    /** From phase 2, at a fighter who stays behind it: a backhand behind it without turning. */
    public static final WardenAttackSpec REAR_SWEEP = WardenAttackSpec.of(REAR_CLIP, 36, 14, 36).window(15).track(0.0F);

    /** Ticks the dissolve takes until it is gone. */
    public static final int DISSOLVE_TICKS = 20;
    /** Hidden ticks before the end at which it takes its place (unseen) and the lantern's glow gives it away. */
    public static final int APPEAR_LEAD = 12;
    /** Ticks of the phase clips; the break (the veil tears, the seal bursts) and its roar. */
    public static final int PHASE_TICKS = 60;
    public static final int PHASE_BREAK = 24;

    /** Every attack spec, for the contact test. */
    public static final List<WardenAttackSpec> SPECS = List.of(SWEEP, SWEEP_RAGE, SWEEP_RAGE_STRING, THRUST, FLASH,
            STRIKE, STRIKE_STRING, SLAM, REAR_SWEEP);

    /** The clips the server triggers on the body controller (besides {@code death}). */
    public static final List<String> TRIGGERED = List.of(SWEEP_CLIP, SWEEP_RAGE_CLIP, THRUST_CLIP, FLASH_CLIP,
            STRIKE_CLIP, SLAM_CLIP, REAR_CLIP, DISSOLVE_CLIP, PHASE_2_CLIP, PHASE_3_CLIP);
    /** The clips its state plays (the predicate). */
    public static final List<String> STATE_CLIPS =
            List.of("statue", "awaken", "idle", "walk", "idle_mist", "idle_rage", "walk_rage", SLUMP_CLIP);
    /** Every clip of the body controller. */
    public static final List<String> BODY_CLIPS = Stream.concat(STATE_CLIPS.stream(), TRIGGERED.stream()).toList();

    /*
     * The blade per damage tick, measured on the clips in Blockbench (the sword's tip: angle, distance and height; the
     * hand: distance and height). Angles: degrees from the aim, positive toward its left, the sword side. Remeasure
     * after changing a clip's contact ticks.
     */

    /** {@link #SWEEP}, ticks 24, 25 and 26. */
    public static final List<VeilBlade> SWEEP_BLADE = List.of(
            new VeilBlade(109.1F, 45.4F, 2.96F, 2.27F, 6.39F, 0.42F),
            new VeilBlade(45.4F, -19.6F, 2.91F, 2.61F, 6.39F, 0.36F),
            new VeilBlade(-19.6F, -78.0F, 2.43F, 2.87F, 6.24F, 0.53F));
    /** {@link #SWEEP_RAGE}: the same blow on a shorter clock, so the same path. */
    public static final List<VeilBlade> SWEEP_RAGE_BLADE = SWEEP_BLADE;
    /** {@link #STRIKE}, ticks 24 and 25: a cut down from its left shoulder across to its right. */
    public static final List<VeilBlade> STRIKE_BLADE = List.of(
            new VeilBlade(40.6F, 15.7F, 3.07F, 2.50F, 6.12F, 0.48F),
            new VeilBlade(15.7F, -19.7F, 2.96F, 2.74F, 6.12F, 0.28F));
    /** {@link #REAR_SWEEP}, ticks 14 and 15: behind it, from its left round to its right. */
    public static final List<VeilBlade> REAR_BLADE = List.of(
            new VeilBlade(109.5F, 179.4F, 3.19F, 3.31F, 6.12F, 0.52F),
            new VeilBlade(179.4F, 249.2F, 2.59F, 3.32F, 6.12F, 0.90F));
    /** {@link #THRUST}, ticks 20 and 21: the staff's foot along the aim, hand to tip. */
    public static final List<VeilBlade> THRUST_STAFF = List.of(
            new VeilBlade(0.0F, 0.0F, 2.74F, 2.74F, 6.19F, 1.00F),
            new VeilBlade(0.0F, 0.0F, 3.05F, 2.36F, 6.68F, 0.70F));
    /** Half the width of the thrust's lane. */
    public static final double THRUST_HALF_WIDTH = 1.5;
    /** Where the slam's sword lands, blocks ahead of its feet. */
    public static final double SLAM_AHEAD = 5.6;
    /** Where the lantern hangs at the flash, blocks to its right, up and forward. */
    public static final double LANTERN_RIGHT = 1.9;
    public static final double LANTERN_UP = 11.8;
    public static final double LANTERN_FORWARD = 2.1;

    private VeilWardenMotion() {
    }

    /** Reach of a list of blades: the farthest tip. */
    static double reach(List<VeilBlade> blades) {
        double reach = 0.0;
        for (VeilBlade blade : blades) {
            reach = Math.max(reach, blade.tipDist());
        }
        return reach;
    }
}
