package nl.timtoys.corruptedadventure.dungeon.dev;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

/**
 * Builds a plan's roles in a world with a plain debug palette, a chunk column at a time: the studio's view of a
 * dungeon until the engine core's {@code DungeonBuilder} and a real palette are merged (INT-E switches the studio to
 * them). Rock ({@code KEEP}) is left alone; walls, panes and fences get no connections.
 */
public final class PreviewBuild {
    private PreviewBuild() {
    }

    @FunctionalInterface
    public interface BlockSink {
        void set(BlockPos world, BlockState state);
    }

    /** @return the number of blocks set */
    public static int build(DungeonPlan plan, BlockSink sink) {
        BoundingBox bounds = plan.bounds();
        BlockPos.MutableBlockPos local = new BlockPos.MutableBlockPos();
        int set = 0;
        for (int cx = bounds.minX() >> 4; cx <= bounds.maxX() >> 4; cx++) {
            for (int cz = bounds.minZ() >> 4; cz <= bounds.maxZ() >> 4; cz++) {
                BoundingBox column = new BoundingBox(Math.max(cx << 4, bounds.minX()), bounds.minY(), Math.max(cz << 4, bounds.minZ()),
                        Math.min((cx << 4) + 15, bounds.maxX()), bounds.maxY(), Math.min((cz << 4) + 15, bounds.maxZ()));
                PlanRaster.Raster raster = PlanRaster.fill(plan, column);
                for (int y = column.minY(); y <= column.maxY(); y++) {
                    for (int z = column.minZ(); z <= column.maxZ(); z++) {
                        for (int x = column.minX(); x <= column.maxX(); x++) {
                            Voxel voxel = raster.get(x, y, z);
                            if (voxel.role() == Role.KEEP) {
                                continue;
                            }
                            BlockState state = state(voxel).rotate(plan.site().rotation());
                            sink.set(plan.site().world(local.set(x, y, z)), state);
                            set++;
                        }
                    }
                }
            }
        }
        return set;
    }

    /** The debug palette: one material family per role, the voxel's form and facing applied. */
    static BlockState state(Voxel voxel) {
        if (voxel.role() == Role.AIR) {
            return Blocks.AIR.defaultBlockState();
        }
        Family family = family(voxel.role());
        BlockState state = switch (voxel.form()) {
            case FULL -> family.full.defaultBlockState();
            case STAIR, STAIR_TOP -> family.stair.defaultBlockState()
                    .setValue(StairBlock.FACING, horizontal(voxel.facing()))
                    .setValue(StairBlock.HALF, voxel.form() == Form.STAIR_TOP ? Half.TOP : Half.BOTTOM);
            case SLAB, SLAB_TOP -> family.slab.defaultBlockState()
                    .setValue(SlabBlock.TYPE, voxel.form() == Form.SLAB_TOP ? SlabType.TOP : SlabType.BOTTOM);
            case WALL -> family.wall.defaultBlockState();
            case PANE -> Blocks.IRON_BARS.defaultBlockState();
            case FENCE -> Blocks.DARK_OAK_FENCE.defaultBlockState();
            case CARPET -> Blocks.GRAY_CARPET.defaultBlockState();
        };
        if (state.hasProperty(RotatedPillarBlock.AXIS)) {
            state = state.setValue(RotatedPillarBlock.AXIS, voxel.facing().getAxis());
        }
        return state;
    }

    private static Direction horizontal(Direction facing) {
        return facing.getAxis().isHorizontal() ? facing : Direction.NORTH;
    }

    private record Family(Block full, Block stair, Block slab, Block wall) {
    }

    private static final Family STONE_BRICKS = new Family(Blocks.STONE_BRICKS, Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB,
            Blocks.STONE_BRICK_WALL);
    private static final Family DEEPSLATE_BRICKS = new Family(Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICK_STAIRS,
            Blocks.DEEPSLATE_BRICK_SLAB, Blocks.DEEPSLATE_BRICK_WALL);
    private static final Family POLISHED_DEEPSLATE = new Family(Blocks.POLISHED_DEEPSLATE, Blocks.POLISHED_DEEPSLATE_STAIRS,
            Blocks.POLISHED_DEEPSLATE_SLAB, Blocks.POLISHED_DEEPSLATE_WALL);
    private static final Family TILES = new Family(Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_STAIRS,
            Blocks.DEEPSLATE_TILE_SLAB, Blocks.DEEPSLATE_TILE_WALL);
    private static final Family COBBLE = new Family(Blocks.COBBLESTONE, Blocks.COBBLESTONE_STAIRS, Blocks.COBBLESTONE_SLAB,
            Blocks.COBBLESTONE_WALL);
    private static final Family TUFF = new Family(Blocks.TUFF, Blocks.TUFF_STAIRS, Blocks.TUFF_SLAB, Blocks.TUFF_WALL);

    private static Family family(Role role) {
        return switch (role) {
            case SHELL -> single(Blocks.DEEPSLATE, COBBLE);
            case WALL, ARCH, STAIR -> STONE_BRICKS;
            case WALL_TRIM -> single(Blocks.CHISELED_STONE_BRICKS, STONE_BRICKS);
            case FLOOR -> POLISHED_DEEPSLATE;
            case FLOOR_ACCENT -> TILES;
            case CEILING -> DEEPSLATE_BRICKS;
            case PILLAR -> single(Blocks.POLISHED_BASALT, DEEPSLATE_BRICKS);
            case RAIL -> single(Blocks.POLISHED_ANDESITE, STONE_BRICKS);
            case LIGHT -> single(Blocks.LANTERN, STONE_BRICKS);
            case LIGHT_HIDDEN -> single(Blocks.GLOWSTONE, STONE_BRICKS);
            case RUBBLE -> COBBLE;
            case SEDIMENT -> single(Blocks.PACKED_MUD, COBBLE);
            case GROWTH -> single(Blocks.MOSS_BLOCK, COBBLE);
            case CORRUPTION -> single(Blocks.CRYING_OBSIDIAN, COBBLE);
            case STRATA -> TUFF;
            // Glass, not water: nothing may flow out into the studio's void.
            case FLUID -> single(Blocks.LIGHT_BLUE_STAINED_GLASS, COBBLE);
            case MECHANISM -> single(Blocks.REDSTONE_BLOCK, STONE_BRICKS);
            case PORT -> single(Blocks.LIME_STAINED_GLASS, STONE_BRICKS);
            case AIR, KEEP -> throw new IllegalArgumentException("No block for " + role);
        };
    }

    /** A family whose full block is {@code full} and whose other forms come from {@code forms}. */
    private static Family single(Block full, Family forms) {
        return new Family(full, forms.stair, forms.slab, forms.wall);
    }
}
