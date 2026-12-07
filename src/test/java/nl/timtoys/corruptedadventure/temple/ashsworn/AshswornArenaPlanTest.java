package nl.timtoys.corruptedadventure.temple.ashsworn;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AshswornArenaPlanTest {
    private static final int RING = 2;
    private static final int CROSS = 1;
    private static final double REACH = 4.0;

    @Test
    void thePedestalsStandOnTheLavaRingEachWithABridge() {
        assertEquals(4, AshswornArenaPlan.pedestals().size());
        for (AshswornArenaPlan.Cell pedestal : AshswornArenaPlan.pedestals()) {
            assertTrue(AshswornArenaPlan.isChannel(pedestal.u(), pedestal.w(), RING, CROSS), "on the ring: " + pedestal);
            assertTrue(AshswornArenaPlan.isBridge(pedestal.u(), pedestal.w(), REACH), "cold round " + pedestal);
        }
    }

    @Test
    void theChannelsSpareTheDaisAndStayInTheArena() {
        for (int u = -30; u <= 30; u++) {
            for (int w = -30; w <= 30; w++) {
                if (AshswornArenaPlan.isChannel(u, w, RING, CROSS)) {
                    assertTrue(AshswornArenaPlan.inArena(u, w));
                    assertFalse(AshswornArenaPlan.isDais(u, w));
                }
            }
        }
    }

    @Test
    void theRingCannotBeCrossedOutwardWithoutABridgeOrAJump() {
        // Along a diagonal-free line away from the cross and the bridges the ring is a real gap.
        int lava = 0;
        for (int u = 0; u <= 27; u++) {
            if (AshswornArenaPlan.isChannel(u, 3, RING, CROSS) && !AshswornArenaPlan.isBridge(u, 3, REACH) && u > 0) {
                lava++;
            }
        }
        assertTrue(lava >= 1, "lava between the middle and the wall");
    }
}
