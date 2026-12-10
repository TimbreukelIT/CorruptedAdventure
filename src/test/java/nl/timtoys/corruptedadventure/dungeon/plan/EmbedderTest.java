package nl.timtoys.corruptedadventure.dungeon.plan;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.SamplePlans;
import nl.timtoys.corruptedadventure.temple.TempleLayout;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmbedderTest {
    private static final Map<String, TerrainProbe> TERRAINS = Map.of(
            "flat", SamplePlans.flat(0),
            "high", SamplePlans.flat(30),
            "steep", SamplePlans.probe((x, z) -> x),
            "steep the other way", SamplePlans.probe((x, z) -> -z / 2),
            "stepped", SamplePlans.probe((x, z) -> 6 * Math.floorDiv(x + z, 12)),
            "hills", SamplePlans.probe((x, z) -> (int) (10 * Math.sin(x / 13.0) + 8 * Math.cos(z / 11.0))));

    @Test
    void everyTerrainGetsAPlanNearTheTemple() {
        int reach = TempleLayout.MAX_REACH;
        for (Map.Entry<String, TerrainProbe> terrain : TERRAINS.entrySet()) {
            for (long seed = 0; seed < 8; seed++) {
                DungeonPlan plan = SamplePlans.sample(terrain.getValue(), seed);
                BoundingBox b = plan.bounds();
                assertTrue(b.minX() >= -reach && b.maxX() <= reach && b.minZ() >= -reach && b.maxZ() <= reach,
                        terrain.getKey() + ", seed " + seed + ": " + b);
                assertEquals(List.of(), PlanChecks.problems(plan), terrain.getKey() + ", seed " + seed);
            }
        }
    }

    @Test
    void whenNothingFitsTheFallbackIsTakenAndCounted() {
        TerrainProbe underWater = new TerrainProbe() {
            @Override
            public int surface(int x, int z) {
                return 0;
            }

            @Override
            public int floor(int x, int z) {
                return -12;
            }
        };
        long before = Embedder.fallbacks();
        DungeonPlan plan = SamplePlans.sample(underWater, 3L);
        assertTrue(Embedder.fallbacks() > before, "counted");
        assertEquals(List.of(), PlanChecks.problems(plan), "the fallback is a proper plan");
    }

    @Test
    void theFirstFittingTryWinsInAFixedOrder() {
        List<Integer> tried = new ArrayList<>();
        int found = Embedder.firstFit(5L, 16, i -> {
            tried.add(i);
            return i;
        }, i -> i >= 3, () -> -1);
        assertEquals(3, found);
        assertEquals(List.of(0, 1, 2, 3), tried);
        long before = Embedder.fallbacks();
        assertEquals(-1, Embedder.firstFit(5L, 4, i -> i, i -> false, () -> -1));
        assertEquals(before + 1, Embedder.fallbacks());
        assertEquals(Embedder.subSeed(9L, 2), Embedder.subSeed(9L, 2));
        assertTrue(Embedder.subSeed(9L, 2) != Embedder.subSeed(9L, 3));
    }
}
