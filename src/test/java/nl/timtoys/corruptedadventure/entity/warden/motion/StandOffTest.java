package nl.timtoys.corruptedadventure.entity.warden.motion;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StandOffTest {
    @Test
    void itStopsBelowStopAndWalksOnlyBeyondGo() {
        StandOff standOff = new StandOff(5.0, 7.0);
        assertTrue(standOff.wantsToMove(9.0));
        assertTrue(standOff.wantsToMove(5.5), "still walking between the two");
        assertFalse(standOff.wantsToMove(4.9));
        assertFalse(standOff.wantsToMove(6.5), "still standing between the two");
        assertFalse(standOff.wantsToMove(7.0));
        assertTrue(standOff.wantsToMove(7.1));
    }

    @Test
    void aPlayerOnTheEdgeDoesNotMakeItTwitch() {
        StandOff standOff = new StandOff(5.0, 7.0);
        standOff.wantsToMove(4.0);
        for (int tick = 0; tick < 60; tick++) {
            assertFalse(standOff.wantsToMove(5.5 + 0.4 * Math.sin(tick)));
        }
    }

    @Test
    void goMayNotLieBelowStop() {
        assertThrows(IllegalArgumentException.class, () -> new StandOff(7.0, 5.0));
    }
}
