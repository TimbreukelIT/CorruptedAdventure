package nl.timtoys.corruptedadventure.client.entity.warden.motion;

import nl.timtoys.corruptedadventure.client.entity.warden.motion.SpringChainState.Swing;
import nl.timtoys.corruptedadventure.entity.warden.motion.SpringChain;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SpringChainStateTest {
    private static final SpringChain CLOTH = Springs.cloth(List.of("a", "b", "c"));

    /** Runs {@code ticks} ticks of a constant drive in frames of {@code frame} ticks, starting at {@code start}. */
    private static int run(SpringChainState state, int start, int ticks, Swing drive, float frame) {
        for (int tick = start; tick < start + ticks; tick++) {
            state.push(tick, drive);
            for (float t = frame; t <= 1.0F + 1.0E-4F; t += frame) {
                state.step(tick + t, frame, 1.0F);
            }
        }
        return start + ticks;
    }

    @Test
    void aSteadyDriveBendsTheChainAndItsEndHangsFurthest() {
        SpringChainState state = new SpringChainState(CLOTH);
        run(state, 0, 400, new Swing(6.0F, 0.0F), 0.25F);
        // Bone 0 hangs at the drive, each bone further out by the tip gain.
        assertEquals(6.0F, state.relativeX(0), 0.05F);
        assertEquals(6.0F * 0.3F, state.relativeX(1), 0.05F);
        assertEquals(6.0F * 0.3F, state.relativeX(2), 0.05F);
        assertEquals(0.0F, state.relativeZ(0), 1.0E-4F);
    }

    @Test
    void whenTheDriveStopsItSwingsBackToTheClip() {
        SpringChainState state = new SpringChainState(CLOTH);
        int tick = run(state, 0, 100, new Swing(0.0F, 8.0F), 0.25F);
        run(state, tick, 400, Swing.NONE, 0.25F);
        for (int i = 0; i < 3; i++) {
            assertEquals(0.0F, state.relativeZ(i), 0.05F);
        }
    }

    @Test
    void theEndOfTheChainFollowsLater() {
        SpringChainState state = new SpringChainState(CLOTH);
        int peak0 = -1;
        int peak2 = -1;
        float best0 = 0.0F;
        float best2 = 0.0F;
        float absolute2 = 0.0F;
        // One tick's kick, then let it ring.
        for (int tick = 0; tick < 60; tick++) {
            state.push(tick, tick == 0 ? new Swing(40.0F, 0.0F) : Swing.NONE);
            for (int frame = 1; frame <= 4; frame++) {
                state.step(tick + frame * 0.25, 0.25F, 1.0F);
            }
            absolute2 = state.relativeX(0) + state.relativeX(1) + state.relativeX(2);
            if (state.relativeX(0) > best0) {
                best0 = state.relativeX(0);
                peak0 = tick;
            }
            if (absolute2 > best2) {
                best2 = absolute2;
                peak2 = tick;
            }
        }
        assertTrue(peak0 >= 0 && peak2 > peak0, "root peaks at " + peak0 + ", end at " + peak2);
    }

    @Test
    void noBoneAddsMoreThanItsMaximum() {
        SpringChainState state = new SpringChainState(CLOTH);
        run(state, 0, 200, new Swing(500.0F, -500.0F), 0.25F);
        for (int i = 0; i < 3; i++) {
            assertTrue(Math.abs(state.relativeX(i)) <= CLOTH.maxDeg() + 1.0E-4F);
            assertTrue(Math.abs(state.relativeZ(i)) <= CLOTH.maxDeg() + 1.0E-4F);
        }
    }

    @Test
    void aControllerBoneFadesItOut() {
        SpringChainState state = new SpringChainState(CLOTH);
        int tick = run(state, 0, 200, new Swing(6.0F, 0.0F), 0.25F);
        for (int t = tick; t < tick + 40; t++) {
            state.push(t, new Swing(6.0F, 0.0F));
            state.step(t + 1.0, 1.0F, 0.0F);
        }
        assertEquals(0.0F, state.relativeX(0), 0.01F);
    }

    @Test
    void theFrameRateBarelyChangesTheSwing() {
        SpringChainState coarse = new SpringChainState(CLOTH);
        SpringChainState fine = new SpringChainState(CLOTH);
        for (int tick = 0; tick < 30; tick++) {
            Swing drive = tick < 5 ? new Swing(10.0F, -4.0F) : Swing.NONE;
            coarse.push(tick, drive);
            fine.push(tick, drive);
            coarse.step(tick + 1.0, 1.0F, 1.0F);
            for (int frame = 1; frame <= 8; frame++) {
                fine.step(tick + frame / 8.0, 0.125F, 1.0F);
            }
            for (int i = 0; i < 3; i++) {
                assertEquals(fine.relativeX(i), coarse.relativeX(i), 0.6F, "tick " + tick + " bone " + i);
            }
        }
    }

    @Test
    void theDriveLagsTurningAndSpeedingUp() {
        // Back strip (lever +z): turning right swings its end to the right (+x), i.e. a positive rotation z.
        Swing turn = SpringChainState.drive(CLOTH, 9.0F, 0.0F, 0.0F, 0.0F, 1.4F, 0.0F, 0.0F, 0.0F);
        assertTrue(turn.z() > 0.0F && Math.abs(turn.x()) < 1.0E-6F, turn.toString());
        // Speeding up forward (accel −z) leaves the end behind (+z): a negative rotation x.
        Swing start = SpringChainState.drive(CLOTH, 0.0F, 0.0F, -0.01F, 0.0F, 1.4F, 0.0F, 0.0F, 0.0F);
        assertTrue(start.x() < 0.0F, start.toString());
        // The clip leans the torso forward: the cloth stays behind.
        Swing lean = SpringChainState.drive(CLOTH, 0.0F, 0.0F, 0.0F, 0.0F, 1.4F, 5.0F, 0.0F, WardenPose.PARENT_GAIN);
        assertTrue(lean.x() < 0.0F, lean.toString());
    }
}
