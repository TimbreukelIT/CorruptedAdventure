package nl.timtoys.corruptedadventure.entity.warden.sun;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The sweep's damage follows the blade: the wedge of the tick, low far out, over the head close in. */
class GlaiveArcTest {
    private static final GlaiveArc FRONT = new GlaiveArc(38.4F, -26.8F, 3.6F, 4.7F, 10.3F, 0.83F);
    private static final double PLAYER = 1.8;

    @Test
    void hitsAFighterInTheWedgeNearTheTip() {
        assertTrue(FRONT.hits(0.0, 9.5, 0.0, PLAYER));
    }

    @Test
    void missesOutsideTheWedge() {
        // 60 degrees to its left: the blade passed there last tick, or comes there next.
        double angle = Math.toRadians(60.0);
        assertFalse(FRONT.hits(Math.sin(angle) * 9.0, Math.cos(angle) * 9.0, 0.0, PLAYER));
    }

    @Test
    void theEdgeOverlapsTheNeighbouringTick() {
        double angle = Math.toRadians(41.0);
        assertTrue(FRONT.hits(Math.sin(angle) * 9.5, Math.cos(angle) * 9.5, 0.0, PLAYER));
    }

    @Test
    void passesOverAFighterUnderTheBlade() {
        assertFalse(FRONT.hits(0.0, 5.0, 0.0, PLAYER));
    }

    @Test
    void missesBeyondTheTip() {
        assertFalse(FRONT.hits(0.0, 11.5, 0.0, PLAYER));
    }

    @Test
    void aJumpClearsTheBladeNearTheTip() {
        // A jump lifts the feet 1.25 blocks: enough over the tip (0.83 high), not further in where the blade rises.
        assertFalse(FRONT.hits(0.0, 10.3, 1.25, PLAYER));
        assertTrue(FRONT.hits(0.0, 10.3, 0.0, PLAYER));
        assertTrue(FRONT.hits(0.0, 9.0, 1.25, PLAYER));
    }

    @Test
    void theBladeRunsFromTheHandDownToTheTip() {
        assertEquals(4.7, FRONT.bladeHeight(2.0), 1.0E-6);
        assertEquals(0.83, FRONT.bladeHeight(10.3), 1.0E-6);
        assertEquals(0.83, FRONT.bladeHeight(12.0), 1.0E-6);
        assertEquals((4.7 + 0.83) / 2.0, FRONT.bladeHeight((3.6 + 10.3) / 2.0), 1.0E-6);
    }

    @Test
    void theMeasuredSweepsAreContinuous() {
        // Each tick starts where the last one ended, so no fighter falls between two ticks.
        for (var arcs : java.util.List.of(SunWardenMotion.SWEEP_ARCS, SunWardenMotion.SWEEP_RETURN_ARCS,
                SunWardenMotion.LUNGE_ARCS)) {
            for (int i = 1; i < arcs.size(); i++) {
                assertEquals(arcs.get(i - 1).toDeg(), arcs.get(i).fromDeg(), 1.0E-6);
            }
        }
        assertEquals(SunWardenMotion.SWEEP.activeEnd() - SunWardenMotion.SWEEP.activeStart() + 1,
                SunWardenMotion.SWEEP_ARCS.size());
        assertEquals(SunWardenMotion.SWEEP_RAGE.activeEnd() - SunWardenMotion.SWEEP_RAGE.activeStart() + 1,
                SunWardenMotion.SWEEP_RAGE_ARCS.size());
        assertEquals(SunWardenMotion.SWEEP_RETURN.activeEnd() - SunWardenMotion.SWEEP_RETURN.activeStart() + 1,
                SunWardenMotion.SWEEP_RETURN_ARCS.size());
        assertEquals(SunWardenMotion.LUNGE_SWEEP.activeEnd() - SunWardenMotion.LUNGE_SWEEP.activeStart() + 1,
                SunWardenMotion.LUNGE_ARCS.size());
    }
}
