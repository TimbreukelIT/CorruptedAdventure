package nl.timtoys.corruptedadventure.dungeon.plan;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.temple.TempleLayout;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The rules a dungeon must keep, as readable problems (empty = fine). The graph: one entry, every node reachable, no
 * place from which the goal (arena or exit) can no longer be reached, every shortcut one way or locked. The plan:
 * within reach of its structure start and above the lava of the deep, every box in the bounds, every flag a gate waits
 * for made somewhere. Both: every lock's key can be had before the lock is needed.
 */
public final class PlanChecks {
    /** No dungeon goes deeper: carver lava starts at -56. */
    public static final int LOWEST_WORLD_Y = -50;
    private static final String ARENA_FLAGS = "arena.";

    private PlanChecks() {
    }

    public static List<String> problems(MissionGraph g) {
        List<String> problems = new ArrayList<>();
        Map<String, Node> nodes = new HashMap<>();
        for (Node node : g.nodes()) {
            if (nodes.put(node.id(), node) != null) {
                problems.add("node " + node.id() + " twice");
            }
        }
        for (Edge edge : g.edges()) {
            if (!nodes.containsKey(edge.from()) || !nodes.containsKey(edge.to())) {
                problems.add("edge " + edge.from() + " -> " + edge.to() + " names an unknown node");
            } else if (edge.from().equals(edge.to())) {
                problems.add("edge " + edge.from() + " -> itself");
            }
        }
        List<Node> entries = g.nodes().stream().filter(n -> n.role() == NodeRole.ENTRY).toList();
        if (entries.size() != 1) {
            problems.add(entries.size() + " entry nodes instead of 1");
        }
        List<String> goals = g.nodes().stream().filter(n -> n.role() == NodeRole.ARENA || n.role() == NodeRole.EXIT)
                .map(Node::id).toList();
        if (goals.isEmpty()) {
            problems.add("no arena or exit node");
        }
        if (!problems.isEmpty()) {
            return problems;
        }
        String entry = entries.get(0).id();
        Set<String> reached = reach(g, Set.of(entry), null, false);
        for (Node node : g.nodes()) {
            if (!reached.contains(node.id())) {
                problems.add("node " + node.id() + " cannot be reached from the entry");
            }
        }
        Set<String> leadToGoal = reach(g, new HashSet<>(goals), null, true);
        for (String id : reached) {
            if (!leadToGoal.contains(id)) {
                problems.add("soft-lock: from " + id + " the arena or exit can no longer be reached");
            }
        }
        for (Edge edge : g.edges()) {
            if (!edge.oneWay() && edge.lock() == null && reach(g, Set.of(entry), edge, false).size() == reached.size()) {
                problems.add("shortcut " + edge.from() + " -> " + edge.to() + " is neither one way nor locked");
            }
        }
        return problems;
    }

    public static List<String> problems(DungeonPlan p) {
        List<String> problems = new ArrayList<>();
        BoundingBox bounds = p.bounds();
        int reach = TempleLayout.MAX_REACH;
        if (bounds.minX() < -reach || bounds.maxX() > reach || bounds.minZ() < -reach || bounds.maxZ() > reach) {
            problems.add("bounds " + bounds + " reach more than " + reach + " from the temple's middle");
        }
        Set<String> ids = new HashSet<>();
        for (Element element : p.elements()) {
            if (!ids.add(element.id())) {
                problems.add("element " + element.id() + " twice");
            }
            inside(problems, bounds, element.extent(), "element " + element.id());
            int lowest = p.site().world(element.extent()).minY();
            if (lowest < LOWEST_WORLD_Y) {
                problems.add("element " + element.id() + " reaches down to y " + lowest);
            }
        }
        Set<String> sections = new HashSet<>();
        p.sections().forEach(section -> sections.add(section.id()));
        for (MechanismSpec mechanism : p.mechanisms()) {
            inside(problems, bounds, mechanism.box(), "mechanism " + mechanism.id());
            if (!sections.contains(mechanism.section())) {
                problems.add("mechanism " + mechanism.id() + " in unknown section " + mechanism.section());
            }
        }
        for (EncounterSpec encounter : p.encounters()) {
            inside(problems, bounds, encounter.trigger(), "encounter " + encounter.id());
            if (!sections.contains(encounter.section())) {
                problems.add("encounter " + encounter.id() + " in unknown section " + encounter.section());
            }
        }
        p.regions().forEach(region -> inside(problems, bounds, region.box(), "region " + region.id()));
        p.hearths().forEach(hearth -> inside(problems, bounds, hearth.activate(), "hearth " + hearth.id()));
        p.marks().forEach((name, pos) -> {
            if (!bounds.isInside(pos)) {
                problems.add("mark " + name + " outside the bounds");
            }
        });
        Map<String, BlockPos> producers = producers(p);
        for (MechanismSpec mechanism : p.mechanisms()) {
            for (String flag : mechanism.opensWhen()) {
                if (!flag.startsWith(ARENA_FLAGS) && !producers.containsKey(flag)) {
                    problems.add("mechanism " + mechanism.id() + " waits for " + flag + ", which nothing sets");
                }
            }
        }
        return problems;
    }

    /** Both, and the keys: walking from the entry, every lock opens with flags set on the way. */
    public static List<String> problems(MissionGraph g, DungeonPlan p) {
        List<String> problems = new ArrayList<>(problems(g));
        problems.addAll(problems(p));
        if (!problems.isEmpty()) {
            return problems;
        }
        Map<String, BlockPos> producers = producers(p);
        Map<String, String> flagNode = new HashMap<>();
        producers.forEach((flag, pos) -> {
            String node = nodeAt(p, pos);
            if (node == null) {
                problems.add("flag " + flag + " is set outside every element");
            } else {
                flagNode.put(flag, node);
            }
        });
        String entry = g.nodes().stream().filter(n -> n.role() == NodeRole.ENTRY).findFirst().orElseThrow().id();
        Set<String> reached = new HashSet<>(Set.of(entry));
        Set<String> flags = new HashSet<>();
        boolean changed = true;
        while (changed) {
            changed = false;
            for (Map.Entry<String, String> made : flagNode.entrySet()) {
                if (reached.contains(made.getValue())) {
                    changed |= flags.add(made.getKey());
                }
            }
            for (Edge edge : g.edges()) {
                boolean open = edge.lock() == null || edge.lock().startsWith(ARENA_FLAGS) || flags.contains(edge.lock());
                if (open && reached.contains(edge.from())) {
                    changed |= reached.add(edge.to());
                }
                if (open && !edge.oneWay() && reached.contains(edge.to())) {
                    changed |= reached.add(edge.from());
                }
            }
        }
        for (Edge edge : g.edges()) {
            if (edge.lock() != null && !edge.lock().startsWith(ARENA_FLAGS) && !flags.contains(edge.lock())) {
                problems.add("lock " + edge.lock() + " on " + edge.from() + " -> " + edge.to()
                        + " has no key before it");
            }
        }
        for (Node node : g.nodes()) {
            if (!reached.contains(node.id())) {
                problems.add("node " + node.id() + " stays locked away");
            }
        }
        return problems;
    }

    /** Every flag the plan sets, with where: levers, zones, encounters, and mechanisms naming one in {@code args.sets}. */
    static Map<String, BlockPos> producers(DungeonPlan p) {
        Map<String, BlockPos> producers = new HashMap<>();
        for (MechanismSpec mechanism : p.mechanisms()) {
            if (mechanism.type().equals("lever") || mechanism.type().equals("zone")) {
                producers.put(mechanism.type() + "." + mechanism.id(), mechanism.box().getCenter());
            }
            // A mechanism whose own system sets a flag names it (D5: lamps that open a door).
            String sets = mechanism.args().get("sets");
            if (sets != null) {
                producers.put(sets, mechanism.box().getCenter());
            }
        }
        for (EncounterSpec encounter : p.encounters()) {
            producers.put("encounter." + encounter.id() + ".cleared", encounter.trigger().getCenter());
            if (encounter.setsFlag() != null) {
                producers.put(encounter.setsFlag(), encounter.trigger().getCenter());
            }
        }
        return producers;
    }

    /** The node of the first element whose shape holds the position, or null. */
    static String nodeAt(DungeonPlan p, BlockPos pos) {
        for (Element element : p.elements()) {
            if (element.shape().contains(pos.getX(), pos.getY(), pos.getZ())) {
                return element.node();
            }
        }
        return null;
    }

    private static void inside(List<String> problems, BoundingBox bounds, BoundingBox box, String what) {
        if (box.minX() < bounds.minX() || box.minY() < bounds.minY() || box.minZ() < bounds.minZ()
                || box.maxX() > bounds.maxX() || box.maxY() > bounds.maxY() || box.maxZ() > bounds.maxZ()) {
            problems.add(what + " lies outside the bounds");
        }
    }

    /**
     * The nodes reached from {@code start} over the edges (one-way ones only forward), leaving out {@code without};
     * {@code backwards} walks every edge against its direction (who can reach {@code start}).
     */
    private static Set<String> reach(MissionGraph g, Set<String> start, Edge without, boolean backwards) {
        Set<String> seen = new HashSet<>(start);
        Deque<String> todo = new ArrayDeque<>(start);
        while (!todo.isEmpty()) {
            String at = todo.poll();
            for (Edge edge : g.edges()) {
                if (edge == without) {
                    continue;
                }
                String forwardFrom = backwards ? edge.to() : edge.from();
                String forwardTo = backwards ? edge.from() : edge.to();
                if (forwardFrom.equals(at) && seen.add(forwardTo)) {
                    todo.add(forwardTo);
                }
                if (!edge.oneWay() && forwardTo.equals(at) && seen.add(forwardFrom)) {
                    todo.add(forwardFrom);
                }
            }
        }
        return seen;
    }
}
