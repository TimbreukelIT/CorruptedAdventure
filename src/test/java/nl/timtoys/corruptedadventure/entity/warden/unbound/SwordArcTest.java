package nl.timtoys.corruptedadventure.entity.warden.unbound;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The sword arc's damage follows the blade: the wedge of the tick, low far out, high close in. */
class SwordArcTest {
    private static final SwordArc FRONT = new SwordArc(-30.0F, 30.0F, 2.5F, 5.5F, 11.0F, 1.0F);
    private static final double PLAYER = 1.8;

    @Test
    void hitsAFighterInTheWedgeNearThePoint() {
        assertTrue(FRONT.hits(0.0, 10.0, 0.0, PLAYER));
    }

    @Test
    void missesOutsideTheWedge() {
        double angle = Math.toRadians(60.0);
        assertFalse(FRONT.hits(Math.sin(angle) * 9.0, Math.cos(angle) * 9.0, 0.0, PLAYER));
    }

    @Test
    void passesOverAFighterCloseIn() {
        assertFalse(FRONT.hits(0.0, 3.0, 0.0, PLAYER));
    }

    @Test
    void missesBeyondThePoint() {
        assertFalse(FRONT.hits(0.0, 12.5, 0.0, PLAYER));
    }

    @Test
    void theMeasuredSweepsAreContinuousWithOneSectorPerDamageTick() {
        for (List<SwordArc> arcs : List.of(UnboundWardenMotion.SWEEP_ARCS, UnboundWardenMotion.SWEEP_DRIFT_ARCS)) {
            for (int i = 1; i < arcs.size(); i++) {
                assertEquals(arcs.get(i - 1).toDeg(), arcs.get(i).fromDeg(), 1.0E-6);
            }
            assertEquals(UnboundWardenMotion.SWEEP.activeEnd() - UnboundWardenMotion.SWEEP.activeStart() + 1, arcs.size());
        }
        assertEquals(UnboundWardenMotion.SWEEP_DRIFT.activeEnd() - UnboundWardenMotion.SWEEP_DRIFT.activeStart() + 1,
                UnboundWardenMotion.SWEEP_DRIFT_ARCS.size());
        double reach = UnboundWardenMotion.SWEEP_ARCS.stream().mapToDouble(SwordArc::tipDist).max().orElseThrow();
        assertEquals(UnboundWardenMotion.SWEEP_REACH, reach, 1.0E-3);
    }

    @Test
    void theBladeComesDownToAFighterBetweenItsEdges() {
        // From the inner edge to the outer one a standing fighter is hit in every sector; just inside, not in all.
        for (List<SwordArc> arcs : List.of(UnboundWardenMotion.SWEEP_ARCS, UnboundWardenMotion.SWEEP_DRIFT_ARCS)) {
            double inner = SwordArc.innerEdge(arcs, PLAYER);
            double outer = SwordArc.outerEdge(arcs);
            assertTrue(inner < outer - 0.5, "a band to hit in: " + inner + " to " + outer);
            for (SwordArc arc : arcs) {
                for (double distance : new double[]{inner + 0.01, (inner + outer) / 2.0, outer - 0.01}) {
                    assertTrue(hitsInTheMiddle(arc, distance), arc + " at " + distance);
                }
            }
            assertTrue(arcs.stream().anyMatch(arc -> !hitsInTheMiddle(arc, inner - 0.1)), "over a head just inside");
        }
    }

    @Test
    void theStancesKeepTheirMeasuredEdges() {
        // Hanging higher, the drifting blade comes down farther out (MOTION §5.0, measured in Blockbench).
        assertEquals(6.42, UnboundWardenMotion.SWEEP_INNER, 0.01);
        assertEquals(7.36, UnboundWardenMotion.SWEEP_DRIFT_INNER, 0.01);
        assertEquals(UnboundWardenMotion.SWEEP_INNER, UnboundWardenMotion.sweepInner(1), 1.0E-9);
        assertEquals(UnboundWardenMotion.SWEEP_DRIFT_INNER, UnboundWardenMotion.sweepInner(2), 1.0E-9);
        assertEquals(UnboundWardenMotion.SWEEP_DRIFT_OUTER + UnboundWardenMotion.SWEEP_DRIFT_STEP,
                UnboundWardenMotion.sweepOuter(2), 1.0E-9);
    }

    private static boolean hitsInTheMiddle(SwordArc arc, double distance) {
        double middle = Math.toRadians((arc.fromDeg() + arc.toDeg()) / 2.0);
        return arc.hits(Math.sin(middle) * distance, Math.cos(middle) * distance, 0.0, PLAYER);
    }
}
