package nl.timtoys.corruptedadventure.temple.sun;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.registry.ModBlocks;
import nl.timtoys.corruptedadventure.registry.ModWardens;
import nl.timtoys.corruptedadventure.temple.HeightContext;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;
import nl.timtoys.corruptedadventure.temple.TempleDesign;
import nl.timtoys.corruptedadventure.temple.TempleLayout;

import java.util.Arrays;
import java.util.List;

/**
 * The Sun Warden's temple in the world: {@link SunTempleShape} in blocks, with its own canyon. The shape's frame is the
 * temple's turned half round (shape (x, z) = local (-x, -z)): the temple's front (+Z, towards the world's centre) is the
 * side of the hall the players arrive by, so the carved facade looks outward, to the volcanoes.
 */
public final class SunTemple implements TempleDesign {
    /** The canyon bed (plate: arena on the canyon floor at Y ~70, the plateau at ~125). */
    public static final int FLOOR_Y = 70;
    /** Deeper than this below the floor the old terrain is never filled in. */
    private static final int FOOTING = -40;
    private static final int ARENA_TOP = 30;
    private static final int SAMPLE = 8;

    private final TempleLayout layout = layoutOf();

    private static TempleLayout layoutOf() {
        List<BlockPos> pedestals = Arrays.stream(SunTempleShape.sockets())
                .map(socket -> new BlockPos(-socket[0], 0, -socket[1]))
                .toList();
        BlockState bars = Blocks.IRON_BARS.defaultBlockState()
                .setValue(IronBarsBlock.EAST, true).setValue(IronBarsBlock.WEST, true);
        // Each gate slams shut as a grille with the sand banked up behind it.
        BlockState sand = Blocks.SAND.defaultBlockState();
        int half = SunTempleShape.GATE_HALF;
        int top = SunTempleShape.GATE_HEIGHT - 1;
        List<TempleLayout.Gate> gates = List.of(
                new TempleLayout.Gate(new BoundingBox(-half, 0, 20, half, top, 20), bars),
                new TempleLayout.Gate(new BoundingBox(-half, 0, 21, half, top, 21), sand),
                new TempleLayout.Gate(new BoundingBox(-half, 0, -20, half, top, -20), bars),
                new TempleLayout.Gate(new BoundingBox(-half, 0, -21, half, top, -21), sand));
        return new TempleLayout(
                new BoundingBox(-SunTempleShape.MAX_X, FOOTING, -SunTempleShape.MAX_Z,
                        -SunTempleShape.MIN_X, SunTempleShape.CLEAR_TOP, -SunTempleShape.MIN_Z),
                new BoundingBox(-19, -1, -19, 19, ARENA_TOP, 19),
                BlockPos.ZERO,
                pedestals,
                gates,
                List.of(new BoundingBox(-19, -1, -19, 19, 12, 19)),
                List.of(),
                new BlockPos(0, 0, -36));
    }

    @Override
    public TempleLayout layout() {
        return layout;
    }

    @Override
    public int originY(HeightContext context) {
        return FLOOR_Y;
    }

    @Override
    public boolean inArena(Vec3 local) {
        return local.x * local.x + local.z * local.z <= SunTempleShape.ARENA_RADIUS * SunTempleShape.ARENA_RADIUS
                && local.y >= -2.0 && local.y <= ARENA_TOP;
    }

    @Override
    public void build(TempleCanvas canvas) {
        canvas.columns((x, z) -> column(canvas, x, z));
        for (BlockPos pedestal : layout.pedestals()) {
            canvas.set(pedestal.getX(), pedestal.getY(), pedestal.getZ(), ModWardens.SEAL_PEDESTAL.get().defaultBlockState());
        }
    }

    private static void column(TempleCanvas canvas, int x, int z) {
        if (!SunTempleShape.inFootprint(-x, -z)) {
            return;
        }
        int natural = natural(canvas, x, z);
        for (int y = Math.max(canvas.minY(), SunTempleShape.MIN_Y); y <= canvas.maxY(); y++) {
            SunTempleShape.Cell cell = SunTempleShape.at(-x, y, -z, natural);
            if (cell == SunTempleShape.Cell.KEEP) {
                continue;
            }
            if (cell == SunTempleShape.Cell.AIR) {
                if (!canvas.get(x, y, z).isAir()) {
                    canvas.air(x, y, z);
                }
                continue;
            }
            canvas.set(x, y, z, state(canvas, cell, x, y, z));
        }
        footing(canvas, x, z);
    }

    /** Over a deep gully the temple stands on rock, not in the air: filled down to the first solid block. */
    private static void footing(TempleCanvas canvas, int x, int z) {
        if (canvas.get(x, SunTempleShape.MIN_Y, z).isAir()) {
            return;
        }
        for (int y = SunTempleShape.MIN_Y - 1; y >= canvas.minY(); y--) {
            BlockState there = canvas.get(x, y, z);
            if (!there.isAir() && there.getFluidState().isEmpty() && !there.canBeReplaced()) {
                return;
            }
            canvas.set(x, y, z, strata(canvas, x, y, z));
        }
    }

    /**
     * The old terrain's height, sampled on a grid and interpolated: asking the generator costs a whole noise column, far
     * too much for every column of a temple this size (it stalled the server for over a minute).
     */
    private static int natural(TempleCanvas canvas, int x, int z) {
        int x0 = Math.floorDiv(x, SAMPLE) * SAMPLE;
        int z0 = Math.floorDiv(z, SAMPLE) * SAMPLE;
        double tx = (x - x0) / (double) SAMPLE;
        double tz = (z - z0) / (double) SAMPLE;
        double north = canvas.surface(x0, z0) * (1 - tx) + canvas.surface(x0 + SAMPLE, z0) * tx;
        double south = canvas.surface(x0, z0 + SAMPLE) * (1 - tx) + canvas.surface(x0 + SAMPLE, z0 + SAMPLE) * tx;
        return (int) Math.round(north * (1 - tz) + south * tz);
    }

    private static BlockState state(TempleCanvas canvas, SunTempleShape.Cell cell, int x, int y, int z) {
        return switch (cell) {
            case STRATA -> strata(canvas, x, y, z);
            case SAND_TOP -> Blocks.RED_SAND.defaultBlockState();
            case FLOOR, SMOOTH -> ModBlocks.SMOOTH_SCORCHED_SANDSTONE.get().defaultBlockState();
            case FLOOR_STRIPE, BRICKS -> ModBlocks.CANYON_STONE_BRICKS.get().defaultBlockState();
            case FLOOR_MARK, CUT -> ModBlocks.CUT_SCORCHED_SANDSTONE.get().defaultBlockState();
            case CHISELED -> ModBlocks.CHISELED_SCORCHED_SANDSTONE.get().defaultBlockState();
            case SUN -> ModBlocks.RAW_SUNSTONE_BLOCK.get().defaultBlockState();
            case DEW -> ModBlocks.DEW_CRYSTAL_BLOCK.get().defaultBlockState();
            case PILLAR -> ModBlocks.SCORCHED_SANDSTONE.get().defaultBlockState();
            case LAMP -> Blocks.OCHRE_FROGLIGHT.defaultBlockState();
            // The shape's compass is the temple's turned half round.
            case STAIR_EAST -> stairs(Direction.WEST);
            case STAIR_WEST -> stairs(Direction.EAST);
            case STAIR_NORTH -> stairs(Direction.SOUTH);
            case STAIR_SOUTH -> stairs(Direction.NORTH);
            case KEEP, AIR -> Blocks.AIR.defaultBlockState();
        };
    }

    private static BlockState stairs(Direction facing) {
        return ModBlocks.CANYON_STONE_BRICK_STAIRS.get().defaultBlockState().setValue(StairBlock.FACING, facing);
    }

    /** The canyon's bands, a little wavy, the same height giving the same layer all round the temple. */
    private static BlockState strata(TempleCanvas canvas, int x, int y, int z) {
        BlockPos world = canvas.site().world(x, y, z);
        int wave = (int) Math.round(Math.sin(world.getX() * 0.071) + Math.sin(world.getZ() * 0.093));
        return switch (Math.floorMod(Math.floorDiv(world.getY() + wave, 3), 7)) {
            case 0, 4 -> ModBlocks.RED_CANYON_STONE.get().defaultBlockState();
            case 1, 5 -> ModBlocks.ORANGE_CANYON_STONE.get().defaultBlockState();
            case 2 -> ModBlocks.CREAM_CANYON_STONE.get().defaultBlockState();
            case 3 -> Blocks.TERRACOTTA.defaultBlockState();
            default -> ModBlocks.SCORCHED_SANDSTONE.get().defaultBlockState();
        };
    }
}
