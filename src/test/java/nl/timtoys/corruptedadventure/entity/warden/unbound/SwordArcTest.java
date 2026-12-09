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
    void theBladeComesDownToAFighterFromItsInnerEdge() {
        // Between SWEEP_INNER and the point a standing fighter is hit somewhere in each sector; well inside, never.
        for (SwordArc arc : UnboundWardenMotion.SWEEP_ARCS) {
            double middle = Math.toRadians((arc.fromDeg() + arc.toDeg()) / 2.0);
            double distance = UnboundWardenMotion.SWEEP_REACH - 0.5;
            assertTrue(arc.hits(Math.sin(middle) * distance, Math.cos(middle) * distance, 0.0, 1.8));
            double under = UnboundWardenMotion.SWEEP_INNER - 1.5;
            assertFalse(arc.hits(Math.sin(middle) * under, Math.cos(middle) * under, 0.0, 1.8));
        }
    }
}
