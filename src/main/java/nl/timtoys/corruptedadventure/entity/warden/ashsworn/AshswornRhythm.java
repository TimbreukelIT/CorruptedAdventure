package nl.timtoys.corruptedadventure.entity.warden.ashsworn;

import net.minecraft.util.RandomSource;
import nl.timtoys.corruptedadventure.config.AshswornConfig;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import org.jetbrains.annotations.Nullable;

/**
 * The Ashsworn's rhythm (MOTION §5.0 Q4, built up per phase): single blows with a long pause in phase 1; from phase 2
 * the grip opens a string (grip, then the slam from its apex) and whoever keeps behind him gets the backhand; in phase 3
 * the sweep opens a string of three (sweep, backhand, slam) and the pauses are short. Pure, so the choices can be tested
 * without a world.
 */
final class AshswornRhythm {
    /** The sweep carries him this far forward before its blade passes ({@link AshswornAttack#step}). */
    static final double SWEEP_STEP = AshswornMotion.STEP * AshswornMotion.STEP_TICKS;
    /**
     * Closer than this (from where he stands when he picks) the sweep's blade passes over a standing prey: the front arc
     * of {@code SWEEP_ARCS} comes down to a head (2.2) at 7.6 from his feet (7.7 with a margin), and he has stepped
     * {@link #SWEEP_STEP} by then. There he slams.
     */
    static final double UNDER_BLADE = 7.7 + SWEEP_STEP;
    /** His sword reaches this far (middle to middle, the step included); beyond it only the grip does. */
    static final double MELEE = 8.8 + SWEEP_STEP;
    /**
     * The backhand ({@code BACKHAND_ARCS}, no step) reaches a standing prey behind him from here to
     * {@link #BACKHAND_REACH}; closer, its blade passes over: he turns and strikes the usual way.
     */
    static final double BACKHAND_MIN = 7.7;
    static final double BACKHAND_REACH = 9.0;
    /** The longest string. */
    static final int MAX_STRING = 3;

    private AshswornRhythm() {
    }

    /** Ticks of rest after an attack or a string, per phase. */
    static int pause(int phase, RandomSource random) {
        AshswornConfig config = ServerConfig.ASHSWORN;
        return switch (phase) {
            case 1 -> pause(config.pausePhase1Min.get(), config.pausePhase1Max.get(), random);
            case 2 -> pause(config.pausePhase2Min.get(), config.pausePhase2Max.get(), random);
            default -> pause(config.pausePhase3Min.get(), config.pausePhase3Max.get(), random);
        };
    }

    static int pause(int min, int max, RandomSource random) {
        return max <= min ? min : min + random.nextInt(max - min + 1);
    }

    /**
     * The next attack after a pause; null when nothing reaches yet and he must walk up first.
     *
     * @param distance  to his prey, blocks, middle to middle
     * @param behind    his prey has kept behind him long enough for the backhand (phase 2 on)
     * @param gripReady the grip's cooldown is over
     * @param gripRange the grip's reach
     */
    @Nullable
    static AshswornAttack pick(int phase, double distance, boolean behind, boolean gripReady, double gripRange,
                               RandomSource random) {
        if (phase >= 2 && behind && reachesBehind(distance)) {
            return AshswornAttack.BACKHAND;
        }
        if (distance < UNDER_BLADE) {
            return AshswornAttack.SLAM;
        }
        if (distance <= MELEE) {
            return random.nextFloat() < 0.7F ? AshswornAttack.SWEEP : AshswornAttack.SLAM;
        }
        if (gripReady && distance <= gripRange) {
            return phase >= 2 ? AshswornAttack.GRAB_STRING : AshswornAttack.GRAB;
        }
        return null;
    }

    /** Whether the backhand's blade meets a standing prey {@code distance} behind him. */
    static boolean reachesBehind(double distance) {
        return distance >= BACKHAND_MIN && distance <= BACKHAND_REACH;
    }

    /**
     * What follows {@code done} at once, without a pause: the slam out of a string's grip; in phase 3 the backhand after
     * the sweep and the slam after that backhand, up to {@link #MAX_STRING} blows. A backhand on its own (at a fighter
     * behind him) ends there: the slam would swing round after him. Null: the string is over.
     *
     * @param blows blows of the string so far, {@code done} included
     */
    @Nullable
    static AshswornAttack followUp(int phase, AshswornAttack done, int blows) {
        if (done == AshswornAttack.GRAB_STRING) {
            return AshswornAttack.GRAB_TO_SLAM;
        }
        if (phase < 3 || blows >= MAX_STRING) {
            return null;
        }
        return switch (done) {
            case SWEEP -> AshswornAttack.BACKHAND;
            case BACKHAND -> blows >= 2 ? AshswornAttack.SLAM : null;
            default -> null;
        };
    }
}
