package nl.timtoys.corruptedadventure.entity.warden.motion;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WardenClockTest {
    @Test
    void aClipStartsWhereTheServerAlreadyIs() {
        assertEquals(0.0, WardenClock.catchUp(100, 100, 0));
        assertEquals(10.0, WardenClock.catchUp(110, 100, 0), "out of view for 10 ticks");
        assertEquals(6.0, WardenClock.catchUp(110, 100, 4), "minus the blend in front");
    }

    @Test
    void neverNegativeAndZeroWithoutATrigger() {
        assertEquals(0.0, WardenClock.catchUp(102, 100, 4));
        assertEquals(0.0, WardenClock.catchUp(500, WardenClock.NO_TRIGGER, 0));
        assertEquals(0.0, WardenClock.catchUp(99, 100, 0));
    }

    @Test
    void eventsAJumpSkippedAreStale() {
        assertFalse(WardenClock.isStale(10.0, 10.5));
        assertFalse(WardenClock.isStale(10.0, 12.0));
        assertTrue(WardenClock.isStale(10.0, 12.5));
    }

    @Test
    void instructionsSplitIntoTokens() {
        List<WardenInstruction> tokens = WardenInstruction.parseAll("contact; shake:1.5:16;\nDust:3;");
        assertEquals(3, tokens.size());
        assertTrue(tokens.get(0).is(WardenInstruction.CONTACT));
        assertEquals(1.5F, tokens.get(1).floatArg(0, 0.0F));
        assertEquals(16.0F, tokens.get(1).floatArg(1, 0.0F));
        assertEquals(7.0F, tokens.get(1).floatArg(2, 7.0F), "a missing argument");
        assertTrue(tokens.get(2).is(WardenInstruction.DUST), "names are lower case");
        assertTrue(WardenInstruction.hasContact("dust:1;contact;"));
        assertFalse(WardenInstruction.hasContact("contacts;"));
        assertTrue(WardenInstruction.parseAll(" ; ").isEmpty());
    }

    @Test
    void aBlockbenchListReadsLikeOneLine() {
        List<WardenInstruction> tokens = WardenInstruction.parseAll("[contact;, shake:1.5:16;]");
        assertEquals(2, tokens.size());
        assertTrue(tokens.get(0).is(WardenInstruction.CONTACT));
        assertTrue(tokens.get(1).is(WardenInstruction.SHAKE));
        assertEquals(16.0F, tokens.get(1).floatArg(1, 0.0F), "no bracket left on the last argument");
        assertTrue(WardenInstruction.hasContact("[contact]"));
        assertTrue(WardenInstruction.parseAll("[]").isEmpty());
    }
}
