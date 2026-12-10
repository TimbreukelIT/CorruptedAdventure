package nl.timtoys.corruptedadventure.dungeon.gen;

import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.SamplePlans;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.Element;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ChunkIndexTest {
    @Test
    void theIndexIsTheBruteForceAnswerOver200Chunks() {
        DungeonPlan plan = SamplePlans.sample();
        ChunkIndex index = ChunkIndex.of(plan);
        BoundingBox world = plan.site().world(plan.bounds());
        int minX = SectionPos.blockToSectionCoord(world.minX()) - 2;
        int minZ = SectionPos.blockToSectionCoord(world.minZ()) - 2;
        int spanX = SectionPos.blockToSectionCoord(world.maxX()) + 2 - minX + 1;
        int spanZ = SectionPos.blockToSectionCoord(world.maxZ()) + 2 - minZ + 1;
        Random random = new Random(99L);
        int nonEmpty = 0;
        for (int i = 0; i < 200; i++) {
            ChunkPos chunk = new ChunkPos(minX + random.nextInt(spanX), minZ + random.nextInt(spanZ));
            List<Element> expected = plan.elements().stream().filter(element -> {
                BoundingBox reach = plan.site().world(ChunkIndex.reach(element));
                return reach.maxX() >= chunk.getMinBlockX() && reach.minX() <= chunk.getMaxBlockX()
                        && reach.maxZ() >= chunk.getMinBlockZ() && reach.minZ() <= chunk.getMaxBlockZ();
            }).toList();
            assertEquals(expected, index.at(chunk), "chunk " + chunk);
            if (!expected.isEmpty()) {
                nonEmpty++;
            }
        }
        assertTrue(nonEmpty > 20, "the chunks drawn hit the dungeon: " + nonEmpty);
    }

    @Test
    void everyElementSitsInsideTheBounds() {
        DungeonPlan plan = SamplePlans.sample();
        for (Element element : plan.elements()) {
            BoundingBox reach = ChunkIndex.reach(element);
            assertTrue(plan.bounds().isInside(reach.minX(), reach.minY(), reach.minZ())
                    && plan.bounds().isInside(reach.maxX(), reach.maxY(), reach.maxZ()), element.id());
        }
    }

    @Test
    void theSamePlanKeepsItsIndex() {
        DungeonPlan plan = SamplePlans.sample();
        assertSame(ChunkIndex.of(plan), ChunkIndex.of(plan));
    }
}
