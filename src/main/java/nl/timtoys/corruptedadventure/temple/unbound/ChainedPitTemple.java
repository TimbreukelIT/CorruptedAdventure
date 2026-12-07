package nl.timtoys.corruptedadventure.temple.unbound;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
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
 * The Chained Pit, the temple of The Unbound Warden on boundary 4-5 (the broken reach): platforms on chains over a break
 * in the land that goes down to the void. Plan in {@link ChainedPitLayout}, buildings in {@link ChainedPitShape}, the
 * break itself in {@link ChainedPitTerrain}; the land round it is melted in with {@link TempleBlend}.
 */
public final class ChainedPitTemple implements TempleDesign {
    /** Far enough down to reach the bottom of any world: the pit ends in the void. */
    private static final int DEPTH = -400;
    private static final int TOP = 64;
    private static final int ARENA_BOTTOM = -18;
    private static final int ARENA_TOP = 28;
    private static final int SURFACE_SAMPLES = 16;
    private static final int SLOPE = 14;
    private static final int MAX_SLOPE = 28;
    /** Nothing is built further down than this: below it the cut land is all there is. */
    private static final int LOWEST_BUILT = -58;
    private static final int FOUNDATION = 28;
    /** The temple itself: protected from digging, and free of trees. */
    private static final int REACH = (int) Math.ceil(ChainedPitLayout.PIT_RADIUS + ChainedPitLayout.EDGE_RAGGED);

    private final TempleLayout layout = createLayout();

    private static TempleLayout createLayout() {
        int radius = (int) Math.ceil(ChainedPitLayout.PIT_RADIUS);
        int back = ChainedPitLayout.COURTYARD_TO_Z;
        int platforms = (int) Math.ceil(ChainedPitLayout.ARENA_RADIUS);
        int skirt = (int) Math.ceil(MAX_SLOPE * 1.3);
        List<BlockPos> pedestals = Arrays.stream(ChainedPitLayout.SOCKETS)
                .map(socket -> new BlockPos(socket[0], 0, socket[1]))
                .toList();
        int half = ChainedPitLayout.GATE_HALF_WIDTH;
        TempleLayout.Gate gate = new TempleLayout.Gate(new BoundingBox(-half, ChainedPitLayout.RIM_Y, ChainedPitLayout.GATE_Z,
                half, ChainedPitLayout.RIM_Y + ChainedPitLayout.GATE_HEIGHT - 1, ChainedPitLayout.GATE_Z),
                // The raised drawbridge fills the gateway.
                Blocks.DARK_OAK_PLANKS.defaultBlockState());
        List<BoundingBox> restore = List.of(
                new BoundingBox(-platforms, ChainedPitLayout.PLATFORM_BOTTOM, -platforms, platforms, ChainedPitLayout.RIM_Y + 1, platforms),
                new BoundingBox(-half, ChainedPitLayout.PLATFORM_BOTTOM, platforms + 1, half, ChainedPitLayout.RIM_Y + 1,
                        ChainedPitLayout.GATE_Z - 1));
        return new TempleLayout(
                new BoundingBox(-REACH - skirt, DEPTH, -REACH - skirt, REACH + skirt, TOP, back + skirt),
                new BoundingBox(-radius, ARENA_BOTTOM, -radius, radius, ARENA_TOP, radius),
                BlockPos.ZERO,
                pedestals,
                List.of(gate),
                restore,
                List.of(new BoundingBox(-REACH, -64, -REACH, REACH, ChainedPitShape.CLEAR_TOP, back)),
                new BlockPos(0, ChainedPitLayout.RIM_Y, ChainedPitLayout.EXIT_Z));
    }

    @Override
    public TempleLayout layout() {
        return layout;
    }

    @Override
    public BoundingBox treeClearance() {
        return layout.protect().get(0);
    }

    @Override
    public void build(TempleCanvas canvas) {
        int half = ChainedPitLayout.COURTYARD_HALF_WIDTH;
        Footprint pit = (x, z) -> Math.hypot(x, z) - ChainedPitLayout.pitEdge(x, z);
        Footprint buildings = Footprint.box(-10, ChainedPitLayout.GATE_Z - 1, 10, ChainedPitLayout.COURTYARD_FROM_Z - 1)
                .or(Footprint.box(-half, ChainedPitLayout.COURTYARD_FROM_Z, half, ChainedPitLayout.COURTYARD_TO_Z));
        TempleBlend blend = new TempleBlend(canvas, pit.or(buildings), TempleBlend.Edge.level(ChainedPitLayout.RIM_Y),
                BlendStyle.of(List.of(state(ModBlocks.MOSSY_TIDESTONE.get()), state(ModBlocks.COBBLED_TIDESTONE.get()),
                                        state(ModBlocks.CORRUPTED_STONE.get())),
                                List.of(state(ModBlocks.COBBLED_TIDESTONE.get()), state(ModBlocks.MOSSY_TIDESTONE.get()),
                                        state(ModBlocks.TIDESTONE_BRICK_SLAB.get())))
                        .slope(SLOPE, MAX_SLOPE, 3)
                        .growth(List.of(state(ModBlocks.MIST_FERN.get()), state(Blocks.DEAD_BUSH), state(Blocks.SHORT_GRASS)),
                                state(ModBlocks.CORRUPTED_LOG.get()), 0.14F))
                .open(Footprint.box(-3, ChainedPitLayout.COURTYARD_TO_Z, 3, ChainedPitLayout.COURTYARD_TO_Z + MAX_SLOPE));
        blend.apply();
        new ChainedPitTerrain(canvas).apply();
        canvas.columns((x, z) -> {
            boolean building = buildings.distance(x, z) <= 0.0;
            if (!building && Math.hypot(x, z) > REACH + 4) {
                return;
            }
            if (building) {
                blend.clearAbove(x, z, ChainedPitLayout.RIM_Y);
            }
            for (int y = Math.max(LOWEST_BUILT, canvas.minY()); y <= Math.min(ChainedPitShape.CLEAR_TOP, canvas.maxY()); y++) {
                BlockState state = ChainedPitShape.stateAt(x, y, z);
                if (state != null) {
                    canvas.set(x, y, z, state);
                }
            }
            // The forecourt stands on piers down into the land, arches of open air between them.
            if (building && z >= ChainedPitLayout.COURTYARD_FROM_Z && ChainedPitShape.forecourtPier(x, z)) {
                blend.foundation(x, z, ChainedPitLayout.RIM_Y - 8, FOUNDATION, state(ModBlocks.TIDESTONE_BRICKS.get()));
            }
        });
        for (BlockPos pedestal : layout.pedestals()) {
            canvas.set(pedestal.getX(), pedestal.getY(), pedestal.getZ(), ModWardens.SEAL_PEDESTAL.get().defaultBlockState());
        }
    }

    private static BlockState state(Block block) {
        return block.defaultBlockState();
    }

    /** The land at the edge lies level with the middle height of the ground round the pit. */
    @Override
    public int originY(HeightContext context) {
        int[] heights = new int[SURFACE_SAMPLES];
        double reach = REACH + 4;
        for (int i = 0; i < SURFACE_SAMPLES; i++) {
            double angle = i * Math.PI * 2.0 / SURFACE_SAMPLES;
            heights[i] = context.surface(context.spot().x() + (int) Math.round(Math.cos(angle) * reach),
                    context.spot().z() + (int) Math.round(Math.sin(angle) * reach));
        }
        Arrays.sort(heights);
        return heights[SURFACE_SAMPLES / 2] - ChainedPitLayout.RIM_Y;
    }

    @Override
    public boolean inArena(Vec3 local) {
        return ChainedPitLayout.insideArena(local.x, local.y, local.z, -ARENA_BOTTOM, ARENA_TOP);
    }
}
