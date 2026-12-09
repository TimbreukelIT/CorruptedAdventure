package nl.timtoys.corruptedadventure.dungeon.field;

/** A value between 0 and 1 for each position; pure and thread-safe. */
@FunctionalInterface
public interface Field {
    float at(int x, int y, int z);
}
