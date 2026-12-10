package nl.timtoys.corruptedadventure.entity.warden.veil;

import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/**
 * The Veil Warden's rhythm (MOTION §5.0 Q4, built up per phase): single blows with a long pause in phase 1; in phase 2
 * the blow out of the mist opens a string of two (strike, then the sweep or the thrust); in phase 3 the rage sweep opens
 * a string into the slam and the pauses are short. The rear sweep for a fighter who keeps behind it (from phase 2) is
 * not picked here: the fight goal starts it itself, so it never stands as a plan for someone in front. Pure, so the
 * choices can be tested without a world.
 */
final class VeilRhythm {
    /** The sword sweep reaches this far (a block short of its tip, so it is worth swinging). */
    static final double SWEEP_RANGE = VeilWardenMotion.reach(VeilWardenMotion.SWEEP_BLADE) - 1.0;
    /** The thrust with its lunge. */
    static final double THRUST_RANGE = VeilWardenMotion.reach(VeilWardenMotion.THRUST_STAFF)
            + VeilWardenMotion.THRUST_LUNGE - 1.0;
    /** The slam's shock reaches this far from its feet. */
    static double slamRange(double slamRadius) {
        return VeilWardenMotion.SLAM_AHEAD + VeilWardenMotion.SLAM_STEP + slamRadius - 1.0;
    }

    private VeilRhythm() {
    }

    static int pause(int min, int max, RandomSource random) {
        return max <= min ? min : min + random.nextInt(max - min + 1);
    }

    /**
     * The next blow after a pause, or null when its prey is out of reach (it walks on). Phase 2 is the mist's cycle
     * ({@link VeilMist}); this only answers for phases 1 and 3.
     *
     * @param distance  to its prey, blocks, middle to middle
     * @param flashDue  phase 1 and the lantern's cooldown is over
     */
    @Nullable
    static VeilAttack pick(int phase, double distance, boolean flashDue, double flashRadius, double slamRadius,
                           RandomSource random) {
        if (phase >= 3) {
            if (distance <= SWEEP_RANGE) {
                return VeilAttack.SWEEP_RAGE;
            }
            return distance <= slamRange(slamRadius) ? VeilAttack.SLAM : null;
        }
        if (phase == 2) {
            return null;
        }
        if (flashDue && distance <= flashRadius) {
            return VeilAttack.FLASH;
        }
        if (distance > THRUST_RANGE) {
            return null;
        }
        if (distance > SWEEP_RANGE) {
            return VeilAttack.THRUST;
        }
        return random.nextInt(3) == 0 ? VeilAttack.THRUST : VeilAttack.SWEEP;
    }

    /** Whether {@code attack} still reaches its prey {@code distance} away (a planned blow waits while it does). */
    static boolean reaches(VeilAttack attack, double distance, double flashRadius, double slamRadius) {
        return switch (attack) {
            case SWEEP, SWEEP_RAGE, STRIKE -> distance <= SWEEP_RANGE;
            case THRUST -> distance <= THRUST_RANGE;
            case FLASH -> distance <= flashRadius;
            case SLAM -> distance <= slamRange(slamRadius);
            // Never planned (the goal starts it): should it stand as a plan, it is made again.
            case REAR_SWEEP -> false;
        };
    }

    /**
     * What follows {@code done} at once, without a pause: after the strike out of the mist the sweep (close) or the
     * thrust (backed off); after the rage sweep the slam. Null: the string is over.
     */
    @Nullable
    static VeilAttack followUp(int phase, VeilAttack done, double distance, double slamRadius) {
        if (done == VeilAttack.STRIKE && phase == 2) {
            if (distance <= SWEEP_RANGE) {
                return VeilAttack.SWEEP;
            }
            return distance <= THRUST_RANGE ? VeilAttack.THRUST : null;
        }
        if (done == VeilAttack.SWEEP_RAGE && phase >= 3 && distance <= slamRange(slamRadius)) {
            return VeilAttack.SLAM;
        }
        return null;
    }
}
