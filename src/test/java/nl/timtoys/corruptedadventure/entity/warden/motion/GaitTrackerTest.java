package nl.timtoys.corruptedadventure.entity.warden.motion;

import nl.timtoys.corruptedadventure.entity.warden.motion.GaitTracker.Gait;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class GaitTrackerTest {
    @Test
    void walkingHasHysteresis() {
        assertEquals(Gait.STILL, GaitTracker.classify(Gait.STILL, 0.12F, 0.0F));
        assertEquals(Gait.WALK, GaitTracker.classify(Gait.STILL, 0.2F, 0.0F));
        assertEquals(Gait.WALK, GaitTracker.classify(Gait.WALK, 0.1F, 0.0F), "keeps walking down to 0.08");
        assertEquals(Gait.STILL, GaitTracker.classify(Gait.WALK, 0.05F, 0.0F));
    }

    @Test
    void turningOnTheSpotHasASide() {
        assertEquals(Gait.TURN_RIGHT, GaitTracker.classify(Gait.STILL, 0.0F, 3.0F));
        assertEquals(Gait.TURN_LEFT, GaitTracker.classify(Gait.STILL, 0.0F, -3.0F));
        assertEquals(Gait.STILL, GaitTracker.classify(Gait.STILL, 0.0F, 1.0F));
        assertEquals(Gait.TURN_LEFT, GaitTracker.classify(Gait.TURN_LEFT, 0.0F, -1.0F), "keeps turning down to 0.75");
        assertEquals(Gait.STILL, GaitTracker.classify(Gait.TURN_LEFT, 0.0F, -0.5F));
    }

    @Test
    void walkingWinsOverTurning() {
        assertEquals(Gait.WALK, GaitTracker.classify(Gait.TURN_RIGHT, 0.3F, 5.0F));
    }
}
