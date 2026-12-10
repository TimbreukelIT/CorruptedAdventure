package nl.timtoys.corruptedadventure.entity.warden.sun;

import net.minecraft.util.RandomSource;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The rhythm builds up: single blows in phase 1, strings from phase 2, the lunge in phase 3. */
class SunRhythmTest {
    private static Set<SunAttack> picks(int phase, double distance, boolean lungeFits) {
        RandomSource random = RandomSource.create(7L);
        Set<SunAttack> seen = EnumSet.noneOf(SunAttack.class);
        for (int i = 0; i < 400; i++) {
            seen.add(SunRhythm.pick(phase, distance, false, false, lungeFits, random));
        }
        return seen;
    }

    @Test
    void phaseOneSweepsAloneAndNeverLunges() {
        Set<SunAttack> seen = picks(1, 9.0, true);
        assertTrue(seen.contains(SunAttack.SWEEP));
        assertFalse(seen.contains(SunAttack.SWEEP_STRING));
        assertFalse(picks(1, 14.0, true).contains(SunAttack.LUNGE_SWEEP));
    }

    @Test
    void fromPhaseTwoTheSweepOpensAString() {
        Set<SunAttack> seen = picks(2, 9.0, true);
        assertTrue(seen.contains(SunAttack.SWEEP_STRING));
        assertFalse(seen.contains(SunAttack.SWEEP));
        assertEquals(SunAttack.SWEEP_RETURN, SunRhythm.followUp(2, SunAttack.SWEEP_STRING, 9.0, true));
        assertNull(SunRhythm.followUp(2, SunAttack.SWEEP_RETURN, 12.0, true));
    }

    @Test
    void phaseThreeLungesOnlyWhenItFits() {
        assertTrue(picks(3, 14.0, true).contains(SunAttack.LUNGE_SWEEP));
        assertFalse(picks(3, 14.0, false).contains(SunAttack.LUNGE_SWEEP));
        assertEquals(SunAttack.LUNGE_SWEEP, SunRhythm.followUp(3, SunAttack.SWEEP_RETURN, 10.0, true));
        assertNull(SunRhythm.followUp(3, SunAttack.SWEEP_RETURN, 5.0, true));
        assertNull(SunRhythm.followUp(3, SunAttack.SWEEP_RETURN, 10.0, false));
    }

    @Test
    void underTheBladeItMostlyRaisesSpikes() {
        RandomSource random = RandomSource.create(3L);
        int spikes = 0;
        for (int i = 0; i < 600; i++) {
            if (SunRhythm.pick(1, 4.0, false, false, false, random) == SunAttack.SPIKES) {
                spikes++;
            }
        }
        assertTrue(spikes > 300, "spikes " + spikes);
    }

    @Test
    void rearStrikeAndStormComeFirst() {
        RandomSource random = RandomSource.create(1L);
        assertEquals(SunAttack.REAR_STRIKE, SunRhythm.pick(2, 5.0, true, true, false, random));
        assertEquals(SunAttack.STORM_CALL, SunRhythm.pick(2, 5.0, true, false, false, random));
        // Phase 1 has no rear strike.
        assertFalse(SunRhythm.pick(1, 5.0, false, true, false, random) == SunAttack.REAR_STRIKE);
    }

    @Test
    void pausesStayInTheirRange() {
        RandomSource random = RandomSource.create(5L);
        for (int i = 0; i < 200; i++) {
            int pause = SunRhythm.pause(8, 20, random);
            assertTrue(pause >= 8 && pause <= 20, "pause " + pause);
        }
        assertEquals(12, SunRhythm.pause(12, 12, random));
    }
}
