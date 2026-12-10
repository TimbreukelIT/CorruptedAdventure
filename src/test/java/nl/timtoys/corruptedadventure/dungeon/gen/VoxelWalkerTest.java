package nl.timtoys.corruptedadventure.dungeon.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import nl.timtoys.corruptedadventure.dungeon.SamplePlans;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;
import org.junit.jupiter.api.Test;

import java.util.ArrayDeque;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A walker on the sample's roles: it steps at most one block up or down, needs two blocks free to stand and a third
 * to step up, and stands on anything solid (or untouched ground, at the mouth).
 */
class VoxelWalkerTest {
    @Test
    void fromTheEntryEveryRoomCanBeWalkedOnceTheGatesOpen() {
        DungeonPlan plan = SamplePlans.sample();
        Set<BlockPos> reached = walk(plan, SamplePlans.roles(plan), true);
        for (String node : new String[]{"node.corridor", "node.hall", "node.spiral", "node.gate"}) {
            assertTrue(reached.contains(plan.marks().get(node)), node + " at " + plan.marks().get(node));
        }
    }

    @Test
    void theClosedGateKeepsTheLastRoomButNotTheHall() {
        DungeonPlan plan = SamplePlans.sample();
        Set<BlockPos> reached = walk(plan, SamplePlans.roles(plan), false);
        assertTrue(reached.contains(plan.marks().get("node.hall")), "the hall without the shortcut");
        assertTrue(reached.contains(plan.marks().get("node.spiral")), "the winding stair");
        assertFalse(reached.contains(plan.marks().get("node.gate")), "the gate room behind its grille");
    }

    private static Set<BlockPos> walk(DungeonPlan plan, Map<Long, RoleBuffer> roles, boolean gatesOpen) {
        BlockPos start = plan.marks().get("node.entry");
        Set<BlockPos> reached = new HashSet<>();
        ArrayDeque<BlockPos> queue = new ArrayDeque<>();
        assertTrue(stands(plan, roles, start, gatesOpen), "the walker stands at the entry");
        reached.add(start);
        queue.add(start);
        while (!queue.isEmpty()) {
            BlockPos at = queue.poll();
            for (Direction side : Direction.Plane.HORIZONTAL) {
                for (int dy = -1; dy <= 1; dy++) {
                    BlockPos to = at.relative(side).above(dy);
                    if (reached.contains(to) || !plan.bounds().isInside(to) || !stands(plan, roles, to, gatesOpen)) {
                        continue;
                    }
                    if (dy > 0 && !free(voxel(plan, roles, at.above(2)), gatesOpen, true)) {
                        continue;
                    }
                    if (dy < 0 && !free(voxel(plan, roles, to.above(2)), gatesOpen, true)) {
                        continue;
                    }
                    reached.add(to);
                    queue.add(to);
                }
            }
        }
        return reached;
    }

    private static boolean stands(DungeonPlan plan, Map<Long, RoleBuffer> roles, BlockPos feet, boolean gatesOpen) {
        Voxel below = voxel(plan, roles, feet.below());
        boolean floor = below == Voxel.KEEP || !below.role().open() && below.role() != Role.MECHANISM
                && below.form() != Form.WALL && below.form() != Form.PANE && below.form() != Form.FENCE;
        return floor && free(voxel(plan, roles, feet), gatesOpen, false)
                && free(voxel(plan, roles, feet.above()), gatesOpen, false);
    }

    private static boolean free(Voxel v, boolean gatesOpen, boolean headroom) {
        if (v.role() == Role.MECHANISM) {
            return gatesOpen;
        }
        if (v.role() == Role.LIGHT || v.role() == Role.LIGHT_HIDDEN) {
            return headroom;
        }
        return v.role().open() && v != Voxel.KEEP || v.form() == Form.CARPET;
    }

    private static Voxel voxel(DungeonPlan plan, Map<Long, RoleBuffer> roles, BlockPos at) {
        return SamplePlans.at(plan, roles, at.getX(), at.getY(), at.getZ());
    }
}
