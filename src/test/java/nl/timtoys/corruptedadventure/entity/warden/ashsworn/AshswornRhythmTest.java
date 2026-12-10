package nl.timtoys.corruptedadventure.entity.warden.ashsworn;

import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The rhythm builds up: single blows in phase 1, the grip's string and the backhand from phase 2, three in phase 3. */
class AshswornRhythmTest {
    private static final double GRIP_RANGE = 40.0;

    private static Set<AshswornAttack> picks(int phase, double distance, boolean behind, boolean gripReady) {
        RandomSource random = RandomSource.create(7L);
        Set<AshswornAttack> seen = EnumSet.noneOf(AshswornAttack.class);
        for (int i = 0; i < 400; i++) {
            AshswornAttack attack = AshswornRhythm.pick(phase, distance, behind, gripReady, GRIP_RANGE, random);
            if (attack != null) {
                seen.add(attack);
            }
        }
        return seen;
    }

    @Test
    void closeInHeSweepsOrSlams() {
        assertEquals(EnumSet.of(AshswornAttack.SWEEP, AshswornAttack.SLAM), picks(1, 9.2, false, true));
        assertEquals(EnumSet.of(AshswornAttack.SLAM), picks(1, 8.0, false, true), "the step would take him under it");
        assertEquals(EnumSet.of(AshswornAttack.SLAM), picks(1, 4.0, false, true), "under the blade he slams");
    }

    /** INT-M: where he sweeps, the measured front arc meets a standing prey after his step; where he backhands, too. */
    @Test
    void theBandsMatchTheMeasuredBlade() {
        double tall = 1.8;
        SwordArc front = AshswornMotion.SWEEP_ARCS.get(2);
        double step = AshswornRhythm.SWEEP_STEP;
        assertTrue(front.covers(0.0F, 0.0F), "the front arc lies ahead of him");
        assertTrue(front.hits(0.0, AshswornRhythm.UNDER_BLADE - step, 0.0, tall), "nearest sweep");
        assertTrue(front.hits(0.0, AshswornRhythm.MELEE - step, 0.0, tall), "farthest sweep");
        assertFalse(front.hits(0.0, AshswornRhythm.UNDER_BLADE - step - 0.5, 0.0, tall), "closer in it passes over");
        for (float angle = 150.0F; angle <= 210.0F; angle += 5.0F) {
            double left = Math.sin(Math.toRadians(angle));
            double forward = Math.cos(Math.toRadians(angle));
            for (double distance : new double[] {AshswornRhythm.BACKHAND_MIN, AshswornRhythm.BACKHAND_REACH}) {
                boolean hit = false;
                for (SwordArc arc : AshswornMotion.BACKHAND_ARCS) {
                    hit |= arc.hits(left * distance, forward * distance, 0.0, tall);
                }
                assertTrue(hit, "the backhand misses " + distance + " at " + angle + " degrees");
            }
        }
    }

    @Test
    void farOffOnlyTheGripReaches() {
        assertEquals(EnumSet.of(AshswornAttack.GRAB), picks(1, 20.0, false, true));
        assertEquals(EnumSet.of(AshswornAttack.GRAB_STRING), picks(2, 20.0, false, true));
        assertNull(AshswornRhythm.pick(1, 20.0, false, false, GRIP_RANGE, RandomSource.create(1L)), "walk up first");
        assertNull(AshswornRhythm.pick(1, 50.0, false, true, GRIP_RANGE, RandomSource.create(1L)), "out of reach");
    }

    @Test
    void theBackhandOnlyFromPhaseTwo() {
        assertFalse(picks(1, 8.0, true, true).contains(AshswornAttack.BACKHAND));
        assertEquals(EnumSet.of(AshswornAttack.BACKHAND), picks(2, 8.0, true, true));
        assertFalse(picks(2, 12.0, true, true).contains(AshswornAttack.BACKHAND), "beyond its reach");
        assertEquals(EnumSet.of(AshswornAttack.SLAM), picks(2, 6.0, true, true), "under its blade he turns and slams");
    }

    @Test
    void phaseOneHasNoStrings() {
        for (AshswornAttack attack : AshswornAttack.values()) {
            if (attack != AshswornAttack.GRAB_STRING) {
                assertNull(AshswornRhythm.followUp(1, attack, 1), attack.name());
            }
        }
    }

    @Test
    void fromPhaseTwoTheGripOpensAStringIntoTheSlam() {
        assertEquals(AshswornAttack.GRAB_TO_SLAM, AshswornRhythm.followUp(2, AshswornAttack.GRAB_STRING, 1));
        assertNull(AshswornRhythm.followUp(2, AshswornAttack.GRAB_TO_SLAM, 2));
        assertNull(AshswornRhythm.followUp(2, AshswornAttack.SWEEP, 1), "the sweep stands alone in phase 2");
    }

    @Test
    void phaseThreeStringsUpToThree() {
        assertEquals(AshswornAttack.BACKHAND, AshswornRhythm.followUp(3, AshswornAttack.SWEEP, 1));
        assertEquals(AshswornAttack.SLAM, AshswornRhythm.followUp(3, AshswornAttack.BACKHAND, 2));
        assertNull(AshswornRhythm.followUp(3, AshswornAttack.BACKHAND, 1), "a backhand on its own ends there");
        assertNull(AshswornRhythm.followUp(3, AshswornAttack.SLAM, 3));
        assertNull(AshswornRhythm.followUp(3, AshswornAttack.BACKHAND, AshswornRhythm.MAX_STRING), "three at most");
    }

    @Test
    void pausesStayInTheirRange() {
        RandomSource random = RandomSource.create(3L);
        for (int i = 0; i < 200; i++) {
            int pause = AshswornRhythm.pause(15, 20, random);
            assertTrue(pause >= 15 && pause <= 20, "pause " + pause);
        }
        assertEquals(30, AshswornRhythm.pause(30, 30, random));
    }

    @Test
    void phaseThreeTellsAreNeverShorterThanSixteenTicks() {
        // The steam of phase 3 hides much: every blow keeps at least 16 ticks of tell (MOTION §3 M3).
        for (AshswornAttack attack : AshswornAttack.values()) {
            assertTrue(attack.spec.activeStart() >= 16, attack.name() + " " + attack.spec.activeStart());
        }
    }

    @Test
    void theShockRunsOutRingByRing() {
        int count = AshswornMotion.SLAM.activeTicks();
        assertEquals(6, count);
        assertEquals(3.0, AshswornMotion.waveRadius(0, count, 3.0, 11.0), 1.0E-9);
        assertEquals(11.0, AshswornMotion.waveRadius(count - 1, count, 3.0, 11.0), 1.0E-9);
        for (int i = 1; i < count; i++) {
            assertTrue(AshswornMotion.waveRadius(i, count, 3.0, 11.0) > AshswornMotion.waveRadius(i - 1, count, 3.0, 11.0));
        }
        assertEquals(AshswornMotion.SLAM.activeTicks(), AshswornMotion.GRAB_TO_SLAM.activeTicks(), "the same shock");
    }
}
