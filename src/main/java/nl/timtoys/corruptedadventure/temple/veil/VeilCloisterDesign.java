package nl.timtoys.corruptedadventure.temple.veil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.plan.Port;
import nl.timtoys.corruptedadventure.registry.ModBlocks;
import nl.timtoys.corruptedadventure.registry.ModWardens;
import nl.timtoys.corruptedadventure.temple.HeightContext;
import nl.timtoys.corruptedadventure.temple.SiteSpot;
import nl.timtoys.corruptedadventure.temple.SpotContext;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;
import nl.timtoys.corruptedadventure.temple.TempleDesign;
import nl.timtoys.corruptedadventure.temple.TempleLayout;
import nl.timtoys.corruptedadventure.temple.blend.BlendStyle;
import nl.timtoys.corruptedadventure.temple.blend.Footprint;
import nl.timtoys.corruptedadventure.temple.blend.TempleBlend;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;

import static nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout.*;

/**
 * The Veil Cloister: the temple of The Veil Warden with its own dry gully ({@link VeilGully}), the building
 * ({@link VeilCloisterBlocks}) half sunk in it. The gully runs along the border, so one bank looks to ring 1 and the
 * other to ring 2, as on the plate.
 */
public final class VeilCloisterDesign implements TempleDesign {
    private static final int LOWEST_ORIGIN = 40;
    private static final int PROTECT_X = WALL + 12;
    private static final int PROTECT_Z = WALL + 10;
    /** Where the banks of the gully stand: sampled for the height, and kept free of trees. */
    private static final int BANK = WALL + 18;

    private final TempleLayout layout = createLayout();

    private static TempleLayout createLayout() {
        BlockState bars = Blocks.IRON_BARS.defaultBlockState()
                .setValue(IronBarsBlock.EAST, true).setValue(IronBarsBlock.WEST, true);
        BlockState barsAlongZ = Blocks.IRON_BARS.defaultBlockState()
                .setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true);
        List<TempleLayout.Gate> gates = List.of(
                new TempleLayout.Gate(new BoundingBox(-GATE_HALF, 0, WALL, GATE_HALF, GATE_HEIGHT - 1, WALL), bars),
                new TempleLayout.Gate(new BoundingBox(-GATE_HALF, 0, -WALL, GATE_HALF, GATE_HEIGHT - 1, -WALL), bars),
                // D5: the Veil Gate in the -x wall, cut by the dungeon (De Onderkerk): the way out to ring 2.
                new TempleLayout.Gate(VEIL_GATE, barsAlongZ));
        List<BoundingBox> restore = new ArrayList<>();
        restore.add(new BoundingBox(-COLLAPSE_HALF_X, BED, -COLLAPSE_HALF_Z, COLLAPSE_HALF_X, -1, COLLAPSE_HALF_Z));
        for (int[] pillar : BREAKING_PILLARS) {
            restore.add(new BoundingBox(pillar[0], 0, pillar[1], pillar[0], PILLAR_TOP, pillar[1]));
        }
        return new TempleLayout(
                new BoundingBox(-REACH_X, MIN_Y - 3, -REACH_Z, REACH_X, MAX_Y, REACH_Z),
                new BoundingBox(-(WALL - 1), BED, -(WALL - 1), WALL - 1, ROOF + 4, WALL - 1),
                new BlockPos(0, 1, 0),
                List.of(new BlockPos(PEDESTAL, 0, PEDESTAL), new BlockPos(-PEDESTAL, 0, PEDESTAL),
                        new BlockPos(-PEDESTAL, 0, -PEDESTAL), new BlockPos(PEDESTAL, 0, -PEDESTAL)),
                gates,
                restore,
                List.of(new BoundingBox(-PROTECT_X, MIN_Y - 3, -PROTECT_Z, PROTECT_X, MAX_Y, PROTECT_Z)),
                // D5: thrown out into the dungeon's gatehouse under the bell tower, by its hearth.
                THROWN_OUT);
    }

    /** The Veil Gate's grille in the -x wall (the dungeon cuts the opening). */
    public static final BoundingBox VEIL_GATE = new BoundingBox(-WALL, 0, -GATE_HALF, -WALL, GATE_HEIGHT - 1, GATE_HALF);
    /** Where the arena puts whoever it throws out: in the gatehouse in the tower's foot. */
    public static final BlockPos THROWN_OUT = new BlockPos(-2, 0, WALL + 2);

    @Override
    public Map<String, Port> ports() {
        // The inner gate (the arena's front gate, out to the gatehouse) and the Veil Gate (out to ring 2). No "entry":
        // De Onderkerk begins in the gully, not at the temple, and the engine's sample hangs at an "entry" port.
        return Map.of(
                "arena", new Port(new BlockPos(0, 0, WALL), Direction.SOUTH, 2 * GATE_HALF + 1, GATE_HEIGHT),
                "exit", new Port(new BlockPos(-WALL, 0, 0), Direction.WEST, 2 * GATE_HALF + 1, GATE_HEIGHT));
    }

    @Override
    public TempleLayout layout() {
        return layout;
    }

    @Override
    public BoundingBox treeClearance() {
        return new BoundingBox(-BANK, 0, -REACH_Z + 20, BANK, 0, REACH_Z - 20);
    }

    @Override
    public SiteSpot locate(SpotContext context) {
        int[] at = VeilSiteFinder.find(context);
        // The front looks along the border, not at the world's centre: the gully follows the boundary.
        Direction facing = context.inward(at[0], at[1]).getClockWise();
        return new SiteSpot(at[0], at[1], facing);
    }

    @Override
    public int originY(HeightContext context) {
        // The middle height of the banks, so one hill or hollow beside them does not lift or drown the whole cloister.
        SiteSpot spot = context.spot();
        int[] heights = new int[9];
        for (int i = 0; i < heights.length; i++) {
            heights[i] = context.surface(spot.x() + (i % 3 - 1) * BANK, spot.z() + (i / 3 - 1) * BANK);
        }
        Arrays.sort(heights);
        return Math.max(LOWEST_ORIGIN, heights[heights.length / 2] - SUNK);
    }

    @Override
    public void build(TempleCanvas canvas) {
        // Never a square of its own: the bed, the walls and what stands against them.
        Footprint own = VeilGully.bed().or(Footprint.box(-WALL - 1, -WALL - 1, WALL + 1, WALL + 1))
                .or(Footprint.box(-6, -PROTECT_Z, 6, PROTECT_Z))
                .or(VeilOutworks.footprint());
        TempleBlend blend = new TempleBlend(canvas, own, (x, z) -> VeilGully.height(z), style())
                // The way in along the bed, at both gates.
                .open(VeilGully.way());
        blend.apply();
        canvas.columns((x, z) -> {
            if (own.distance(x, z) <= 0.0) {
                bed(canvas, blend, x, z);
            }
            for (int y = Math.max(MIN_Y, canvas.minY()); y <= Math.min(MAX_Y, canvas.maxY()); y++) {
                BlockState state = VeilCloisterBlocks.stateAt(x, y, z);
                if (state != null) {
                    canvas.set(x, y, z, state);
                }
            }
            slide(canvas, x, z);
        });
        for (BlockPos pedestal : layout.pedestals()) {
            canvas.set(pedestal.getX(), pedestal.getY(), pedestal.getZ(), ModWardens.SEAL_PEDESTAL.get().defaultBlockState());
        }
    }

    private static BlendStyle style() {
        return BlendStyle.of(
                        List.of(Blocks.STONE_BRICKS.defaultBlockState(), Blocks.CRACKED_STONE_BRICKS.defaultBlockState(),
                                Blocks.ANDESITE.defaultBlockState()),
                        List.of(Blocks.COBBLESTONE.defaultBlockState(), Blocks.COBBLESTONE_SLAB.defaultBlockState(),
                                Blocks.STONE_BRICK_STAIRS.defaultBlockState(), Blocks.CRACKED_STONE_BRICKS.defaultBlockState()))
                .slope(12, 30, 4)
                .growth(List.of(Blocks.DEAD_BUSH.defaultBlockState()), ModBlocks.DEAD_LOG.get().defaultBlockState(), 0.1F)
                .rubbleDensity(0.25F);
    }

    /** One column of the gully floor, with nothing of the land left above it. */
    private static void bed(TempleCanvas canvas, TempleBlend blend, int x, int z) {
        // Where the land is lower than the way up, the way follows the land.
        int floor = Math.min(VeilGully.height(z), Math.max(0, canvas.ground(x, z)));
        blend.clearAbove(x, z, floor);
        canvas.fill(x, -4, z, x, floor - 2, z, Blocks.COARSE_DIRT.defaultBlockState());
        blend.foundation(x, z, -4, -MIN_Y - 4, Blocks.STONE.defaultBlockState());
        canvas.set(x, floor - 1, z, VeilGully.floor(x, z));
        // Dead snags and brush beside the building and along the way down.
        if ((Math.abs(x) > WALL + 5 || Math.abs(z) > PROTECT_Z) && VeilGully.way().distance(x, z) > 1.0
                && VeilGully.slide(x, z) == 0) {
            int noise = VeilCloisterBlocks.noise(x, 7, z);
            if (noise == 0) {
                int height = 2 + VeilCloisterBlocks.noise(x, 11, z) % 4;
                canvas.fill(x, floor, z, x, floor + height - 1, z, ModBlocks.DEAD_LOG.get().defaultBlockState());
            } else if (noise < 5) {
                canvas.set(x, floor - 1, z, Blocks.COARSE_DIRT.defaultBlockState());
                canvas.set(x, floor, z, Blocks.DEAD_BUSH.defaultBlockState());
            }
        }
    }

    /** The earth slid against the walls: only where the building itself left the column free. */
    private static void slide(TempleCanvas canvas, int x, int z) {
        int top = VeilGully.slide(x, z);
        for (int y = 0; y < top; y++) {
            BlockState built = VeilCloisterBlocks.stateAt(x, y, z);
            if (built == null) {
                canvas.set(x, y, z, VeilGully.rubble(x, y, z, top));
            }
        }
        if (top > 0 && VeilCloisterBlocks.stateAt(x, top, z) == null && VeilCloisterBlocks.noise(x, 17, z) < 8) {
            canvas.set(x, top - 1, z, Blocks.COARSE_DIRT.defaultBlockState());
            canvas.set(x, top, z, Blocks.DEAD_BUSH.defaultBlockState());
        }
    }
}
