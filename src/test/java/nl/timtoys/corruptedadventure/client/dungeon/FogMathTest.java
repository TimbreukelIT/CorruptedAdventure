package nl.timtoys.corruptedadventure.client.dungeon;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The dungeon fog's numbers (D6): sight per density, the lamps' thinning, the thickest wins, easing without jumps. */
class FogMathTest {
    private static final float EPSILON = 1.0e-4F;

    @Test
    void densityGivesTheSightOfTheConcept() {
        assertEquals(16.0F, FogMath.sight(0.2F), EPSILON);
        assertEquals(10.0F, FogMath.sight(0.5F), EPSILON);
        assertEquals(8.0F, FogMath.sight(0.6F), EPSILON);
        assertEquals(4.0F, FogMath.sight(0.8F), EPSILON);
        assertEquals(FogMath.MIN_SIGHT, FogMath.sight(1.0F), EPSILON);
        assertEquals(FogMath.SIGHT_RANGE, FogMath.sight(-1.0F), EPSILON);
        assertEquals(FogMath.SIGHT_RANGE, FogMath.sight(Float.NaN), EPSILON);
        assertEquals(4.0F * FogMath.FAR_PER_SIGHT, FogMath.far(0.8F, 0.0F), EPSILON);
    }

    @Test
    void lampsThinTheMist() {
        float dark = FogMath.far(0.8F, 0.0F);
        float oneLamp = FogMath.far(0.8F, 0.5F);
        float allLamps = FogMath.far(0.8F, 1.0F);
        assertTrue(oneLamp > dark, "a lamp pushes the far plane out");
        assertTrue(allLamps > oneLamp);
        assertEquals(12.0F, FogMath.sight(FogMath.thinned(0.8F, 0.5F)), EPSILON);
        assertEquals(FogMath.SIGHT_RANGE * FogMath.FAR_PER_SIGHT, allLamps, EPSILON);
        assertEquals(dark, FogMath.far(0.8F, -3.0F), EPSILON);
    }

    @Test
    void theThickestFogWins() {
        assertEquals(9.2F, FogMath.combine(40.0F, 9.2F, 1.0F), EPSILON);
        assertEquals(6.0F, FogMath.combine(6.0F, 9.2F, 1.0F), EPSILON, "a nearer fog of another source stays");
        assertEquals(40.0F, FogMath.combine(40.0F, 9.2F, 0.0F), EPSILON);
        for (float amount = 0.0F; amount <= 1.0F; amount += 0.05F) {
            float far = FogMath.combine(40.0F, 9.2F, amount);
            assertTrue(far <= 40.0F && far >= 9.2F - EPSILON, "never further than the other source at " + amount);
        }
    }

    @Test
    void theFarPlaneEasesWithoutAJump() {
        float far = 46.0F;
        float target = 9.2F;
        float previous = far;
        int ticks = 0;
        while (Math.abs(far - target) > 0.05F * Math.abs(46.0F - target) && ticks < 100) {
            far = FogMath.approach(far, target);
            assertTrue(far < previous, "monotone");
            assertTrue(far >= target, "no overshoot");
            assertTrue(previous - far <= (46.0F - target) * 0.2F, "no jump");
            previous = far;
            ticks++;
        }
        assertEquals(FogMath.EASE_TICKS, ticks, 1, "about a second to 95 %");
    }

    @Test
    void theStrengthStepsLinearlyInASecond() {
        float amount = 0.0F;
        for (int tick = 1; tick <= FogMath.EASE_TICKS; tick++) {
            float next = FogMath.step(amount, 1.0F);
            assertEquals(1.0F / FogMath.EASE_TICKS, next - amount, EPSILON);
            amount = next;
        }
        assertEquals(1.0F, amount, EPSILON);
        assertEquals(1.0F, FogMath.step(1.0F, 1.0F), EPSILON);
        assertEquals(1.0F - 1.0F / FogMath.EASE_TICKS, FogMath.step(1.0F, 0.0F), EPSILON);
    }

    @Test
    void theMistIsDarkWithoutLightAndPaleByALamp() {
        assertEquals(FogMath.DARK, FogMath.brightness(0.0F), EPSILON);
        assertEquals(FogMath.BRIGHT, FogMath.brightness(1.0F), EPSILON);
        assertTrue(FogMath.brightness(0.5F) > FogMath.DARK && FogMath.brightness(0.5F) < FogMath.BRIGHT);
    }
}
