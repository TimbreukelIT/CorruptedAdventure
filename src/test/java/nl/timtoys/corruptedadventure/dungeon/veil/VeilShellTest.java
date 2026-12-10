package nl.timtoys.corruptedadventure.dungeon.veil;

import nl.timtoys.corruptedadventure.dungeon.SamplePlans;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** The rock round De Onderkerk: thick in the deep, and enough under the courtyard's collapse bed over the crypt. */
class VeilShellTest {
    private static final DungeonPlan PLAN = VeilPlans.plan();
    private static final Map<Long, RoleBuffer> ROLES = SamplePlans.roles(PLAN);

    private static Voxel at(int x, int y, int z) {
        return SamplePlans.at(PLAN, ROLES, x, y, z);
    }

    private static boolean open(Voxel v) {
        return !v.equals(Voxel.KEEP) && v.role().open();
    }

    @Test
    void fourLayersOfRockLieBetweenTheCryptAndTheCollapseBed() {
        int highest = Integer.MIN_VALUE;
        for (int x = VeilDungeonLayout.CRYPT.minX(); x <= VeilDungeonLayout.CRYPT.maxX(); x++) {
            for (int z = VeilDungeonLayout.CRYPT.minZ(); z <= VeilDungeonLayout.CRYPT.maxZ(); z++) {
                for (int y = VeilDungeonLayout.CRYPT.minY(); y < VeilCloisterLayout.BED; y++) {
                    if (open(at(x, y, z))) {
                        highest = Math.max(highest, y);
                    }
                }
            }
        }
        int rock = VeilCloisterLayout.BED - 1 - highest;
        assertTrue(rock >= 4, "rock between the crypt's air (top " + highest + ") and the bed at " + VeilCloisterLayout.BED
                + ": " + rock);
    }

    @Test
    void deepAirHasThreeLayersOfShellOrBuildingRoundIt() {
        int checked = 0;
        for (Map.Entry<Long, RoleBuffer> chunk : ROLES.entrySet()) {
            RoleBuffer b = chunk.getValue();
            var core = b.core();
            for (int y = core.minY(); y <= Math.min(core.maxY(), -13); y++) {
                for (int z = core.minZ(); z <= core.maxZ(); z++) {
                    for (int x = core.minX(); x <= core.maxX(); x++) {
                        if (!b.isSet(x, y, z) || !b.get(x, y, z).role().open()) {
                            continue;
                        }
                        checked++;
                        for (int dx = -3; dx <= 3; dx++) {
                            for (int dy = -3; dy <= 3; dy++) {
                                for (int dz = -3; dz <= 3; dz++) {
                                    Voxel v = at(x + dx, y + dy, z + dz);
                                    assertTrue(!v.equals(Voxel.KEEP) || y + dy > 0, "untouched rock at " + (x + dx) + " "
                                            + (y + dy) + " " + (z + dz) + " beside the air at " + x + " " + y + " " + z);
                                }
                            }
                        }
                    }
                }
            }
        }
        assertTrue(checked > 5000, "deep open voxels: " + checked);
    }
}
