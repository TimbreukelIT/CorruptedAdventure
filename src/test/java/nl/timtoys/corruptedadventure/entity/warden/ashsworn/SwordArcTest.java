package nl.timtoys.corruptedadventure.entity.warden.ashsworn;

import nl.timtoys.corruptedadventure.entity.warden.motion.WardenAttackSpec;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The swings' damage follows the sword: the wedge of the tick, also across his back, low far out, over the head close in. */
class SwordArcTest {
    private static final SwordArc FRONT = new SwordArc(-25.0F, 20.0F, 3.4F, 3.5F, 10.2F, 0.9F);
    /** A tick across his back, from his right-back over ±180 to his left-back. */
    private static final SwordArc BACK = new SwordArc(-160.0F, 160.0F, 3.1F, 3.7F, 9.6F, 1.1F);
    private static final double PLAYER = 1.8;

    private static double left(double angle, double distance) {
        return Math.sin(Math.toRadians(angle)) * distance;
    }

    private static double forward(double angle, double distance) {
        return Math.cos(Math.toRadians(angle)) * distance;
    }

    @Test
    void hitsAFighterInTheWedgeNearTheTip() {
        assertTrue(FRONT.hits(0.0, 9.5, 0.0, PLAYER));
    }

    @Test
    void missesOutsideTheWedge() {
        assertFalse(FRONT.hits(left(60.0, 9.0), forward(60.0, 9.0), 0.0, PLAYER));
        assertFalse(FRONT.hits(left(-60.0, 9.0), forward(-60.0, 9.0), 0.0, PLAYER));
    }

    @Test
    void theEdgeOverlapsTheNeighbouringTicks() {
        assertTrue(FRONT.hits(left(24.0, 9.5), forward(24.0, 9.5), 0.0, PLAYER));
        assertTrue(FRONT.hits(left(-29.0, 9.5), forward(-29.0, 9.5), 0.0, PLAYER));
    }

    @Test
    void aWedgeAcrossHisBackTakesTheShortWayRound() {
        // From -160 to 160 the short way passes behind him (180), not in front (0).
        assertTrue(BACK.hits(left(180.0, 9.0), forward(180.0, 9.0), 0.0, PLAYER));
        assertTrue(BACK.hits(left(-170.0, 9.0), forward(-170.0, 9.0), 0.0, PLAYER));
        assertFalse(BACK.hits(left(0.0, 9.0), forward(0.0, 9.0), 0.0, PLAYER));
        assertFalse(BACK.hits(left(120.0, 9.0), forward(120.0, 9.0), 0.0, PLAYER));
        assertEquals(180.0F, Math.abs(BACK.middleDeg()), 1.0E-4F);
    }

    @Test
    void passesOverAFighterUnderTheBlade() {
        assertFalse(FRONT.hits(0.0, 3.0, 0.0, PLAYER));
    }

    @Test
    void missesBeyondTheTip() {
        assertFalse(FRONT.hits(0.0, 11.5, 0.0, PLAYER));
    }

    @Test
    void aJumpClearsTheBladeNearTheTip() {
        assertFalse(FRONT.hits(0.0, 10.2, 1.4, PLAYER));
        assertTrue(FRONT.hits(0.0, 10.2, 0.0, PLAYER));
    }

    @Test
    void halfATurnInOneTickIsRefused() {
        assertThrows(IllegalArgumentException.class, () -> new SwordArc(-90.0F, 90.0F, 3.0F, 3.0F, 9.0F, 1.0F));
    }

    @Test
    void theMeasuredSwingsAreContinuousAndOnePerDamageTick() {
        check(AshswornMotion.SWEEP, AshswornMotion.SWEEP_ARCS);
        check(AshswornMotion.BACKHAND, AshswornMotion.BACKHAND_ARCS);
    }

    private static void check(WardenAttackSpec spec, List<SwordArc> arcs) {
        assertEquals(spec.activeTicks(), arcs.size(), spec.clip() + ": one wedge per damage tick");
        for (int i = 1; i < arcs.size(); i++) {
            // Each tick starts where the last one ended, so no fighter falls between two ticks.
            assertEquals(0.0F, SwordArc.wrap(arcs.get(i - 1).toDeg() - arcs.get(i).fromDeg()), 1.0E-4F, spec.clip());
        }
    }
}
