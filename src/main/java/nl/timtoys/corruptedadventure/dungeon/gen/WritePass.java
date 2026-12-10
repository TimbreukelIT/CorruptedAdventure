package nl.timtoys.corruptedadventure.dungeon.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.StairsShape;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.field.DungeonNoise;
import nl.timtoys.corruptedadventure.dungeon.style.DungeonStyle;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;

/**
 * Turns the chunk's roles into blocks through the style and writes them on the canvas, connections and stair corners
 * included. Air only where the world is not air already; shell only below the natural ground and only where the
 * world has no solid ground of its own (its rock comes from the strata). The randomness of a block depends on its local
 * position only, so a dungeon looks the same in every world.
 */
final class WritePass implements Pass {
    private static final StairsShape[] SHAPES = StairsShape.values();

    @Override
    public void run(RoleBuffer b, PassContext ctx) {
        TempleCanvas canvas = ctx.canvas();
        DungeonStyle style = ctx.style();
        if (canvas == null || style == null) {
            return;
        }
        BoundingBox core = b.core();
        int y0 = Math.max(core.minY(), canvas.minY());
        int y1 = Math.min(core.maxY(), canvas.maxY());
        long salt = 0x2545F4914F6CDD1DL * (ctx.plan().kind().ordinal() + 1);
        XoroshiroRandomSource random = new XoroshiroRandomSource(salt);
        DungeonNoise strataNoise = new DungeonNoise(salt, 1.0);
        for (int x = core.minX(); x <= core.maxX(); x++) {
            for (int z = core.minZ(); z <= core.maxZ(); z++) {
                int ground = canvas.ground(x, z);
                if (ground == Integer.MIN_VALUE) {
                    continue;
                }
                for (int y = y0; y <= y1; y++) {
                    Voxel v = b.get(x, y, z);
                    switch (v.role()) {
                        case KEEP -> {
                        }
                        case SHELL -> {
                            if (y < ground && !TempleCanvas.isGround(canvas.get(x, y, z))) {
                                BlockPos world = canvas.site().world(x, y, z);
                                canvas.set(x, y, z, style.strata().rock(strataNoise, world.getX(), world.getY(), world.getZ()));
                            }
                        }
                        case AIR, PORT -> {
                            if (!canvas.get(x, y, z).isAir()) {
                                canvas.air(x, y, z);
                            }
                        }
                        default -> {
                            random.setSeed(Mth.getSeed(x, y, z) ^ salt);
                            BlockState state = style.state(v, x, y, z, random);
                            if (state != null) {
                                canvas.set(x, y, z, connect(state, b.links(x, y, z)));
                            }
                        }
                    }
                }
            }
        }
    }

    /** The connections and corner the connect pass worked out, on the block that came of the voxel. */
    static BlockState connect(BlockState state, int links) {
        if (state.getBlock() instanceof WallBlock) {
            WallSide joined = (links & ConnectPass.TALL) != 0 ? WallSide.TALL : WallSide.LOW;
            return state.setValue(WallBlock.UP, (links & ConnectPass.UP) != 0)
                    .setValue(WallBlock.NORTH_WALL, side(links, Direction.NORTH) ? joined : WallSide.NONE)
                    .setValue(WallBlock.EAST_WALL, side(links, Direction.EAST) ? joined : WallSide.NONE)
                    .setValue(WallBlock.SOUTH_WALL, side(links, Direction.SOUTH) ? joined : WallSide.NONE)
                    .setValue(WallBlock.WEST_WALL, side(links, Direction.WEST) ? joined : WallSide.NONE);
        }
        if (state.getBlock() instanceof CrossCollisionBlock) {
            return state.setValue(CrossCollisionBlock.NORTH, side(links, Direction.NORTH))
                    .setValue(CrossCollisionBlock.EAST, side(links, Direction.EAST))
                    .setValue(CrossCollisionBlock.SOUTH, side(links, Direction.SOUTH))
                    .setValue(CrossCollisionBlock.WEST, side(links, Direction.WEST));
        }
        if (state.getBlock() instanceof StairBlock) {
            return state.setValue(StairBlock.SHAPE, SHAPES[Math.min(links & 7, SHAPES.length - 1)]);
        }
        return state;
    }

    private static boolean side(int links, Direction side) {
        return (links & 1 << side.get2DDataValue()) != 0;
    }
}
