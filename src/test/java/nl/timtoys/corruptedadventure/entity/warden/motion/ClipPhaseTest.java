package nl.timtoys.corruptedadventure.entity.warden.motion;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ClipPhaseTest {
    @Test
    void aFrozenPartialTickThatFallsBackCountsOnce() {
        ClipPhase clip = new ClipPhase();
        clip.restart(100.0, 0.0);
        // Frozen: the partial tick sits at 1.0, then /tick step moves the game one tick and it falls back.
        assertEquals(1.0, clip.advance(101.0, 1.0), 1.0E-9);
        assertEquals(1.0, clip.advance(100.4, 1.0), 1.0E-9, "falling back does not lower the mark");
        assertEquals(1.0, clip.advance(101.0, 1.0), 1.0E-9, "climbing back to the mark is not counted again");
        assertEquals(1.5, clip.advance(101.5, 1.0), 1.0E-9);
    }

    @Test
    void timeIsTheIntegratedSpeedFromItsStart() {
        ClipPhase clip = new ClipPhase();
        assertEquals(4.0, clip.restart(10.0, 4.0), 1.0E-9, "a catch-up start");
        assertEquals(5.0, clip.advance(12.0, 0.5), 1.0E-9);
        assertEquals(7.0, clip.advance(13.0, 2.0), 1.0E-9);
        assertEquals(7.0, clip.time(), 1.0E-9);
    }

    @Test
    void theFirstTickOnlySetsTheMark() {
        ClipPhase clip = new ClipPhase();
        assertEquals(0.0, clip.advance(50.0, 1.0), 1.0E-9);
        assertEquals(1.0, clip.advance(51.0, 1.0), 1.0E-9);
    }
}
