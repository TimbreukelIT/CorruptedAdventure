package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import org.junit.jupiter.api.Test;

import static nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonLayout.FONT_FLOOR;
import static nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonLayout.FONT_PLATFORMS;
import static nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonLayout.FONT_X;
import static nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonLayout.FONT_Z;
import static nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonLayout.PLATFORM_HEIGHT;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class VeilDungeonSystemTest {
    private static final DungeonPlan PLAN = VeilPlans.plan();

    /** Feet on a block's middle in plan coordinates, as a world position. */
    private static Vec3 feet(int x, double y, int z) {
        return PLAN.site().world(new Vec3(x, y, z));
    }

    @Test
    void theBreathRollsOverTheFloorTwoHigh() {
        int floor = FONT_FLOOR + 1;
        assertTrue(VeilDungeonSystem.caught(PLAN, feet(FONT_X + 6, floor, FONT_Z), 2), "on the floor");
        assertTrue(VeilDungeonSystem.caught(PLAN, feet(FONT_X - 7, floor, FONT_Z + 2), 2), "by the wall");
        assertTrue(VeilDungeonSystem.caught(PLAN, feet(FONT_X + 5, floor + 0.4, FONT_Z), 2), "jumping beside the stair");
        assertFalse(VeilDungeonSystem.caught(PLAN, feet(FONT_X, floor + 1, FONT_Z + 3), 2), "on the stair's lowest step");
        assertFalse(VeilDungeonSystem.caught(PLAN, feet(FONT_X + 4, floor + 1, FONT_Z + 2), 2), "on a step's outer edge");
        assertFalse(VeilDungeonSystem.caught(PLAN, feet(FONT_X, floor + 2, FONT_Z + 3), 2), "two steps up");
        assertTrue(VeilDungeonSystem.caught(PLAN, feet(FONT_X + 7, floor + 1, FONT_Z), 2), "on something low outside the stair");
        assertFalse(VeilDungeonSystem.caught(PLAN, feet(FONT_X + 12, floor, FONT_Z), 2), "outside the font");
        assertFalse(VeilDungeonSystem.caught(PLAN, feet(FONT_X + 3, floor - 3, FONT_Z), 2), "under it");
    }

    @Test
    void thePlatformsStandAboveIt() {
        for (BlockPos platform : FONT_PLATFORMS) {
            Vec3 top = feet(platform.getX(), FONT_FLOOR + PLATFORM_HEIGHT + 1, platform.getZ());
            assertFalse(VeilDungeonSystem.caught(PLAN, top, 2), "on the platform at " + platform);
            assertTrue(VeilDungeonSystem.caught(PLAN, top, 3), "a higher breath reaches it");
        }
    }

    @Test
    void theLanternbearersLightGoesFromTheChapterHouseToTheMiddlePillar() {
        BlockPos start = PLAN.marks().get("node.kapittel");
        BlockPos home = PLAN.marks().get("lamp.middle");
        assertEquals(new Vec3(start.getX(), start.getY() + 1.5, start.getZ()), VeilDungeonSystem.along(PLAN, 0.0));
        assertEquals(new Vec3(home.getX(), home.getY() + 0.5, home.getZ()), VeilDungeonSystem.along(PLAN, 1.0));
        Vec3 door = VeilDungeonSystem.along(PLAN, 0.25);
        assertTrue(door.x < start.getX() && door.x > home.getX(), "on its way west: " + door);
    }
}
