package nl.timtoys.corruptedadventure.dungeon.plan;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.SamplePlans;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class DungeonPlanDeterminismTest {
    private static final TerrainProbe HILLS = SamplePlans.probe((x, z) -> 3 + (int) (4 * Math.sin(x / 9.0) * Math.cos(z / 7.0)));

    @Test
    void theSameSeedGivesTheSamePlan() {
        assertEquals(SamplePlans.sample(HILLS, 42L), SamplePlans.sample(HILLS, 42L));
        assertEquals(SamplePlans.sample(), SamplePlans.sample());
    }

    @Test
    void eightThreadsAtOnceAgreeOnThePlanAndItsRoles() throws Exception {
        DungeonPlan expected = SamplePlans.sample(HILLS, 7L);
        Map<Long, Integer> expectedRoles = hashes(expected);
        ExecutorService pool = Executors.newFixedThreadPool(8);
        try {
            List<Future<DungeonPlan>> plans = new ArrayList<>();
            List<Future<Map<Long, Integer>>> roles = new ArrayList<>();
            for (int i = 0; i < 8; i++) {
                plans.add(pool.submit(() -> SamplePlans.sample(HILLS, 7L)));
                roles.add(pool.submit(() -> hashes(SamplePlans.sample(HILLS, 7L))));
            }
            for (int i = 0; i < 8; i++) {
                assertEquals(expected, plans.get(i).get());
                assertEquals(expectedRoles, roles.get(i).get());
            }
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void theRolesHaveSomethingToCompare() {
        Map<Long, Integer> roles = hashes(SamplePlans.sample(HILLS, 7L));
        assertNotEquals(0, roles.size());
    }

    /** A hash of every chunk's roles and links in its core. */
    private static Map<Long, Integer> hashes(DungeonPlan plan) {
        Map<Long, Integer> hashes = new TreeMap<>();
        for (Map.Entry<Long, RoleBuffer> entry : SamplePlans.roles(plan).entrySet()) {
            RoleBuffer b = entry.getValue();
            BoundingBox core = b.core();
            int hash = 1;
            for (int y = core.minY(); y <= core.maxY(); y++) {
                for (int z = core.minZ(); z <= core.maxZ(); z++) {
                    for (int x = core.minX(); x <= core.maxX(); x++) {
                        hash = 31 * hash + b.get(x, y, z).pack();
                        hash = 31 * hash + b.links(x, y, z);
                    }
                }
            }
            hashes.put(entry.getKey(), hash);
        }
        return hashes;
    }
}
