package nl.timtoys.corruptedadventure.worldgen.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.Element;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** D3: the guard boxes hold every underground block, its shell and the margin, and nothing of the surface. */
class GuardVolumesTest {
    private static final Direction[] FACINGS = {Direction.SOUTH, Direction.WEST, Direction.NORTH, Direction.EAST};

    @Test
    void theBoxesHoldEveryUndergroundBlockItsModuleAndItsDeepestShell() {
        for (Direction facing : FACINGS) {
            DungeonPlan plan = SamplePlans.plan(facing);
            List<BoundingBox> boxes = GuardVolumes.of(plan);
            for (Element element : plan.elements()) {
                if (element.surface()) {
                    continue;
                }
                Shape shape = element.shape();
                BoundingBox b = shape.bounds();
                for (int x = b.minX(); x <= b.maxX(); x++) {
                    for (int y = b.minY(); y <= b.maxY(); y++) {
                        for (int z = b.minZ(); z <= b.maxZ(); z++) {
                            if (!shape.contains(x, y, z)) {
                                continue;
                            }
                            for (Direction d : Direction.values()) {
                                for (int k = 0; k <= GuardVolumes.SHELL_DEEP; k++) {
                                    BlockPos world = plan.site().world(new BlockPos(x, y, z).relative(d, k));
                                    assertTrue(inAny(boxes, world), facing + " " + element.id() + " " + world);
                                }
                            }
                        }
                    }
                }
                BoundingBox module = element.module().bounds();
                assertTrue(inAny(boxes, plan.site().world(new BlockPos(module.minX(), module.minY(), module.minZ()))));
                assertTrue(inAny(boxes, plan.site().world(new BlockPos(module.maxX(), module.maxY(), module.maxZ()))));
            }
        }
    }

    @Test
    void surfaceElementsAreNotGuarded() {
        for (Direction facing : FACINGS) {
            DungeonPlan plan = SamplePlans.plan(facing);
            assertFalse(inAny(GuardVolumes.of(plan), plan.site().world(0, 2, 45)), facing.toString());
            assertEquals(plan.elements().size() - 1, GuardVolumes.of(plan).size());
        }
    }

    @Test
    void theMarginReachesSixteenSidewaysAndEightUpAndDownButNoFurther() {
        int out = 64 + GuardVolumes.SHELL_DEEP + GuardVolumes.MARGIN;
        int low = -30 - GuardVolumes.SHELL_DEEP - GuardVolumes.MARGIN_Y;
        int high = -26 + GuardVolumes.SHELL_DEEP + GuardVolumes.MARGIN_Y;
        for (Direction facing : FACINGS) {
            DungeonPlan plan = SamplePlans.plan(facing);
            GuardIndex guard = new GuardIndex(1L,
                    GuardVolumes.grown(GuardVolumes.of(plan), GuardVolumes.MARGIN, GuardVolumes.MARGIN_Y));
            assertTrue(contains(guard, plan.site().world(out, -28, 62)), facing.toString());
            assertFalse(contains(guard, plan.site().world(out + 1, -28, 62)), facing.toString());
            assertTrue(contains(guard, plan.site().world(62, -28, out)), facing.toString());
            assertFalse(contains(guard, plan.site().world(62, -28, out + 1)), facing.toString());
            assertTrue(contains(guard, plan.site().world(62, low, 62)), facing.toString());
            assertFalse(contains(guard, plan.site().world(62, low - 1, 62)), facing.toString());
            assertTrue(contains(guard, plan.site().world(62, high, 62)), facing.toString());
            assertFalse(contains(guard, plan.site().world(62, high + 1, 62)), facing.toString());
        }
    }

    @Test
    void mergingDropsBoxesInsideOthersAndJoinsBoxesThatFillTheirEnclosure() {
        BoundingBox big = new BoundingBox(0, 0, 0, 10, 10, 10);
        BoundingBox inside = new BoundingBox(2, 2, 2, 4, 4, 4);
        BoundingBox beside = new BoundingBox(11, 0, 0, 20, 10, 10);
        BoundingBox apart = new BoundingBox(30, 0, 30, 35, 5, 35);
        BoundingBox corner = new BoundingBox(25, 20, 25, 28, 22, 28);
        List<BoundingBox> merged = GuardVolumes.merged(List.of(big, inside, beside, apart, corner));
        assertEquals(3, merged.size(), merged.toString());
        assertTrue(merged.contains(new BoundingBox(0, 0, 0, 20, 10, 10)));
        assertTrue(merged.contains(apart));
        assertTrue(merged.contains(corner));
        assertEquals(List.of(), GuardVolumes.merged(List.of()));
    }

    private static boolean inAny(List<BoundingBox> boxes, BlockPos pos) {
        return boxes.stream().anyMatch(b -> b.isInside(pos));
    }

    private static boolean contains(GuardIndex guard, BlockPos pos) {
        return guard.contains(pos.getX(), pos.getY(), pos.getZ());
    }
}
