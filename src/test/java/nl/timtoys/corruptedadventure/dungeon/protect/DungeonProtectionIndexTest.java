package nl.timtoys.corruptedadventure.dungeon.protect;

import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

class DungeonProtectionIndexTest {
    @Test
    void theIndexAnswersLikeABruteForceSearch() {
        Random random = new Random(20261209L);
        Map<String, List<BoundingBox>> boxes = new LinkedHashMap<>();
        for (int owner = 0; owner < 3; owner++) {
            List<BoundingBox> list = new ArrayList<>();
            for (int i = 0; i < 12; i++) {
                // Round negative coordinates and chunk borders too.
                int x = random.nextInt(160) - 80;
                int y = random.nextInt(80) - 60;
                int z = random.nextInt(160) - 80;
                list.add(new BoundingBox(x, y, z, x + random.nextInt(40), y + random.nextInt(20), z + random.nextInt(40)));
            }
            boxes.put("dungeon" + owner, list);
        }
        ProtectionIndex index = new ProtectionIndex(boxes);
        for (int i = 0; i < 200_000; i++) {
            int x = random.nextInt(260) - 130;
            int y = random.nextInt(120) - 80;
            int z = random.nextInt(260) - 130;
            assertEquals(bruteForce(boxes, x, y, z), index.owner(x, y, z), "at " + x + " " + y + " " + z);
        }
    }

    @Test
    void anEmptyIndexProtectsNothing() {
        assertFalse(ProtectionIndex.EMPTY.contains(0, 0, 0));
        assertNull(new ProtectionIndex(Map.of("none", List.of())).owner(0, 0, 0));
    }

    private static String bruteForce(Map<String, List<BoundingBox>> boxes, int x, int y, int z) {
        for (Map.Entry<String, List<BoundingBox>> owner : boxes.entrySet()) {
            for (BoundingBox box : owner.getValue()) {
                if (box.isInside(x, y, z)) {
                    return owner.getKey();
                }
            }
        }
        return null;
    }
}
