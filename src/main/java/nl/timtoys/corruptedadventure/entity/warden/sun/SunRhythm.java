package nl.timtoys.corruptedadventure.entity.warden.sun;

import net.minecraft.util.RandomSource;
import org.jetbrains.annotations.Nullable;

/**
 * The Sun Warden's rhythm (MOTION §5.0 Q4, built up per phase): single blows with a long pause in phase 1, from phase 2
 * the sweep opens a string of two (sweep, backhand) and a fighter who keeps behind it gets the glaive's foot, in phase 3
 * the string may end in a lunge and the pauses are short. Pure, so the choices can be tested without a world.
 */
final class SunRhythm {
    /** Closer than this a fighter stands under its blade (the low sweep passes over their head). */
    static final double UNDER_THE_BLADE = 7.0;
    /** Beyond this the sweep cannot reach. */
    static final double SWEEP_RANGE = 11.0;
    /** The lunge is worth it from here; the leash decides whether it fits. */
    static final double LUNGE_MIN = 9.0;

    private SunRhythm() {
    }

    /** Ticks of rest after an attack or a string, per phase. */
    static int pause(int phase, RandomSource random) {
        int min = phase <= 1 ? SunWardenConfig.PAUSE_PHASE_1_MIN.get()
                : phase == 2 ? SunWardenConfig.PAUSE_PHASE_2_MIN.get() : SunWardenConfig.PAUSE_PHASE_3_MIN.get();
        int max = phase <= 1 ? SunWardenConfig.PAUSE_PHASE_1_MAX.get()
                : phase == 2 ? SunWardenConfig.PAUSE_PHASE_2_MAX.get() : SunWardenConfig.PAUSE_PHASE_3_MAX.get();
        return pause(min, max, random);
    }

    static int pause(int min, int max, RandomSource random) {
        return max <= min ? min : min + random.nextInt(max - min + 1);
    }

    /**
     * The next attack after a pause.
     *
     * @param distance  to its prey, blocks, middle to middle
     * @param stormDue  phase 2 or later and the storm call's cooldown is over
     * @param behind    its prey has kept behind it long enough for the rear strike (phase 2 or later)
     * @param lungeFits a four-block lunge toward its prey stays in its leash
     */
    static SunAttack pick(int phase, double distance, boolean stormDue, boolean behind, boolean lungeFits,
                          RandomSource random) {
        if (phase >= 2 && behind) {
            return SunAttack.REAR_STRIKE;
        }
        if (stormDue) {
            return SunAttack.STORM_CALL;
        }
        SunAttack sweep = phase >= 2 ? SunAttack.SWEEP_STRING : SunAttack.SWEEP;
        boolean lunge = phase >= 3 && lungeFits && distance >= LUNGE_MIN;
        int[] weights;
        SunAttack[] attacks;
        if (distance < UNDER_THE_BLADE) {
            attacks = new SunAttack[] {SunAttack.SPIKES, sweep, SunAttack.THROW};
            weights = new int[] {4, 1, 1};
        } else if (distance <= SWEEP_RANGE) {
            attacks = new SunAttack[] {sweep, SunAttack.SPIKES, SunAttack.THROW};
            weights = new int[] {5, 3, 2};
        } else {
            attacks = new SunAttack[] {SunAttack.THROW, SunAttack.SPIKES, SunAttack.LUNGE_SWEEP};
            weights = new int[] {5, 3, lunge ? 4 : 0};
        }
        int total = 0;
        for (int weight : weights) {
            total += weight;
        }
        int roll = random.nextInt(total);
        for (int i = 0; i < attacks.length; i++) {
            roll -= weights[i];
            if (roll < 0) {
                return attacks[i];
            }
        }
        return attacks[0];
    }

    /**
     * What follows {@code done} at once, without a pause: the backhand after a string's sweep, and in phase 3 a lunge
     * after the backhand if its prey backed off. Null: the string is over.
     */
    @Nullable
    static SunAttack followUp(int phase, SunAttack done, double distance, boolean lungeFits) {
        if (done == SunAttack.SWEEP_STRING && phase >= 2) {
            return SunAttack.SWEEP_RETURN;
        }
        if (done == SunAttack.SWEEP_RETURN && phase >= 3 && lungeFits && distance >= LUNGE_MIN) {
            return SunAttack.LUNGE_SWEEP;
        }
        return null;
    }
}
