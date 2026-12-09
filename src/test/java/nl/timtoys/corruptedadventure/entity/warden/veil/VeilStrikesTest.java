package nl.timtoys.corruptedadventure.entity.warden.veil;

import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VeilStrikesTest {
    private static final Vec3 SOUTH = new Vec3(0.0, 0.0, 1.0);

    @Test
    void sweepHitsInFrontButNotBehind() {
        assertTrue(VeilStrikes.inArc(Vec3.ZERO, SOUTH, new Vec3(5.0, 0.0, 1.0), 7.5, 105.0));
        assertFalse(VeilStrikes.inArc(Vec3.ZERO, SOUTH, new Vec3(0.0, 0.0, -5.0), 7.5, 105.0));
        assertFalse(VeilStrikes.inArc(Vec3.ZERO, SOUTH, new Vec3(0.0, 0.0, 9.0), 7.5, 105.0));
    }

    @Test
    void thrustIsANarrowLane() {
        assertTrue(VeilStrikes.inLane(Vec3.ZERO, SOUTH, new Vec3(1.0, 0.0, 9.0), 10.0, 1.7));
        assertFalse(VeilStrikes.inLane(Vec3.ZERO, SOUTH, new Vec3(3.0, 0.0, 5.0), 10.0, 1.7));
        assertFalse(VeilStrikes.inLane(Vec3.ZERO, SOUTH, new Vec3(0.0, 0.0, -2.0), 10.0, 1.7));
    }

    @Test
    void plinthAndPedestalsStayWhenTheFloorFalls() {
        assertFalse(VeilCloisterLayout.inCollapseStrip(0, 0));
        assertTrue(VeilCloisterLayout.inCollapseStrip(0, 5));
        assertFalse(VeilCloisterLayout.inCollapseStrip(VeilCloisterLayout.PEDESTAL, VeilCloisterLayout.PEDESTAL));
    }

    @Test
    void pitStepsClimbOneBlockAtATimeUpToTheFloor() {
        int end = VeilCloisterLayout.COLLAPSE_HALF_Z;
        assertEquals(-2, VeilCloisterLayout.pitStepTop(end));
        for (int z = 2; z < end; z++) {
            int rise = VeilCloisterLayout.pitStepTop(z + 1) - VeilCloisterLayout.pitStepTop(z);
            assertTrue(rise == 0 || rise == 1, "step at " + z);
        }
        assertEquals(VeilCloisterLayout.BED, VeilCloisterLayout.pitStepTop(2));
    }
}
