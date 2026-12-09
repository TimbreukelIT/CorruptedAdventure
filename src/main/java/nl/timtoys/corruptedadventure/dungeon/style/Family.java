package nl.timtoys.corruptedadventure.dungeon.style;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import org.jetbrains.annotations.Nullable;

/**
 * One material in all the shapes a voxel can take: the full block and its stair, slab, wall, pane, fence and carpet,
 * and for a light the variant that hangs on a wall ({@code side}). A missing shape falls back to the nearest one.
 */
public record Family(Block full, @Nullable Block stair, @Nullable Block slab, @Nullable Block wall, @Nullable Block pane,
                     @Nullable Block fence, @Nullable Block carpet, @Nullable Block side) {
    public static Family of(Block full) {
        return new Family(full, null, null, null, null, null, null, null);
    }

    public static Family of(Block full, Block stair, Block slab, @Nullable Block wall) {
        return new Family(full, stair, slab, wall, null, null, null, null);
    }

    /** A light: hangs or stands as {@code full}, on a wall as {@code side}. */
    public static Family light(Block full, @Nullable Block side) {
        return new Family(full, null, null, null, null, null, null, side);
    }

    public Family withPane(Block pane) {
        return new Family(full, stair, slab, wall, pane, fence, carpet, side);
    }

    public Family withFence(Block fence) {
        return new Family(full, stair, slab, wall, pane, fence, carpet, side);
    }

    public Family withCarpet(Block carpet) {
        return new Family(full, stair, slab, wall, pane, fence, carpet, side);
    }

    /** The block of this shape, facing as the voxel does, without its connections (those come from the neighbours). */
    public BlockState state(Form form, Direction facing) {
        return switch (form) {
            case FULL -> upright(full.defaultBlockState(), facing);
            case STAIR, STAIR_TOP -> stair == null ? full.defaultBlockState()
                    : stair.defaultBlockState().setValue(StairBlock.FACING, horizontal(facing))
                    .setValue(StairBlock.HALF, form == Form.STAIR_TOP ? Half.TOP : Half.BOTTOM);
            case SLAB, SLAB_TOP -> slab == null ? full.defaultBlockState()
                    : slab.defaultBlockState().setValue(SlabBlock.TYPE, form == Form.SLAB_TOP ? SlabType.TOP : SlabType.BOTTOM);
            case WALL -> first(wall, fence, pane).defaultBlockState();
            case PANE -> first(pane, wall, fence).defaultBlockState();
            case FENCE -> first(fence, wall, pane).defaultBlockState();
            case CARPET -> carpet == null ? Blocks.AIR.defaultBlockState() : carpet.defaultBlockState();
        };
    }

    /** A light: hanging when it faces down, standing when up, on the wall behind it otherwise. */
    public BlockState light(Direction facing) {
        if (facing.getAxis().isHorizontal() && side != null) {
            BlockState state = side.defaultBlockState();
            return state.hasProperty(BlockStateProperties.HORIZONTAL_FACING)
                    ? state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing) : state;
        }
        BlockState state = full.defaultBlockState();
        return state.hasProperty(LanternBlock.HANGING) ? state.setValue(LanternBlock.HANGING, facing == Direction.DOWN) : state;
    }

    private Block first(@Nullable Block a, @Nullable Block b, @Nullable Block c) {
        return a != null ? a : b != null ? b : c != null ? c : full;
    }

    private static BlockState upright(BlockState state, Direction facing) {
        if (state.hasProperty(BlockStateProperties.AXIS)) {
            return state.setValue(BlockStateProperties.AXIS, facing.getAxis());
        }
        if (state.hasProperty(BlockStateProperties.FACING)) {
            return state.setValue(BlockStateProperties.FACING, facing);
        }
        if (state.hasProperty(BlockStateProperties.HORIZONTAL_FACING) && facing.getAxis().isHorizontal()) {
            return state.setValue(BlockStateProperties.HORIZONTAL_FACING, facing);
        }
        return state;
    }

    private static Direction horizontal(Direction facing) {
        return facing.getAxis().isHorizontal() ? facing : Direction.NORTH;
    }
}
