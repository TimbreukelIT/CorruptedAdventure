package nl.timtoys.corruptedadventure.entity.warden.veil;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VeilBladeTest {
    private static final VeilBlade FRONT = new VeilBlade(30.0F, -30.0F, 2.0F, 3.0F, 8.0F, 1.0F);

    @Test
    void hitsOnlyInItsWedgeAndReach() {
        assertTrue(FRONT.hits(0.0, 6.0, 0.0, 1.8), "straight ahead, under the tip");
        assertTrue(FRONT.hits(2.0, 6.0, 0.0, 1.8), "a little to its left");
        assertFalse(FRONT.hits(6.0, 3.0, 0.0, 1.8), "to its left, out of the wedge");
        assertFalse(FRONT.hits(0.0, -6.0, 0.0, 1.8), "behind it");
        assertFalse(FRONT.hits(0.0, 9.5, 0.0, 1.8), "past the tip");
    }

    @Test
    void theBladePassesOverAFighterCloseIn() {
        assertFalse(FRONT.hits(0.0, 2.5, 0.0, 1.8), "under the hand, 3 high");
        assertTrue(FRONT.hits(0.0, 2.5, 1.5, 1.8), "on a step, up into it");
        assertTrue(Math.abs(FRONT.bladeHeight(5.0) - 2.0) < 1.0E-6, "halfway from hand to tip");
    }

    @Test
    void underTheBladeTheArmCatchesAFighter() {
        assertTrue(FRONT.hitsUnder(0.0, 2.5, 0.0, 1.8), "under the hand");
        assertFalse(FRONT.hitsUnder(0.0, 6.0, 0.0, 1.8), "where the blade crosses them it is the blade's hit");
        assertFalse(FRONT.hitsUnder(0.0, 2.5, -7.0, 1.8), "down in the pit below it");
        assertFalse(FRONT.hitsUnder(0.0, 7.5, 2.0, 1.8), "jumping over the blade near its tip");
        assertFalse(FRONT.hitsUnder(6.0, 1.0, 0.0, 1.8), "beside the wedge");
    }

    /** Review M1 #4: from its body out to the tip, a fighter in the wedge is hit by the blade or under it. */
    @Test
    void theMeasuredCutsLeaveNoSafeSpotCloseIn() {
        for (List<VeilBlade> blades : List.of(VeilWardenMotion.SWEEP_BLADE, VeilWardenMotion.STRIKE_BLADE,
                VeilWardenMotion.REAR_BLADE)) {
            for (VeilBlade blade : blades) {
                double middle = Math.toRadians((blade.fromDeg() + blade.toDeg()) / 2.0F);
                for (double distance = 1.6; distance <= blade.tipDist(); distance += 0.1) {
                    double left = Math.sin(middle) * distance;
                    double forward = Math.cos(middle) * distance;
                    assertTrue(blade.hits(left, forward, 0.0, 1.8) || blade.hitsUnder(left, forward, 0.0, 1.8),
                            blade + " at " + distance);
                }
            }
        }
    }

    @Test
    void theWedgeMayRunPastBehindIt() {
        VeilBlade rear = new VeilBlade(-150.0F, -210.0F, 2.0F, 1.0F, 7.0F, 1.0F);
        assertTrue(rear.hits(0.0, -5.0, 0.0, 1.8), "straight behind");
        assertTrue(rear.hits(1.5, -5.0, 0.0, 1.8), "behind, a little to its left (past -180)");
        assertTrue(rear.hits(-1.5, -5.0, 0.0, 1.8), "behind, a little to its right");
        assertFalse(rear.hits(0.0, 5.0, 0.0, 1.8), "in front");
    }

    @Test
    void theThrustHitsItsLane() {
        VeilBlade staff = new VeilBlade(0.0F, 0.0F, 3.0F, 1.0F, 9.0F, 1.0F);
        assertTrue(staff.hitsLane(1.0, 7.0, 0.0, 1.8, 1.5));
        assertFalse(staff.hitsLane(2.0, 7.0, 0.0, 1.8, 1.5), "beside the lane");
        assertFalse(staff.hitsLane(0.0, 10.5, 0.0, 1.8, 1.5), "past the foot");
        assertFalse(staff.hitsLane(0.0, -2.0, 0.0, 1.8, 1.5), "behind");
    }

    @Test
    void theMeasuredBlowsReachWhereItStopsWalking() {
        // It stops 4.5 blocks off (middle to middle) and steps 0.8 into a sweep: the blade crosses a fighter there.
        for (double distance : new double[]{4.5 - 0.8, 4.5}) {
            for (VeilBlade blade : VeilWardenMotion.SWEEP_BLADE) {
                assertTrue(hitsInTheMiddle(blade, distance), "sweep at " + distance + ": " + blade);
            }
        }
        // Out of the mist it lunges onto its prey.
        double struck = VeilMist.APPEARS_AT - VeilWardenMotion.STRIKE_LUNGE;
        for (VeilBlade blade : VeilWardenMotion.STRIKE_BLADE) {
            assertTrue(hitsInTheMiddle(blade, struck), "strike " + blade);
        }
        // Behind it, at the distance from which a fighter hits its back.
        for (VeilBlade blade : VeilWardenMotion.REAR_BLADE) {
            assertTrue(hitsInTheMiddle(blade, 4.5), "rear sweep " + blade);
        }
        // It thrusts only beyond the sweep's range; the lunge brings it in.
        VeilBlade staff = VeilWardenMotion.THRUST_STAFF.getLast();
        for (double from : new double[]{VeilRhythm.SWEEP_RANGE + 0.1, VeilRhythm.THRUST_RANGE}) {
            double at = from - VeilWardenMotion.THRUST_LUNGE;
            assertTrue(staff.hitsLane(0.0, at, 0.0, 1.8, VeilWardenMotion.THRUST_HALF_WIDTH), "thrust from " + from);
        }
    }

    private static boolean hitsInTheMiddle(VeilBlade blade, double distance) {
        double middle = Math.toRadians((blade.fromDeg() + blade.toDeg()) / 2.0F);
        return blade.hits(Math.sin(middle) * distance, Math.cos(middle) * distance, 0.0, 1.8);
    }
}
