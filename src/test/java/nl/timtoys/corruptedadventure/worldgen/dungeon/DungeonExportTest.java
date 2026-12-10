package nl.timtoys.corruptedadventure.worldgen.dungeon;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.Port;
import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** D3: what the offline scan gets: world shapes, openings with room round them, guard boxes and the chunks to load. */
class DungeonExportTest {
    @Test
    void theExportHoldsEveryElementTheOpeningsAndTheChunksOfTheGuard() {
        DungeonPlan plan = SamplePlans.plan(Direction.EAST);
        Port gate = new Port(new BlockPos(0, 0, 23), Direction.SOUTH, 5, 7);
        JsonObject json = DungeonExport.json(plan, Map.of("entry", gate));
        assertEquals("the_veil_warden", json.get("kind").getAsString());
        assertEquals("east", json.get("facing").getAsString());
        assertEquals(SamplePlans.ELEMENTS.size(), json.getAsJsonArray("elements").size());
        JsonObject hall = json.getAsJsonArray("elements").get(0).getAsJsonObject();
        assertEquals(box(plan.site().world(SamplePlans.HALL.shape().bounds())),
                hall.getAsJsonObject("shape").getAsJsonArray("box"));
        assertTrue(json.getAsJsonArray("elements").get(2).getAsJsonObject().getAsJsonObject("shape").has("prism"));
        assertTrue(json.getAsJsonArray("elements").get(3).getAsJsonObject().getAsJsonObject("shape").has("union"));
        assertEquals(1, json.getAsJsonArray("openings").size());
        assertEquals(SamplePlans.ELEMENTS.size() - 1, json.getAsJsonArray("guard").size());
        JsonArray area = json.getAsJsonArray("area_chunks");
        for (var b : json.getAsJsonArray("guard_margin")) {
            JsonArray box = b.getAsJsonArray();
            assertTrue(box.get(0).getAsInt() >> 4 >= area.get(0).getAsInt() && box.get(3).getAsInt() >> 4 <= area.get(2).getAsInt());
            assertTrue(box.get(2).getAsInt() >> 4 >= area.get(1).getAsInt() && box.get(5).getAsInt() >> 4 <= area.get(3).getAsInt());
        }
    }

    @Test
    void anOpeningReachesBackIntoTheTempleAndOneBlockIntoTheDungeon() {
        int room = DungeonExport.OPENING_ROOM;
        // A gate in a wall facing south (+z): 5 wide (x -2..2), 7 high.
        assertEquals(new BoundingBox(-2 - room, -room, 23 - room - 1, 2 + room, 6 + room, 24),
                DungeonExport.opening(new Port(new BlockPos(0, 0, 23), Direction.SOUTH, 5, 7)));
        // Facing west (-x), 4 wide: the right hand is north (-z), the middle is the block left of the centre line.
        assertEquals(new BoundingBox(-11, 5 - room, -2 - room, -10 + room + 1, 7 + room, 1 + room),
                DungeonExport.opening(new Port(new BlockPos(-10, 5, 0), Direction.WEST, 4, 3)));
        // A hole in a floor: flat, 3 by 3.
        assertEquals(new BoundingBox(-1 - room, -1, 4 - room, 1 + room, room + 1, 6 + room),
                DungeonExport.opening(new Port(new BlockPos(0, 0, 4), Direction.DOWN, 3, 3)));
    }

    private static JsonArray box(BoundingBox b) {
        JsonArray a = new JsonArray();
        a.add(b.minX());
        a.add(b.minY());
        a.add(b.minZ());
        a.add(b.maxX());
        a.add(b.maxY());
        a.add(b.maxZ());
        return a;
    }
}
