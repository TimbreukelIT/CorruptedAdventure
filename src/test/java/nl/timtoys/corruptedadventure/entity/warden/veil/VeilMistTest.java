package nl.timtoys.corruptedadventure.entity.warden.veil;

import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VeilMistTest {
    /**
     * Review M1 #5: out of the mist into a pedestal's light, its box never stands in the pedestal (box against block:
     * along x or z, not straight-line), and it stays in the light.
     */
    @Test
    void itComesOutBesideThePedestalNotInIt() {
        int p = VeilCloisterLayout.PEDESTAL;
        Vec3 pedestal = new Vec3(p, 0.0, p);
        for (double dx = -5.0; dx <= 5.0; dx += 0.25) {
            for (double dz = -5.0; dz <= 5.0; dz += 0.25) {
                if (dx * dx + dz * dz > 25.0) {
                    // Out of the light it comes from anywhere.
                    continue;
                }
                Vec3 prey = pedestal.add(dx, 0.0, dz);
                Vec3 toward = pedestal.subtract(prey);
                Vec3 dir = toward.lengthSqr() < 0.25 ? new Vec3(1.0, 0.0, 0.0) : toward.normalize();
                Vec3 spot = VeilMist.clearOfPedestals(prey, dir);
                assertEquals(VeilMist.APPEARS_AT, spot.distanceTo(prey), 1.0E-3, "as far from its prey");
                double clear = VeilMist.pedestalGap(spot, pedestal);
                assertTrue(clear >= VeilMist.PEDESTAL_CLEAR, "prey at " + prey + ": " + spot + " is " + clear + " off");
                assertTrue(spot.distanceTo(pedestal) <= 5.0 + 1.25, "still in the pedestal's light: " + spot);
            }
        }
    }

    @Test
    void awayFromThePedestalsItComesOutStraight() {
        Vec3 prey = new Vec3(0.0, 0.0, 8.0);
        Vec3 dir = new Vec3(0.0, 0.0, -1.0);
        assertEquals(new Vec3(0.0, 0.0, 8.0 - VeilMist.APPEARS_AT), VeilMist.clearOfPedestals(prey, dir));
    }
}
