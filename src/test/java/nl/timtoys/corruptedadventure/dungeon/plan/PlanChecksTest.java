package nl.timtoys.corruptedadventure.dungeon.plan;

import nl.timtoys.corruptedadventure.dungeon.SamplePlans;
import nl.timtoys.corruptedadventure.dungeon.sample.SampleBlueprint;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlanChecksTest {
    private static final SizeHint ROOM = new SizeHint(9, 9, 6);

    @Test
    void theSampleBreaksNoRule() {
        assertEquals(List.of(), PlanChecks.problems(SampleBlueprint.INSTANCE.graph()));
        DungeonPlan plan = SamplePlans.sample();
        assertEquals(List.of(), PlanChecks.problems(SampleBlueprint.INSTANCE.graph(), plan));
    }

    @Test
    void aGraphNeedsOneEntryAndAGoal() {
        assertHas(PlanChecks.problems(graph(List.of(node("a", NodeRole.HALL), node("b", NodeRole.EXIT)),
                List.of(edge("a", "b")))), "entry");
        assertHas(PlanChecks.problems(graph(List.of(node("a", NodeRole.ENTRY), node("b", NodeRole.ENTRY),
                node("c", NodeRole.EXIT)), List.of(edge("a", "c"), edge("b", "c")))), "entry");
        assertHas(PlanChecks.problems(graph(List.of(node("a", NodeRole.ENTRY), node("b", NodeRole.HALL)),
                List.of(edge("a", "b")))), "arena or exit");
    }

    @Test
    void everyNodeCanBeReachedAndNoneLocksThePlayerIn() {
        assertHas(PlanChecks.problems(graph(List.of(node("a", NodeRole.ENTRY), node("b", NodeRole.EXIT),
                node("c", NodeRole.HALL)), List.of(edge("a", "b")))), "cannot be reached");
        assertHas(PlanChecks.problems(graph(List.of(node("a", NodeRole.ENTRY), node("b", NodeRole.HALL),
                node("c", NodeRole.EXIT)), List.of(edge("a", "c"), new Edge("a", "b", EdgeKind.DROP, null, true)))),
                "soft-lock");
        assertHas(PlanChecks.problems(graph(List.of(node("a", NodeRole.ENTRY), node("x", NodeRole.EXIT)),
                List.of(edge("a", "nowhere")))), "unknown node");
    }

    @Test
    void aLoopBackNeedsAOneWayOrALock() {
        List<Node> nodes = List.of(node("a", NodeRole.ENTRY), node("b", NodeRole.HALL), node("c", NodeRole.HALL),
                node("d", NodeRole.EXIT));
        assertHas(PlanChecks.problems(graph(nodes, List.of(edge("a", "b"), edge("b", "c"), edge("c", "a"),
                edge("c", "d")))), "neither one way nor locked");
        assertEquals(List.of(), PlanChecks.problems(graph(nodes, List.of(edge("a", "b"), edge("b", "c"),
                new Edge("c", "a", EdgeKind.DOOR, null, true), edge("c", "d")))));
    }

    @Test
    void aLockNeedsSomethingInThePlanThatSetsItsFlag() {
        DungeonPlan plan = SamplePlans.sample();
        MissionGraph locked = new MissionGraph(SampleBlueprint.INSTANCE.graph().nodes(), List.of(
                edge("entry", "corridor"), edge("corridor", "hall"), edge("hall", "spiral"),
                new Edge("spiral", "gate", EdgeKind.DOOR, "lever.nowhere", false)));
        assertHas(PlanChecks.problems(locked, plan), "lever.nowhere");
        DungeonPlan unset = new DungeonPlan(plan.version(), plan.kind(), plan.site(), plan.bounds(), plan.elements(),
                plan.sections(), plan.mechanisms().stream().filter(m -> !m.type().equals("lever")).toList(),
                plan.encounters(), plan.regions(), plan.hearths(), plan.protect(), plan.catchVolumes(), plan.marks());
        assertHas(PlanChecks.problems(unset), "lever.shortcut");
    }

    @Test
    void aPlanStaysNearItsTempleAndAboveTheDeep() {
        DungeonPlan plan = SamplePlans.sample();
        DungeonPlan far = new DungeonPlan(plan.version(), plan.kind(), plan.site(), plan.bounds().inflatedBy(200),
                plan.elements(), plan.sections(), plan.mechanisms(), plan.encounters(), plan.regions(), plan.hearths(),
                plan.protect(), plan.catchVolumes(), Map.of());
        assertHas(PlanChecks.problems(far), "reach more than");
    }

    private static void assertHas(List<String> problems, String part) {
        assertTrue(problems.stream().anyMatch(p -> p.contains(part)), "expected '" + part + "' in " + problems);
    }

    private static MissionGraph graph(List<Node> nodes, List<Edge> edges) {
        return new MissionGraph(nodes, edges);
    }

    private static Node node(String id, NodeRole role) {
        return new Node(id, role, 0, ROOM);
    }

    private static Edge edge(String from, String to) {
        return new Edge(from, to, EdgeKind.CORRIDOR, null, false);
    }
}
