package nl.timtoys.corruptedadventure.entity.warden.veil;

import org.junit.jupiter.api.Test;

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
        // It stops 4.5 blocks off (middle to middle): its blows must hit a fighter standing there.
        for (VeilBlade blade : VeilWardenMotion.SWEEP_BLADE) {
            float middle = (blade.fromDeg() + blade.toDeg()) / 2.0F;
            double left = Math.sin(Math.toRadians(middle)) * 4.5;
            double forward = Math.cos(Math.toRadians(middle)) * 4.5;
            assertTrue(blade.hits(left, forward, 0.0, 1.8), "sweep " + blade);
        }
        for (VeilBlade blade : VeilWardenMotion.STRIKE_BLADE) {
            float middle = (blade.fromDeg() + blade.toDeg()) / 2.0F;
            double left = Math.sin(Math.toRadians(middle)) * 4.0;
            double forward = Math.cos(Math.toRadians(middle)) * 4.0;
            assertTrue(blade.hits(left, forward, 0.0, 1.8), "strike " + blade);
        }
        assertTrue(VeilWardenMotion.THRUST_STAFF.getLast().hitsLane(0.0, 4.5 + VeilWardenMotion.THRUST_LUNGE, 0.0, 1.8,
                VeilWardenMotion.THRUST_HALF_WIDTH), "thrust");
    }
}
