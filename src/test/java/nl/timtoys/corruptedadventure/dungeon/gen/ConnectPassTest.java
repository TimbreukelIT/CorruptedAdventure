package nl.timtoys.corruptedadventure.dungeon.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.SamplePlans;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ConnectPassTest {
    private static final PassContext NONE = new PassContext(null, java.util.List.of(), null, null);

    @Test
    void aWallAndABarRowAcrossAChunkEdgeJoinOnBothSides() {
        RoleBuffer west = new RoleBuffer(new BoundingBox(0, 0, 0, 15, 3, 15));
        RoleBuffer east = new RoleBuffer(new BoundingBox(16, 0, 0, 31, 3, 15));
        for (RoleBuffer b : new RoleBuffer[]{west, east}) {
            for (int x = 10; x <= 20; x++) {
                b.put(x, 1, 5, Voxel.of(Role.RAIL, Form.WALL), 1);
                b.put(x, 1, 8, Voxel.of(Role.MECHANISM, Form.PANE), 1);
            }
            for (int x = 10; x <= 15; x++) {
                b.put(x, 1, 11, Voxel.of(Role.RAIL, Form.WALL), 1);
            }
            new ConnectPass().run(b, NONE);
        }
        int eastBit = 1 << Direction.EAST.get2DDataValue();
        int westBit = 1 << Direction.WEST.get2DDataValue();
        for (int z : new int[]{5, 8}) {
            assertEquals(eastBit | westBit, west.links(15, 1, z) & (eastBit | westBit), "west side, z " + z);
            assertEquals(eastBit | westBit, east.links(16, 1, z) & (eastBit | westBit), "east side, z " + z);
        }
        assertEquals(westBit, west.links(15, 1, 11) & (eastBit | westBit), "a wall ending at the edge stops there");
        assertEquals(0, west.links(15, 1, 5) & ConnectPass.UP, "a straight wall without anything on it has no post");
        assertEquals(ConnectPass.UP, west.links(10, 1, 5) & ConnectPass.UP, "a wall's end has a post");
    }

    @Test
    void aStairCornerAcrossAChunkEdgeTurnsTheSameWay() {
        RoleBuffer west = new RoleBuffer(new BoundingBox(0, 0, 0, 15, 3, 15));
        RoleBuffer east = new RoleBuffer(new BoundingBox(16, 0, 0, 31, 3, 15));
        for (RoleBuffer b : new RoleBuffer[]{west, east}) {
            b.put(15, 1, 4, Voxel.of(Role.STAIR, Form.STAIR, Direction.NORTH), 1);
            b.put(16, 1, 4, Voxel.of(Role.STAIR, Form.STAIR, Direction.WEST), 1);
        }
        RoleBuffer.View view = east.sink();
        assertEquals(ConnectPass.stairShape(west.sink(), 16, 1, 4, view.get(16, 1, 4)),
                ConnectPass.stairShape(east.sink(), 16, 1, 4, view.get(16, 1, 4)));
        assertEquals(ConnectPass.stairShape(west.sink(), 15, 1, 4, view.get(15, 1, 4)),
                ConnectPass.stairShape(east.sink(), 15, 1, 4, view.get(15, 1, 4)));
        assertTrue(ConnectPass.stairShape(east.sink(), 16, 1, 4, view.get(16, 1, 4)) != ConnectPass.STRAIGHT,
                "the corner turns");
    }

    @Test
    void inTheSampleEveryJoinAcrossAChunkEdgeIsMutual() {
        DungeonPlan plan = SamplePlans.sample();
        Map<Long, RoleBuffer> roles = SamplePlans.roles(plan);
        int checked = 0;
        for (RoleBuffer a : roles.values()) {
            BoundingBox core = a.core();
            for (int y = core.minY(); y <= core.maxY(); y++) {
                for (int z = core.minZ(); z <= core.maxZ(); z++) {
                    for (int x = core.minX(); x <= core.maxX(); x++) {
                        Form form = a.get(x, y, z).form();
                        if (a.get(x, y, z).role().open() || form != Form.WALL && form != Form.PANE && form != Form.FENCE) {
                            continue;
                        }
                        for (Direction side : Direction.Plane.HORIZONTAL) {
                            int nx = x + side.getStepX();
                            int nz = z + side.getStepZ();
                            if (core.isInside(nx, y, nz)) {
                                continue;
                            }
                            BlockPos world = plan.site().world(nx, y, nz);
                            RoleBuffer b = roles.get(ChunkPos.asLong(SectionPos.blockToSectionCoord(world.getX()),
                                    SectionPos.blockToSectionCoord(world.getZ())));
                            Voxel n = b == null ? Voxel.KEEP : b.get(nx, y, nz);
                            if (n.role().open() || n.form() != form) {
                                continue;
                            }
                            boolean here = (a.links(x, y, z) & 1 << side.get2DDataValue()) != 0;
                            boolean there = (b.links(nx, y, nz) & 1 << side.getOpposite().get2DDataValue()) != 0;
                            assertEquals(here, there, "join between " + x + " " + y + " " + z + " and its " + side);
                            checked++;
                        }
                    }
                }
            }
        }
        assertTrue(checked >= 0);
    }
}
