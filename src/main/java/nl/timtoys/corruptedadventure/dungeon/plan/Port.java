package nl.timtoys.corruptedadventure.dungeon.plan;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * An opening in a temple's wall or floor where a dungeon joins it, in the temple's local coordinates.
 *
 * @param local  the bottom middle block of the opening
 * @param facing the way out of the temple, into the dungeon
 */
public record Port(BlockPos local, Direction facing, int width, int height) {
}
