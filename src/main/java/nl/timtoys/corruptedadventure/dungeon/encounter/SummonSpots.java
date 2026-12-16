package nl.timtoys.corruptedadventure.dungeon.encounter;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.dungeon.runtime.LoadedChunks;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Where a summoned mob can stand round its summoner: free, dry, on a floor, in the dungeon, in sight of it. */
final class SummonSpots {
    /** Two steps away first (beside, then diagonal), then three, then close by. */
    private static final int[][] RING = {
            {2, 0}, {-2, 0}, {0, 2}, {0, -2}, {2, 2}, {-2, -2}, {2, -2}, {-2, 2},
            {3, 0}, {-3, 0}, {0, 3}, {0, -3}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}};
    private static final int[] HEIGHTS = {0, 1, -1};

    private SummonSpots() {
    }

    /**
     * Where {@code mob} can stand near {@code summoner} (its feet, on the floor's collision top: a slab or a carpet
     * counts), not in one of the {@code taken} blocks; null when there is none.
     */
    @Nullable
    static Vec3 find(ServerLevel level, Mob mob, Mob summoner, BoundingBox bounds, List<BlockPos> taken) {
        BlockPos around = summoner.blockPosition();
        Vec3 from = summoner.getEyePosition();
        for (int[] offset : RING) {
            for (int dy : HEIGHTS) {
                Vec3 feet = feet(level, mob, around.offset(offset[0], dy, offset[1]), bounds, taken);
                if (feet != null && seen(level, mob, from, feet)) {
                    return feet;
                }
            }
        }
        return null;
    }

    @Nullable
    private static Vec3 feet(ServerLevel level, Mob mob, BlockPos spot, BoundingBox bounds, List<BlockPos> taken) {
        if (!bounds.isInside(spot) || taken.contains(spot) || !LoadedChunks.has(level, spot)) {
            return null;
        }
        // The top of what is in this block, or of a full block under it; nothing to stand on, or a block too tall
        // to stand in, is another height's spot.
        double floor = level.getBlockFloorHeight(spot);
        if (floor < 0.0 || floor >= 1.0) {
            return null;
        }
        Vec3 feet = new Vec3(spot.getX() + 0.5, spot.getY() + floor, spot.getZ() + 0.5);
        AABB body = mob.getDimensions(mob.getPose()).makeBoundingBox(feet);
        return level.noCollision(mob, body) && !level.containsAnyLiquid(body) ? feet : null;
    }

    /** Never through a wall: the summoner sees the spot. */
    private static boolean seen(ServerLevel level, Mob mob, Vec3 from, Vec3 feet) {
        Vec3 to = feet.add(0.0, 1.0, 0.0);
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob)).getType()
                == HitResult.Type.MISS;
    }
}
