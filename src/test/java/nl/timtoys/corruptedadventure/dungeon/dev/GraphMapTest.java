package nl.timtoys.corruptedadventure.dungeon.dev;

import net.minecraft.core.BlockPos;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.Edge;
import nl.timtoys.corruptedadventure.dungeon.plan.EdgeKind;
import nl.timtoys.corruptedadventure.dungeon.plan.MissionGraph;
import nl.timtoys.corruptedadventure.dungeon.plan.Node;
import org.junit.jupiter.api.Test;

import java.awt.Point;
import java.awt.image.BufferedImage;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class GraphMapTest {
    private static final int SCALE = PlanMap.EXPORT_SCALE;
    private final DungeonPlan plan = DevPlans.sample(20260930L);
    private final MissionGraph graph = DevPlans.sampleBlueprint().graph();

    @Test
    void everyNodeIsDrawnInTheColourOfItsFloor() {
        assertEveryNodeDrawn(plan);
    }

    @Test
    void aNodeWithoutAMarkGoesInTheRowBelow() {
        Map<String, BlockPos> marks = new HashMap<>(plan.marks());
        marks.remove("node.hall");
        DungeonPlan unmarked = new DungeonPlan(plan.version(), plan.kind(), plan.site(), plan.bounds(), plan.elements(),
                plan.sections(), plan.mechanisms(), plan.encounters(), plan.regions(), plan.hearths(), plan.protect(),
                plan.catchVolumes(), marks);
        Point hall = GraphMap.layout(graph, unmarked, SCALE).get("hall");
        assertTrue(hall.y > GraphMap.MARGIN + plan.bounds().getZSpan() * SCALE, "below the footprint: " + hall);
        assertEveryNodeDrawn(unmarked);
    }

    @Test
    void twinEdgesBendApart() {
        MissionGraph twins = new MissionGraph(graph.nodes(), List.of(
                new Edge("hall", "spiral", EdgeKind.CORRIDOR, null, false),
                new Edge("spiral", "hall", EdgeKind.CORRIDOR, null, false),
                new Edge("hall", "spiral", EdgeKind.DOOR, null, false),
                new Edge("entry", "corridor", EdgeKind.STAIR, null, false)));
        int[] bends = GraphMap.bends(twins);
        assertEquals(0, bends[0], "the first of a pair runs straight");
        // The second goes the other way: its sign flips with the direction, so it lies on the canonical + side.
        assertEquals(-GraphMap.BEND, bends[1]);
        assertEquals(-GraphMap.BEND, bends[2], "the third, forward, lies on the - side");
        assertEquals(0, bends[3], "another pair starts straight again");
    }

    private void assertEveryNodeDrawn(DungeonPlan drawn) {
        BufferedImage image = GraphMap.render(graph, drawn, SCALE);
        Map<String, Point> layout = GraphMap.layout(graph, drawn, SCALE);
        assertEquals(graph.nodes().size(), layout.size());
        for (Node node : graph.nodes()) {
            Point at = layout.get(node.id());
            assertNotNull(at, node.id());
            assertEquals(GraphMap.floorColour(node.floor()), image.getRGB(at.x, at.y) & 0xFFFFFF, node.id() + " at " + at);
        }
    }
}
