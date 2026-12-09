package nl.timtoys.corruptedadventure.entity.warden.motion;

import net.minecraft.util.Mth;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WardenTurnTest {
    private static final float MAX = 9.0F;
    private static final float ACCEL = 2.5F;

    @Test
    void neverTurnsFasterThanTheCapNorChangesSpeedFasterThanTheAcceleration() {
        WardenTurn turn = new WardenTurn();
        float yaw = 0.0F;
        float last = 0.0F;
        for (int tick = 0; tick < 60; tick++) {
            float next = turn.step(yaw, 150.0F, MAX, ACCEL);
            float omega = Mth.wrapDegrees(next - yaw);
            assertTrue(Math.abs(omega) <= MAX + 1.0E-3F, "tick " + tick + ": " + omega);
            assertTrue(Math.abs(omega - last) <= ACCEL + 1.0E-3F || Math.abs(omega) < Math.abs(last),
                    "tick " + tick + ": " + last + " -> " + omega);
            last = omega;
            yaw = next;
        }
        assertEquals(150.0F, yaw, 1.0E-3F);
        assertEquals(0.0F, turn.omega(), 1.0E-3F);
    }

    @Test
    void itStartsSlowly() {
        WardenTurn turn = new WardenTurn();
        assertEquals(ACCEL, turn.step(0.0F, 90.0F, MAX, ACCEL), 1.0E-4F);
    }

    @Test
    void itTakesTheShortWayAcrossTheWrap() {
        WardenTurn turn = new WardenTurn();
        float yaw = 170.0F;
        for (int tick = 0; tick < 30; tick++) {
            float next = turn.step(yaw, -170.0F, MAX, ACCEL);
            assertTrue(Mth.wrapDegrees(next - yaw) >= -1.0E-3F, "turns the short way, past 180");
            yaw = next;
        }
        assertEquals(0.0F, Mth.wrapDegrees(yaw + 170.0F), 1.0E-3F);
    }

    @Test
    void itDoesNotOvershootASmallTurn() {
        WardenTurn turn = new WardenTurn();
        float yaw = 0.0F;
        for (int tick = 0; tick < 20; tick++) {
            yaw = turn.step(yaw, 4.0F, MAX, ACCEL);
            assertTrue(yaw <= 4.0F + 1.0E-3F, "overshoot " + yaw);
        }
        assertEquals(4.0F, yaw, 1.0E-3F);
    }

    @Test
    void aStopStartsTheNextTurnFromRest() {
        WardenTurn turn = new WardenTurn();
        float yaw = 0.0F;
        for (int tick = 0; tick < 5; tick++) {
            yaw = turn.step(yaw, 120.0F, MAX, ACCEL);
        }
        turn.stop();
        assertEquals(ACCEL, Mth.wrapDegrees(turn.step(yaw, 120.0F, MAX, ACCEL) - yaw), 1.0E-4F);
    }
}
