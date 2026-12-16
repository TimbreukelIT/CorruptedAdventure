package nl.timtoys.corruptedadventure.dungeon.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FenceBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.phys.shapes.VoxelShape;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;
import nl.timtoys.corruptedadventure.temple.WardenSite;

/**
 * The blocks of a world a dungeon stands in, as the stair audit reads them ({@link StairAudit.Site}): whatever is there
 * now, whoever put it (the dungeon, its furniture, the temple, the land, a tree). A block counts by what a body meets:
 * its collision shape, and for stairs, slabs, walls, bars and fences their kind.
 *
 * @param level the world, or any view of its blocks
 * @param site  where the plan's local (0, 0, 0) stands and how it is turned
 */
public record BlockSite(BlockGetter level, WardenSite site) implements StairAudit.Site {
    /** A carpet, a layer of snow: nothing one bumps into or steps up. */
    private static final double FLAT = 0.125;

    @Override
    public Voxel at(BlockPos local) {
        BlockPos world = site.world(local);
        BlockState state = level.getBlockState(world);
        Voxel v = voxel(state, state.getCollisionShape(level, world));
        return v.facing().getAxis().isHorizontal() ? v.with(local(v.facing())) : v;
    }

    @Override
    public boolean bent(BlockPos local) {
        BlockState state = level.getBlockState(site.world(local));
        return state.getBlock() instanceof StairBlock && state.getValue(StairBlock.SHAPE) != StairsShape.STRAIGHT;
    }

    @Override
    public String name(BlockPos local) {
        return BuiltInRegistries.BLOCK.getKey(level.getBlockState(site.world(local)).getBlock()).getPath();
    }

    /**
     * A block as a voxel, without a world (a temple's own block function): a stair or slab in its form, a wall, bars
     * or a fence as a rail, a full cube as a wall, nothing to bump into as air, and anything else that has a shape (a
     * lantern, a chest, a hearth) as a mechanism: in the way, and not a full block.
     */
    public static Voxel voxel(BlockState state) {
        return voxel(state, state.getCollisionShape(EmptyBlockGetter.INSTANCE, BlockPos.ZERO));
    }

    private static Voxel voxel(BlockState state, VoxelShape shape) {
        Block block = state.getBlock();
        if (block instanceof StairBlock) {
            return Voxel.of(Role.STAIR, state.getValue(StairBlock.HALF) == Half.TOP ? Form.STAIR_TOP : Form.STAIR,
                    state.getValue(StairBlock.FACING));
        }
        if (block instanceof SlabBlock) {
            return switch (state.getValue(SlabBlock.TYPE)) {
                case BOTTOM -> Voxel.of(Role.STAIR, Form.SLAB);
                case TOP -> Voxel.of(Role.STAIR, Form.SLAB_TOP);
                case DOUBLE -> Voxel.of(Role.WALL);
            };
        }
        if (block instanceof WallBlock) {
            return Voxel.of(Role.RAIL, Form.WALL);
        }
        if (block instanceof FenceBlock) {
            return Voxel.of(Role.RAIL, Form.FENCE);
        }
        if (block instanceof IronBarsBlock) {
            return Voxel.of(Role.RAIL, Form.PANE);
        }
        if (shape.isEmpty() || shape.max(Direction.Axis.Y) <= FLAT) {
            return Voxel.AIR;
        }
        return Voxel.of(Block.isShapeFullBlock(shape) ? Role.WALL : Role.MECHANISM);
    }

    /** A direction of the world in the plan's frame. */
    private Direction local(Direction world) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (site.rotation().rotate(side) == world) {
                return side;
            }
        }
        return world;
    }
}
