package nl.timtoys.corruptedadventure.client.entity.warden.motion;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CriticalDamperTest {
    @Test
    void itReachesANewLookInAboutSixTicksWithoutOvershoot() {
        CriticalDamper damper = new CriticalDamper(WardenPose.HEAD_OMEGA);
        float max = 0.0F;
        for (int frame = 0; frame < 6 * 4; frame++) {
            max = Math.max(max, damper.step(30.0F, 0.25F));
        }
        assertTrue(damper.value() > 30.0F * 0.95F, "after 6 ticks: " + damper.value());
        assertTrue(max <= 30.0F + 1.0E-3F, "overshoot to " + max);
        for (int frame = 0; frame < 40; frame++) {
            damper.step(30.0F, 0.25F);
        }
        assertEquals(30.0F, damper.value(), 0.01F);
    }

    @Test
    void theFrameRateDoesNotChangeThePath() {
        CriticalDamper coarse = new CriticalDamper(WardenPose.HEAD_OMEGA);
        CriticalDamper fine = new CriticalDamper(WardenPose.HEAD_OMEGA);
        for (int tick = 0; tick < 5; tick++) {
            coarse.step(-25.0F, 1.0F);
            for (int frame = 0; frame < 8; frame++) {
                fine.step(-25.0F, 0.125F);
            }
            assertEquals(coarse.value(), fine.value(), 1.0E-3F, "tick " + tick);
        }
    }

    @Test
    void noTimeIsNoMove() {
        CriticalDamper damper = new CriticalDamper(WardenPose.HEAD_OMEGA);
        damper.reset(5.0F);
        assertEquals(5.0F, damper.step(20.0F, 0.0F));
    }
}
