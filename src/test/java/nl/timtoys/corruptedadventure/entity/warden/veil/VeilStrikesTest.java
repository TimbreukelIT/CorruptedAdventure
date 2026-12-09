package nl.timtoys.corruptedadventure.entity.warden.veil;

import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VeilStrikesTest {
    @Test
    void nearIsFlat() {
        assertTrue(VeilStrikes.near(Vec3.ZERO, new Vec3(3.0, 9.0, 4.0), 5.0));
        assertFalse(VeilStrikes.near(Vec3.ZERO, new Vec3(3.0, 0.0, 4.1), 5.0));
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
