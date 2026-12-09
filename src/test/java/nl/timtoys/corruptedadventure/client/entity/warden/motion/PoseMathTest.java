package nl.timtoys.corruptedadventure.client.entity.warden.motion;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The small pure parts of the client motion: model space, the head's pitch, the flinch and the step smoothing. */
class PoseMathTest {
    @Test
    void modelSpaceHasItsFrontAtMinusZAndItsRightAtPlusX() {
        // Yaw 0 faces south (+z); its right hand is west (-x).
        double[] front = ModelSpace.toModel(0.0, 1.0, 0.0F);
        assertEquals(0.0, front[0], 1.0E-9);
        assertEquals(-1.0, front[1], 1.0E-9);
        double[] right = ModelSpace.toModel(-1.0, 0.0, 0.0F);
        assertEquals(1.0, right[0], 1.0E-9);
        assertEquals(0.0, right[1], 1.0E-9);
        // Yaw 90 faces west (-x).
        double[] west = ModelSpace.toModel(-1.0, 0.0, 90.0F);
        assertEquals(0.0, west[0], 1.0E-9);
        assertEquals(-1.0, west[1], 1.0E-9);
    }

    @Test
    void theFlinchRisesQuicklyAndEasesBack() {
        assertEquals(0.0F, Flinch.envelope(0, 10, 0.5F));
        assertEquals(0.0F, Flinch.envelope(10, 10, 0.0F), 1.0E-6F);
        assertEquals(1.0F, Flinch.envelope(8, 10, 0.0F), 1.0E-6F);
        float later = Flinch.envelope(4, 10, 0.0F);
        assertTrue(later > 0.0F && later < 1.0F, "at 0.6: " + later);
        assertEquals(0.0F, Flinch.envelope(1, 10, 1.0F), 1.0E-6F);
    }

    @Test
    void theFlinchLeansAwayFromTheHit() {
        // Hit from the front (-z): the top leans back, a positive rotation x.
        float[] front = Flinch.lean(0.0F, -1.0F, 3.0F);
        assertEquals(3.0F, front[0], 1.0E-6F);
        assertEquals(0.0F, front[1], 1.0E-6F);
        // Hit from its right (+x): the top leans left, a positive rotation z.
        float[] right = Flinch.lean(1.0F, 0.0F, 3.0F);
        assertEquals(0.0F, right[0], 1.0E-6F);
        assertEquals(3.0F, right[1], 1.0E-6F);
    }

    @Test
    void aStepIsClimbedButAFallOrTeleportIsNot() {
        // One block up in a tick: the model follows at a quarter block per tick.
        assertEquals(64.25, StepSmoother.follow(64.0, 65.0, 1.0, true), 1.0E-9);
        assertEquals(64.125, StepSmoother.follow(64.0, 65.0, 0.5, true), 1.0E-9);
        assertEquals(64.0, StepSmoother.follow(64.0, 65.0, 0.0, true), 1.0E-9);
        // Slow rises and falls are not held back.
        assertEquals(64.1, StepSmoother.follow(64.0, 64.1, 1.0, true), 1.0E-9);
        assertEquals(63.0, StepSmoother.follow(64.0, 63.0, 1.0, true), 1.0E-9);
        // In the air or far away: at once.
        assertEquals(65.0, StepSmoother.follow(64.0, 65.0, 1.0, false), 1.0E-9);
        assertEquals(70.0, StepSmoother.follow(64.0, 70.0, 1.0, true), 1.0E-9);
    }

    @Test
    void aTargetBelowTipsTheHeadDown() {
        // A player below: the warden's xRot is positive (vanilla: down), GeckoLib passes -xRot as the head pitch.
        float xRot = 20.0F;
        float rotX = WardenPose.pitchTarget(-xRot, 35.0F) * (float) (Math.PI / 180.0);
        // GeckoLib turns a bone with rotationX(rotX); the model's front is -z.
        Vector3f face = new Quaternionf().rotationX(rotX).transform(new Vector3f(0.0F, 0.0F, -1.0F));
        assertTrue(face.y < -0.3F, "the face points down: " + face);
        // Above it the head stays level, and far below it stops at its limit.
        assertEquals(0.0F, WardenPose.pitchTarget(15.0F, 35.0F), 0.0F);
        assertEquals(-35.0F, WardenPose.pitchTarget(-60.0F, 35.0F), 0.0F);
    }
}
