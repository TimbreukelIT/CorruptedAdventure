package nl.timtoys.corruptedadventure.dungeon.plan;

import java.util.List;
import java.util.NoSuchElementException;

/** The hand made order of a dungeon: its places and the ways between them. */
public record MissionGraph(List<Node> nodes, List<Edge> edges) {
    public MissionGraph {
        nodes = List.copyOf(nodes);
        edges = List.copyOf(edges);
    }

    public Node node(String id) {
        for (Node node : nodes) {
            if (node.id().equals(id)) {
                return node;
            }
        }
        throw new NoSuchElementException("No node " + id);
    }
}
