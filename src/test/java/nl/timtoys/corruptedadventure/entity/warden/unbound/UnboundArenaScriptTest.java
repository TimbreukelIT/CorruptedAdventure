package nl.timtoys.corruptedadventure.entity.warden.unbound;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The centre of The Chained Pit only shrinks: a ring that fell again after a reload does not widen it back. */
class UnboundArenaScriptTest {
    @Test
    void theFirstRingSetsTheRadius() {
        assertEquals(8.7F, UnboundArenaScript.centreAfter(0.0F, 8.7), 1.0E-6F);
    }

    @Test
    void aSmallerRingShrinksIt() {
        assertEquals(7.0F, UnboundArenaScript.centreAfter(8.7F, 7.0), 1.0E-6F);
    }

    @Test
    void aWiderRingAfterAReloadLeavesIt() {
        assertEquals(4.9F, UnboundArenaScript.centreAfter(4.9F, 8.7), 1.0E-6F);
    }

    @Test
    void aPartThatIsNotTheCentreLeavesIt() {
        assertEquals(4.9F, UnboundArenaScript.centreAfter(4.9F, 0.0), 1.0E-6F);
        assertEquals(0.0F, UnboundArenaScript.centreAfter(0.0F, 0.0), 1.0E-6F);
    }
}
