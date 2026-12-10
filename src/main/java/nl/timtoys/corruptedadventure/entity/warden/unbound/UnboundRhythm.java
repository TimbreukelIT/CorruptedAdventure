package nl.timtoys.corruptedadventure.entity.warden.unbound;

import net.minecraft.util.RandomSource;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.config.UnboundWardenConfig;
import org.jetbrains.annotations.Nullable;

/**
 * The Unbound Warden's rhythm (MOTION §5.0 Q4, built up per phase): single attacks with a long pause while chained, from
 * phase 2 the sword arc opens a string (arc, then the chain for whoever stepped back) and a fighter who keeps behind him
 * gets the mantle's wave, in phase 3 a string runs up to three (chain, slam on whoever it pulled in, a plate after
 * whoever fled) and the pauses are short. Pure, so the choices can be tested without a world.
 */
final class UnboundRhythm {
    /** The longest string, in phase 3. */
    static final int LONGEST_STRING = 3;

    private UnboundRhythm() {
    }

    /** Ticks of rest after an attack or a string, per phase. */
    static int pause(int phase, RandomSource random) {
        UnboundWardenConfig config = ServerConfig.UNBOUND_WARDEN;
        int min = phase <= 1 ? config.pausePhase1Min.get() : phase == 2 ? config.pausePhase2Min.get() : config.pausePhase3Min.get();
        int max = phase <= 1 ? config.pausePhase1Max.get() : phase == 2 ? config.pausePhase2Max.get() : config.pausePhase3Max.get();
        return pause(min, max, random);
    }

    static int pause(int min, int max, RandomSource random) {
        return max <= min ? min : min + random.nextInt(max - min + 1);
    }

    /**
     * The next attack after a pause.
     *
     * @param distance  to his prey, blocks, middle to middle
     * @param behind    his prey has kept behind him long enough for the wave (phase 2)
     * @param slamFits  phase 3: his prey stands where the slam can reach (in its cone, near its mark)
     * @param previous  the last attack; it is not picked again while there is another choice
     */
    static UnboundAttack pick(int phase, double distance, boolean behind, boolean slamFits, @Nullable UnboundAttack previous,
                              RandomSource random) {
        if (phase == 2 && behind) {
            return UnboundAttack.MANTLE;
        }
        // The blade comes down from its inner edge out to just past its point; nearer, it passes over his prey's head.
        boolean under = distance < UnboundWardenMotion.sweepInner(phase);
        boolean band = !under && distance <= UnboundWardenMotion.sweepOuter(phase);
        UnboundAttack[] attacks = UnboundAttack.values();
        int[] weights = new int[attacks.length];
        if (phase <= 1) {
            weight(weights, UnboundAttack.SWEEP, band ? 4 : 0);
            weight(weights, UnboundAttack.CHAIN, band || under ? 1 : 4);
            weight(weights, UnboundAttack.MANTLE, under ? 3 : 1);
        } else if (phase == 2) {
            weight(weights, UnboundAttack.SWEEP, band ? 4 : 0);
            weight(weights, UnboundAttack.CHAIN, band || under ? 0 : 3);
            weight(weights, UnboundAttack.PLATE, band || under ? 1 : 3);
            weight(weights, UnboundAttack.MANTLE, under ? 3 : 1);
        } else {
            weight(weights, UnboundAttack.SLAM, slamFits ? 4 : 0);
            weight(weights, UnboundAttack.CHAIN, slamFits ? 1 : 3);
            weight(weights, UnboundAttack.PLATE, slamFits ? 1 : 3);
            weight(weights, UnboundAttack.MANTLE, 1);
        }
        int total = 0;
        for (int i = 0; i < attacks.length; i++) {
            total += weights[i];
        }
        if (previous != null && total > weights[previous.ordinal()]) {
            total -= weights[previous.ordinal()];
            weights[previous.ordinal()] = 0;
        }
        int roll = random.nextInt(total);
        for (int i = 0; i < attacks.length; i++) {
            roll -= weights[i];
            if (roll < 0) {
                return attacks[i];
            }
        }
        return UnboundAttack.MANTLE;
    }

    private static void weight(int[] weights, UnboundAttack attack, int weight) {
        weights[attack.ordinal()] = weight;
    }

    /**
     * What follows {@code done} at once, without a pause; null: the string is over.
     *
     * @param length   attacks in the string so far, {@code done} included
     * @param slamFits phase 3: his prey stands where the slam can reach
     */
    @Nullable
    static UnboundAttack followUp(int phase, UnboundAttack done, int length, boolean slamFits) {
        if (phase == 2 && done == UnboundAttack.SWEEP && length < 2) {
            return UnboundAttack.CHAIN;
        }
        if (phase >= 3 && length < LONGEST_STRING) {
            if (done == UnboundAttack.CHAIN && slamFits) {
                return UnboundAttack.SLAM;
            }
            if (done == UnboundAttack.SLAM && !slamFits) {
                return UnboundAttack.PLATE;
            }
        }
        return null;
    }
}
