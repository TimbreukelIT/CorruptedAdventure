package nl.timtoys.corruptedadventure.client.entity.warden.fx;

import nl.timtoys.corruptedadventure.entity.warden.motion.WardenInstruction;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The pure parts of the warden fx: the shake's fall-off and the particle keyframes' effect. */
class WardenFxClientTest {
    @Test
    void aShakeIsFullAtTheSourceAndGoneAtItsRadiusAndEnd() {
        assertEquals(1.5F, WardenShake.strength(1.5F, 16.0F, 0.0, 0.0F), 1.0E-6F);
        assertEquals(1.5F * 0.25F, WardenShake.strength(1.5F, 16.0F, 8.0, 0.0F), 1.0E-6F);
        assertEquals(1.5F * 0.25F, WardenShake.strength(1.5F, 16.0F, 0.0, WardenShake.DURATION / 2.0F), 1.0E-6F);
        assertEquals(0.0F, WardenShake.strength(1.5F, 16.0F, 16.0, 0.0F));
        assertEquals(0.0F, WardenShake.strength(1.5F, 16.0F, 0.0, WardenShake.DURATION));
    }

    @Test
    void aShakeNeverExceedsTheSubtleCap() {
        // User choice Q7: at most about 2 degrees.
        assertTrue(WardenShake.MAX_DEGREES <= 2.0F);
        assertTrue(WardenShake.MAX_RADIUS <= 16.0F);
        assertEquals(WardenShake.MAX_DEGREES, WardenShake.strength(9.0F, 16.0F, 0.0, 0.0F), 1.0E-6F);
    }

    @Test
    void theInstructionsReachTheClientAsTokens() {
        List<WardenInstruction> tokens = WardenInstruction.parseAll("contact; shake:1.5:12;dust:6");
        assertEquals(3, tokens.size());
        assertTrue(tokens.get(1).is(WardenInstruction.SHAKE));
        assertEquals(1.5F, tokens.get(1).floatArg(0, 1.0F));
        assertEquals(12.0F, tokens.get(1).floatArg(1, 16.0F));
        assertEquals(6.0F, tokens.get(2).floatArg(0, 8.0F));
    }

    @Test
    void aParticleEffectIsAnIdWithAnOptionalCount() {
        FxParticle one = FxParticle.parse("minecraft:flash");
        assertEquals("minecraft:flash", one.id().toString());
        assertEquals(1, one.count());
        FxParticle six = FxParticle.parse(" minecraft:flame | 6 ");
        assertEquals("minecraft:flame", six.id().toString());
        assertEquals(6, six.count());
        assertEquals(FxParticle.MAX_COUNT, FxParticle.parse("minecraft:flame|999").count());
        assertEquals(1, FxParticle.parse("minecraft:flame|many").count());
        assertNull(FxParticle.parse("Not An Id"));
        assertNull(FxParticle.parse(""));
        assertNull(FxParticle.parse(null));
    }
}
