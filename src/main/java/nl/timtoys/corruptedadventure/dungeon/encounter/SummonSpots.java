package nl.timtoys.corruptedadventure.dungeon.encounter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/** Where a summoned mob can stand round its summoner: free, dry, on firm ground, in the dungeon, in sight of it. */
final class SummonSpots {
    /** Two steps away first (beside, then diagonal), then three, then close by. */
    private static final int[][] RING = {
            {2, 0}, {-2, 0}, {0, 2}, {0, -2}, {2, 2}, {-2, -2}, {2, -2}, {-2, 2},
            {3, 0}, {-3, 0}, {0, 3}, {0, -3}, {1, 1}, {-1, -1}, {1, -1}, {-1, 1}};
    private static final int[] HEIGHTS = {0, 1, -1};

    private SummonSpots() {
    }

    /** A free spot for {@code mob} near {@code around}, not one of {@code taken}; null when there is none. */
    @Nullable
    static BlockPos find(ServerLevel level, Mob mob, BlockPos around, BoundingBox bounds, List<BlockPos> taken) {
        Vec3 from = Vec3.atBottomCenterOf(around).add(0.0, 1.5, 0.0);
        for (int[] offset : RING) {
            for (int dy : HEIGHTS) {
                BlockPos spot = around.offset(offset[0], dy, offset[1]);
                if (free(level, mob, spot, bounds, taken) && seen(level, mob, from, spot)) {
                    return spot;
                }
            }
        }
        return null;
    }

    private static boolean free(ServerLevel level, Mob mob, BlockPos spot, BoundingBox bounds, List<BlockPos> taken) {
        if (!bounds.isInside(spot) || taken.contains(spot) || !level.isLoaded(spot)) {
            return false;
        }
        BlockPos below = spot.below();
        if (!level.getBlockState(below).isFaceSturdy(level, below, Direction.UP)) {
            return false;
        }
        AABB body = mob.getDimensions(mob.getPose()).makeBoundingBox(Vec3.atBottomCenterOf(spot));
        return level.noCollision(mob, body) && !level.containsAnyLiquid(body);
    }

    /** Never through a wall: the summoner sees the spot. */
    private static boolean seen(ServerLevel level, Mob mob, Vec3 from, BlockPos spot) {
        Vec3 to = Vec3.atBottomCenterOf(spot).add(0.0, 1.0, 0.0);
        return level.clip(new ClipContext(from, to, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mob)).getType()
                == HitResult.Type.MISS;
    }
}
