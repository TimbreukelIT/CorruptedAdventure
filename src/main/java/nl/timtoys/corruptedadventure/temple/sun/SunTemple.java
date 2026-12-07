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
import nl.timtoys.corruptedadventure.temple.blend.BlendStyle;
import nl.timtoys.corruptedadventure.temple.blend.Footprint;
import nl.timtoys.corruptedadventure.temple.blend.TempleBlend;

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
    /** The shared blend's slope: this wide at least, at most, with ledges of this height. */
    private static final int SKIRT = 20;
    private static final int SKIRT_MAX = 36;
    private static final int LEDGE = 5;
    /** The slope, plus the third beyond it where rubble still falls. */
    private static final int REACH = SKIRT_MAX * 4 / 3;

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
                new BoundingBox(-SunTempleShape.MAX_X - REACH, FOOTING, -SunTempleShape.MAX_Z - REACH,
                        -SunTempleShape.MIN_X + REACH, SunTempleShape.CLEAR_TOP, -SunTempleShape.MIN_Z + REACH),
                new BoundingBox(-19, -1, -19, 19, ARENA_TOP, 19),
                BlockPos.ZERO,
                pedestals,
                gates,
                List.of(new BoundingBox(-19, -1, -19, 19, 12, 19)),
                // The temple itself; the slopes round it are ordinary land.
                List.of(core()),
                new BlockPos(0, 0, -36));
    }

    private static BoundingBox core() {
        return new BoundingBox(-SunTempleShape.MAX_X, FOOTING, -SunTempleShape.MAX_Z,
                -SunTempleShape.MIN_X, SunTempleShape.CLEAR_TOP, -SunTempleShape.MIN_Z);
    }

    @Override
    public BoundingBox treeClearance() {
        return core();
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
        blend(canvas).apply();
        canvas.columns((x, z) -> column(canvas, x, z));
        for (BlockPos pedestal : layout.pedestals()) {
            canvas.set(pedestal.getX(), pedestal.getY(), pedestal.getZ(), ModWardens.SEAL_PEDESTAL.get().defaultBlockState());
        }
    }

    /** The mesa round the temple runs down into the old land; out of the canyon's mouth the way stays low. */
    private static TempleBlend blend(TempleCanvas canvas) {
        Footprint footprint = Footprint.box(-SunTempleShape.MAX_X, -SunTempleShape.MAX_Z,
                -SunTempleShape.MIN_X, -SunTempleShape.MIN_Z);
        TempleBlend.Edge edge = (x, z) -> SunTempleShape.inCanyon(-x, -z) ? 0 : SunTempleShape.PLATEAU;
        BlendStyle style = BlendStyle.of(
                        List.of(ModBlocks.RED_CANYON_STONE.get().defaultBlockState(),
                                ModBlocks.ORANGE_CANYON_STONE.get().defaultBlockState()),
                        List.of(ModBlocks.SCORCHED_SANDSTONE.get().defaultBlockState(),
                                ModBlocks.SCORCHED_SANDSTONE_SLAB.get().defaultBlockState()))
                .slope(SKIRT, SKIRT_MAX, LEDGE)
                .limits(SunTempleShape.PLATEAU + 12, 2)
                .growth(List.of(Blocks.DEAD_BUSH.defaultBlockState()), null, 0.06F)
                .rubbleDensity(0.2F);
        return new TempleBlend(canvas, footprint, edge, style)
                .open((x, z) -> SunTempleShape.inCanyon(-x, -z) ? 0.0 : 1.0);
    }

    private static void column(TempleCanvas canvas, int x, int z) {
        if (!SunTempleShape.inFootprint(-x, -z)) {
            return;
        }
        for (int y = Math.max(canvas.minY(), SunTempleShape.MIN_Y); y <= canvas.maxY(); y++) {
            SunTempleShape.Cell cell = SunTempleShape.at(-x, y, -z);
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
