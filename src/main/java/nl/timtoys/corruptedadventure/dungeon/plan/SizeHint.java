package nl.timtoys.corruptedadventure.dungeon.plan;

/** About how big a node's room is meant to be, in blocks; the embedding has the last word. */
public record SizeHint(int width, int length, int height) {
}
