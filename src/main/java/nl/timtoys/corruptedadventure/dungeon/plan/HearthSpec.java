package nl.timtoys.corruptedadventure.dungeon.plan;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/**
 * A seal hearth: the checkpoint of the dungeon.
 *
 * @param block    where the hearth block stands
 * @param respawn  where a player who died stands up again (feet)
 * @param yaw      the way that player looks, in the plan's frame (0 looks along local +Z)
 * @param activate entering this box makes it the player's checkpoint
 */
public record HearthSpec(String id, BlockPos block, BlockPos respawn, float yaw, BoundingBox activate) {
}
