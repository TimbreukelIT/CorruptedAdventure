package nl.timtoys.corruptedadventure.dungeon.encounter;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EncounterScalingTest {
    @Test
    void aGenericWaveGrowsAShareRoundedUpPerExtraPlayer() {
        assertEquals(3, EncounterScaling.genericSize(3, 1, 0.3));
        assertEquals(4, EncounterScaling.genericSize(3, 2, 0.3));
        assertEquals(6, EncounterScaling.genericSize(3, 4, 0.3));
        assertEquals(2, EncounterScaling.genericSize(2, 1, 0.3));
        assertEquals(3, EncounterScaling.genericSize(2, 2, 0.25));
        assertEquals(0, EncounterScaling.genericSize(0, 3, 0.3));
        assertEquals(3, EncounterScaling.genericSize(3, 0, 0.3), "no players counts as one");
    }

    @Test
    void healthGrowsAShareInStepsOfAPlayer() {
        assertEquals(1.0, EncounterScaling.healthFactor(1, 0.2), 1.0E-9);
        assertEquals(1.2, EncounterScaling.healthFactor(2, 0.2), 1.0E-9);
        assertEquals(1.6, EncounterScaling.healthFactor(4, 0.2), 1.0E-9);
    }

    @Test
    void fourAtOnceSoloTenWithFourPlayersNeverMore() {
        assertEquals(4, EncounterScaling.aliveCap(1, 4, 2, 10));
        assertEquals(6, EncounterScaling.aliveCap(2, 4, 2, 10));
        assertEquals(10, EncounterScaling.aliveCap(4, 4, 2, 10));
        assertEquals(10, EncounterScaling.aliveCap(8, 4, 2, 10));
        assertEquals(1, EncounterScaling.aliveCap(1, 0, 0, 10), "at least one");
    }

    @Test
    void aBurstIsWhatTheWaveOwesWithinTheRoomAndTheRunsCap() {
        assertEquals(4, EncounterScaling.burst(6, 0, 0, 40, 4));
        assertEquals(2, EncounterScaling.burst(6, 4, 4, 40, 2));
        assertEquals(0, EncounterScaling.burst(6, 4, 4, 40, 0), "no room");
        assertEquals(0, EncounterScaling.burst(6, 6, 6, 40, 4), "the wave is out");
        assertEquals(1, EncounterScaling.burst(6, 0, 39, 40, 4), "the run's cap");
        assertEquals(0, EncounterScaling.burst(6, 0, 40, 40, 4));
        assertEquals(0, EncounterScaling.burst(6, 0, 0, 40, -2), "over the cap is no room");
    }
}
