package nl.timtoys.corruptedadventure.entity.warden.veil;

import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VeilRhythmTest {
    private static final double FLASH = 15.0;
    private static final double SLAM = 4.5;

    @Test
    void phaseOneSwingsCloseThrustsFurtherAndFlashesWhenDue() {
        RandomSource random = RandomSource.create(1L);
        for (int i = 0; i < 20; i++) {
            VeilAttack close = VeilRhythm.pick(1, 4.5, false, FLASH, SLAM, random);
            assertTrue(close == VeilAttack.SWEEP || close == VeilAttack.THRUST, String.valueOf(close));
        }
        assertEquals(VeilAttack.THRUST, VeilRhythm.pick(1, VeilRhythm.SWEEP_RANGE + 0.5, false, FLASH, SLAM, random));
        assertNull(VeilRhythm.pick(1, VeilRhythm.THRUST_RANGE + 0.5, false, FLASH, SLAM, random), "walks on");
        assertEquals(VeilAttack.FLASH, VeilRhythm.pick(1, 12.0, true, FLASH, SLAM, random));
    }

    @Test
    void phaseTwoIsTheMistsAndPhaseThreeRages() {
        RandomSource random = RandomSource.create(2L);
        assertNull(VeilRhythm.pick(2, 4.5, false, FLASH, SLAM, random), "the mist's cycle");
        assertEquals(VeilAttack.SWEEP_RAGE, VeilRhythm.pick(3, 4.5, true, FLASH, SLAM, random));
        assertEquals(VeilAttack.SLAM, VeilRhythm.pick(3, VeilRhythm.SWEEP_RANGE + 1.0, false, FLASH, SLAM, random));
        assertNull(VeilRhythm.pick(3, VeilRhythm.slamRange(SLAM) + 1.0, false, FLASH, SLAM, random));
    }

    /** Review M1 #3: a rear sweep left standing as a plan would be swung at a fighter in front of it. */
    @Test
    void theRearSweepIsNeverAPlan() {
        RandomSource random = RandomSource.create(4L);
        for (int phase = 1; phase <= 3; phase++) {
            for (double distance = 1.0; distance <= 20.0; distance += 0.5) {
                for (boolean flash : new boolean[]{false, true}) {
                    assertFalse(VeilRhythm.pick(phase, distance, flash, FLASH, SLAM, random) == VeilAttack.REAR_SWEEP,
                            "phase " + phase + " at " + distance);
                }
            }
        }
        assertFalse(VeilRhythm.reaches(VeilAttack.REAR_SWEEP, 4.0, FLASH, SLAM), "a stale plan is made again");
    }

    @Test
    void stringsGoOnFromTheirOpener() {
        assertEquals(VeilAttack.SWEEP, VeilRhythm.followUp(2, VeilAttack.STRIKE, 4.0, SLAM));
        assertEquals(VeilAttack.THRUST, VeilRhythm.followUp(2, VeilAttack.STRIKE, VeilRhythm.SWEEP_RANGE + 0.5, SLAM));
        assertNull(VeilRhythm.followUp(2, VeilAttack.STRIKE, VeilRhythm.THRUST_RANGE + 0.5, SLAM), "out of reach");
        assertEquals(VeilAttack.SLAM, VeilRhythm.followUp(3, VeilAttack.SWEEP_RAGE, 5.0, SLAM));
        assertNull(VeilRhythm.followUp(1, VeilAttack.SWEEP, 4.0, SLAM), "single blows in phase 1");
        assertNull(VeilRhythm.followUp(3, VeilAttack.SLAM, 4.0, SLAM), "the slam ends the string");
    }

    @Test
    void theOpenersHandOverBeforeTheirClipsEnd() {
        assertTrue(VeilAttack.STRIKE.spec.recoveryEnd() < VeilAttack.STRIKE.spec.length());
        assertTrue(VeilAttack.SWEEP_RAGE.spec.recoveryEnd() < VeilAttack.SWEEP_RAGE.spec.length());
        assertTrue(VeilAttack.SWEEP.spec.blendIn() > 0 && VeilAttack.SLAM.spec.blendIn() > 0, "the second blows blend in");
    }

    @Test
    void pausesStayInTheirRange() {
        RandomSource random = RandomSource.create(3L);
        for (int i = 0; i < 50; i++) {
            int pause = VeilRhythm.pause(24, 40, random);
            assertTrue(pause >= 24 && pause <= 40, String.valueOf(pause));
        }
        assertEquals(8, VeilRhythm.pause(8, 8, random));
    }

    @Test
    void inPhaseThreeItWalksRoundTheStrip() {
        Vec3 left = new Vec3(-10.0, 0.0, 2.0);
        Vec3 right = new Vec3(10.0, 0.0, -2.0);
        Vec3 corner = VeilFightGoal.round(left, right);
        assertTrue(corner.x < 0.0 && Math.abs(corner.z) > 15.5, "first along its own side to an end: " + corner);
        assertFalse(VeilFightGoal.crossesStrip(left, corner));
        Vec3 next = VeilFightGoal.round(corner, right);
        assertTrue(next.x > 0.0 && Math.abs(next.z) > 15.5, "across the end: " + next);
        assertFalse(VeilFightGoal.crossesStrip(corner, next));
        assertEquals(right, VeilFightGoal.round(next, right));
        Vec3 off = VeilFightGoal.round(new Vec3(1.0, 0.0, 3.0), right);
        assertTrue(off.x > 4.5 && off.z == 3.0, "off the strip to its prey's side: " + off);
        assertEquals(new Vec3(-8.0, 0.0, 10.0), VeilFightGoal.round(left, new Vec3(-8.0, 0.0, 10.0)), "same side");
    }

    /** Review M1 #1: hovering over the pit it takes no step up, so it never heads off across the plinth. */
    @Test
    void overThePitItGetsOffAwayFromThePlinth() {
        Vec3 prey = new Vec3(12.0, 0.0, 0.0);
        Vec3 off = VeilFightGoal.round(new Vec3(-3.0, 0.0, 0.0), prey);
        assertTrue(off.x < -4.5 && off.z == 0.0, "off on its own side: " + off);
        assertTrue(VeilFightGoal.round(new Vec3(-3.0, 0.0, -2.5), prey).x < -4.5, "still beside the plinth");
        assertTrue(VeilFightGoal.round(new Vec3(-3.0, 0.0, 4.0), prey).x > 4.5, "past the plinth: toward its prey");
        assertTrue(VeilFightGoal.round(new Vec3(3.0, 0.0, 1.0), prey).x > 4.5, "its prey on its own side");
    }

    /** Review M1 #2: over the pit it glides, at the pace it walks (walking with weight settles at 0.98 v² / 0.454). */
    @Test
    void itGlidesOffThePitAtItsWalk() {
        double speed = 0.23;
        double walk = 1.85 * speed;
        double glide = VeilFightGoal.glideAtItsWalk(1.85, speed) * speed;
        assertEquals(0.98 * walk * walk / (1.0 - 0.6 * 0.91), glide, 1.0E-9);
        assertTrue(glide > 0.3, "a pace, not a crawl: " + glide);
    }
}
