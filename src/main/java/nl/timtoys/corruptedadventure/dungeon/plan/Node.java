package nl.timtoys.corruptedadventure.dungeon.plan;

/** A place in a mission graph; {@code floor} 0 is the level of the temple, -1 the first floor below it. */
public record Node(String id, NodeRole role, int floor, SizeHint size) {
}
