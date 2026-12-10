package nl.timtoys.corruptedadventure.entity.warden.unbound;

import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The rhythm builds up: single attacks while chained, a string of two unbound, up to three hanging in the pit. */
class UnboundRhythmTest {
    private static Set<UnboundAttack> picks(int phase, double distance, boolean slamFits) {
        RandomSource random = RandomSource.create(7L);
        Set<UnboundAttack> seen = EnumSet.noneOf(UnboundAttack.class);
        for (int i = 0; i < 400; i++) {
            seen.add(UnboundRhythm.pick(phase, distance, false, slamFits, null, random));
        }
        return seen;
    }

    @Test
    void everyPickHasAClipInItsPhase() {
        for (int phase = 1; phase <= 3; phase++) {
            for (double distance : new double[]{3.0, 9.0, 16.0}) {
                for (boolean fits : new boolean[]{false, true}) {
                    for (UnboundAttack attack : picks(phase, distance, fits)) {
                        assertTrue(attack.spec(phase) != null, attack + " in phase " + phase);
                    }
                }
            }
        }
    }

    @Test
    void chainedHeSweepsTheBandAndThrowsTheChainFar() {
        double band = (UnboundWardenMotion.sweepInner(1) + UnboundWardenMotion.sweepOuter(1)) / 2.0;
        assertTrue(picks(1, band, false).contains(UnboundAttack.SWEEP));
        assertFalse(picks(1, 16.0, false).contains(UnboundAttack.SWEEP));
        assertTrue(picks(1, 16.0, false).contains(UnboundAttack.CHAIN));
        assertFalse(picks(1, band, true).contains(UnboundAttack.PLATE));
        assertFalse(picks(1, band, true).contains(UnboundAttack.SLAM));
    }

    @Test
    void underTheBladeHeNeverSweepsAndMostlyFlingsTheMantle() {
        RandomSource random = RandomSource.create(3L);
        int mantles = 0;
        for (int i = 0; i < 600; i++) {
            UnboundAttack attack = UnboundRhythm.pick(2, 3.0, false, false, null, random);
            assertNotEquals(UnboundAttack.SWEEP, attack);
            if (attack == UnboundAttack.MANTLE) {
                mantles++;
            }
        }
        assertTrue(mantles > 300, "mantles " + mantles);
    }

    @Test
    void driftingHeSweepsOnlyWhereHisHigherBladeComesDown() {
        double band = (UnboundWardenMotion.sweepInner(2) + UnboundWardenMotion.sweepOuter(2)) / 2.0;
        assertTrue(picks(2, band, false).contains(UnboundAttack.SWEEP));
        // Where his standing blade would still come down, the drifting one passes over.
        double standingOnly = (UnboundWardenMotion.sweepInner(1) + UnboundWardenMotion.sweepInner(2)) / 2.0;
        assertFalse(picks(2, standingOnly, false).contains(UnboundAttack.SWEEP));
        assertFalse(picks(2, UnboundWardenMotion.sweepOuter(2) + 0.2, false).contains(UnboundAttack.SWEEP));
    }

    @Test
    void phaseOneHasNoStrings() {
        for (UnboundAttack attack : UnboundAttack.values()) {
            assertNull(UnboundRhythm.followUp(1, attack, 1, true));
        }
    }

    @Test
    void unboundTheSweepOpensAStringOfTwo() {
        assertEquals(UnboundAttack.CHAIN, UnboundRhythm.followUp(2, UnboundAttack.SWEEP, 1, false));
        assertNull(UnboundRhythm.followUp(2, UnboundAttack.SWEEP, 2, false));
        assertNull(UnboundRhythm.followUp(2, UnboundAttack.CHAIN, 2, false));
    }

    @Test
    void aFighterBehindHimGetsTheWave() {
        RandomSource random = RandomSource.create(1L);
        assertEquals(UnboundAttack.MANTLE, UnboundRhythm.pick(2, 6.0, true, false, UnboundAttack.SWEEP, random));
    }

    @Test
    void inThePitTheSlamComesOnlyWhenItFits() {
        assertTrue(picks(3, 8.0, true).contains(UnboundAttack.SLAM));
        assertFalse(picks(3, 8.0, false).contains(UnboundAttack.SLAM));
        assertFalse(picks(3, 4.0, true).contains(UnboundAttack.SWEEP));
    }

    @Test
    void inThePitAStringRunsUpToThree() {
        assertEquals(UnboundAttack.SLAM, UnboundRhythm.followUp(3, UnboundAttack.CHAIN, 1, true));
        assertNull(UnboundRhythm.followUp(3, UnboundAttack.CHAIN, 1, false));
        assertEquals(UnboundAttack.PLATE, UnboundRhythm.followUp(3, UnboundAttack.SLAM, 2, false));
        assertNull(UnboundRhythm.followUp(3, UnboundAttack.SLAM, 2, true));
        assertNull(UnboundRhythm.followUp(3, UnboundAttack.SLAM, UnboundRhythm.LONGEST_STRING, false));
    }

    @Test
    void neverTheSameAttackTwiceInARow() {
        RandomSource random = RandomSource.create(11L);
        for (int phase = 1; phase <= 3; phase++) {
            for (UnboundAttack previous : UnboundAttack.values()) {
                for (int i = 0; i < 100; i++) {
                    assertNotEquals(previous, UnboundRhythm.pick(phase, 6.0, false, true, previous, random));
                }
            }
        }
    }

    @Test
    void pausesStayInTheirRange() {
        RandomSource random = RandomSource.create(5L);
        for (int i = 0; i < 200; i++) {
            int pause = UnboundRhythm.pause(12, 24, random);
            assertTrue(pause >= 12 && pause <= 24, "pause " + pause);
        }
        assertEquals(16, UnboundRhythm.pause(16, 16, random));
    }
}
