package nl.timtoys.corruptedadventure.dungeon.gen;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.SamplePlans;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ShellPassTest {
    private static final PassContext NONE = new PassContext(null, List.of(), null, null);

    @Test
    void oneAirVoxelGetsACubeOfShell() {
        RoleBuffer b = new RoleBuffer(new BoundingBox(0, -20, 0, 15, 20, 15));
        b.put(8, 5, 8, Voxel.of(Role.AIR), 1);
        b.put(8, -15, 8, Voxel.of(Role.AIR), 1);
        new ShellPass().run(b, NONE);
        assertEquals(5 * 5 * 5 - 1, count(b, 8, 5, 8, 2), "two thick up high");
        assertEquals(Voxel.KEEP, b.get(8, 8, 8));
        assertEquals(7 * 7 * 7 - 1, count(b, 8, -15, 8, 3), "three thick deep down");
        assertEquals(Voxel.KEEP, b.get(8, -19, 8));
        assertEquals(Voxel.of(Role.AIR), b.get(8, 5, 8), "the shell does not overwrite");
    }

    @Test
    void everyOpenVoxelOfTheSampleHasItsShell() {
        DungeonPlan plan = SamplePlans.sample();
        Map<Long, RoleBuffer> roles = SamplePlans.roles(plan);
        int open = 0;
        for (RoleBuffer b : roles.values()) {
            BoundingBox core = b.core();
            for (int y = core.minY(); y <= core.maxY(); y++) {
                for (int z = core.minZ(); z <= core.maxZ(); z++) {
                    for (int x = core.minX(); x <= core.maxX(); x++) {
                        if (!b.isSet(x, y, z) || !b.get(x, y, z).role().open()) {
                            continue;
                        }
                        open++;
                        int thick = y < ShellPass.DEEP ? ShellPass.THICK_DEEP : ShellPass.THICK;
                        for (int dy = -thick; dy <= thick; dy++) {
                            for (int dz = -thick; dz <= thick; dz++) {
                                for (int dx = -thick; dx <= thick; dx++) {
                                    assertTrue(SamplePlans.at(plan, roles, x + dx, y + dy, z + dz) != Voxel.KEEP,
                                            "open at " + x + " " + y + " " + z + " sees the world at " + (x + dx) + " "
                                                    + (y + dy) + " " + (z + dz));
                                }
                            }
                        }
                    }
                }
            }
        }
        assertTrue(open > 1000, "open voxels: " + open);
    }

    private static int count(RoleBuffer b, int cx, int cy, int cz, int r) {
        int shell = 0;
        for (int y = cy - r; y <= cy + r; y++) {
            for (int z = cz - r; z <= cz + r; z++) {
                for (int x = cx - r; x <= cx + r; x++) {
                    if (b.get(x, y, z).role() == Role.SHELL) {
                        shell++;
                    }
                }
            }
        }
        return shell;
    }
}
