package nl.timtoys.corruptedadventure.dungeon.gen;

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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RoleBufferTest {
    private static final Voxel WALL = Voxel.of(Role.WALL);
    private static final Voxel AIR = Voxel.of(Role.AIR);

    @Test
    void theHigherPriorityWinsAndAnEqualOneReplaces() {
        RoleBuffer b = new RoleBuffer(new BoundingBox(0, 0, 0, 15, 15, 15));
        b.put(1, 1, 1, WALL, 5);
        b.put(1, 1, 1, AIR, 4);
        assertEquals(WALL, b.get(1, 1, 1));
        b.put(1, 1, 1, AIR, 5);
        assertEquals(AIR, b.get(1, 1, 1));
        b.put(1, 1, 1, WALL, 500);
        b.put(1, 1, 1, AIR, RoleBuffer.MAX_PRIORITY);
        assertEquals(AIR, b.get(1, 1, 1), "priorities above the maximum count as the maximum");
        assertEquals(RoleBuffer.MAX_PRIORITY, b.priority(1, 1, 1));
        assertEquals(-1, b.priority(2, 2, 2));
    }

    @Test
    void aStepOutlastsAirAndAPlainFloorWhateverTheirPriorityButNotAWall() {
        RoleBuffer b = new RoleBuffer(new BoundingBox(0, 0, 0, 15, 15, 15));
        Voxel step = Voxel.of(Role.STAIR, Form.STAIR, net.minecraft.core.Direction.EAST);
        b.put(1, 1, 1, step, 3);
        b.put(1, 1, 1, AIR, 30);
        b.put(1, 1, 1, Voxel.of(Role.FLOOR_ACCENT), 30);
        assertEquals(step, b.get(1, 1, 1), "a doorway's threshold or a room's rock reaching over a flight");
        b.put(2, 1, 1, Voxel.of(Role.FLOOR), 30);
        b.put(2, 1, 1, step, 3);
        assertEquals(step, b.get(2, 1, 1), "a landing laid first");
        Voxel slab = Voxel.of(Role.STAIR, Form.SLAB, net.minecraft.core.Direction.UP);
        b.put(3, 1, 1, slab, 3);
        b.put(3, 1, 1, AIR, 30);
        assertEquals(slab, b.get(3, 1, 1));
        b.put(1, 1, 1, WALL, 30);
        assertEquals(WALL, b.get(1, 1, 1), "a wall still wins by priority");
        b.put(4, 1, 1, Voxel.of(Role.STAIR), 3);
        b.put(4, 1, 1, AIR, 30);
        assertEquals(AIR, b.get(4, 1, 1), "the masonry under a flight is no step");
    }

    @Test
    void theMarginIsKeptAndNothingBeyondIt() {
        RoleBuffer b = new RoleBuffer(new BoundingBox(0, 0, 0, 15, 15, 15));
        assertEquals(new BoundingBox(-4, 0, -4, 19, 15, 19), b.area());
        b.put(-4, 3, 19, WALL, 0);
        assertEquals(WALL, b.get(-4, 3, 19));
        b.put(-5, 3, 3, WALL, 0);
        b.put(3, 16, 3, WALL, 0);
        assertEquals(Voxel.KEEP, b.get(-5, 3, 3));
        assertEquals(Voxel.KEEP, b.get(3, 16, 3));
        assertFalse(b.isSet(-5, 3, 3));
        b.put(2, 2, 2, Voxel.KEEP, 0);
        assertTrue(b.isSet(2, 2, 2), "an explicit keep counts as set");
    }

    @Test
    void voxelsPackBothWays() {
        for (Role role : Role.values()) {
            for (Form form : Form.values()) {
                Voxel v = Voxel.of(role, form, net.minecraft.core.Direction.WEST);
                assertEquals(v, Voxel.unpack(v.pack()));
            }
        }
        assertEquals(Voxel.KEEP, Voxel.unpack(0));
    }

    @Test
    void neighbouringChunksSeeTheSameRolesAlongTheirEdge() {
        DungeonPlan plan = SamplePlans.sample();
        Map<Long, RoleBuffer> roles = SamplePlans.roles(plan);
        int compared = 0;
        for (RoleBuffer a : roles.values()) {
            BoundingBox core = a.core();
            for (int y = core.minY(); y <= core.maxY(); y++) {
                for (int z = core.minZ() - 1; z <= core.maxZ() + 1; z++) {
                    for (int x = core.minX() - 1; x <= core.maxX() + 1; x++) {
                        if (core.isInside(x, y, z)) {
                            continue;
                        }
                        net.minecraft.core.BlockPos world = plan.site().world(x, y, z);
                        RoleBuffer owner = roles.get(ChunkPos.asLong(SectionPos.blockToSectionCoord(world.getX()),
                                SectionPos.blockToSectionCoord(world.getZ())));
                        if (owner == null || !owner.core().isInside(x, y, z)) {
                            continue;
                        }
                        assertEquals(owner.get(x, y, z), a.get(x, y, z), "role at " + x + " " + y + " " + z);
                        compared++;
                    }
                }
            }
        }
        assertTrue(compared > 1000, "compared " + compared);
    }
}
