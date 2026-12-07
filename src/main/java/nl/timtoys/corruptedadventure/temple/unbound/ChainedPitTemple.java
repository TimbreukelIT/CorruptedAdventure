package nl.timtoys.corruptedadventure.temple.unbound;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.registry.ModWardens;
import nl.timtoys.corruptedadventure.temple.HeightContext;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;
import nl.timtoys.corruptedadventure.temple.TempleDesign;
import nl.timtoys.corruptedadventure.temple.TempleLayout;

import java.util.Arrays;
import java.util.List;

/**
 * The Chained Pit, the temple of The Unbound Warden on boundary 4-5 (the broken reach): platforms on chains over a pit
 * it cuts down to the void. Plan in {@link ChainedPitLayout}, blocks in {@link ChainedPitShape}.
 */
public final class ChainedPitTemple implements TempleDesign {
    /** Far enough down to reach the bottom of any world: the pit ends in the void. */
    private static final int DEPTH = -400;
    private static final int ARENA_BOTTOM = -18;
    private static final int ARENA_TOP = 24;
    private static final int SURFACE_SAMPLES = 16;
    private static final int SAMPLE_RADIUS = 34;

    private final TempleLayout layout = createLayout();

    private static TempleLayout createLayout() {
        int radius = (int) Math.ceil(ChainedPitLayout.PIT_RADIUS);
        int rim = (int) ChainedPitLayout.RIM_RADIUS + 1;
        int back = ChainedPitLayout.COURTYARD_TO_Z;
        int platforms = ChainedPitLayout.SOCKET_DISTANCE + 5;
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
                new BoundingBox(-rim, DEPTH, -rim, rim, ChainedPitShape.CLEAR_TOP, back),
                new BoundingBox(-radius, ARENA_BOTTOM, -radius, radius, ARENA_TOP, radius),
                BlockPos.ZERO,
                pedestals,
                List.of(gate),
                restore,
                List.of(new BoundingBox(-rim, -64, -rim, rim, ChainedPitShape.CLEAR_TOP, back)),
                new BlockPos(0, ChainedPitLayout.RIM_Y, ChainedPitLayout.EXIT_Z));
    }

    @Override
    public TempleLayout layout() {
        return layout;
    }

    @Override
    public void build(TempleCanvas canvas) {
        canvas.columns((x, z) -> {
            for (int y = canvas.minY(); y <= canvas.maxY(); y++) {
                BlockState state = ChainedPitShape.stateAt(x, y, z);
                if (state != null) {
                    canvas.set(x, y, z, state);
                }
            }
        });
        for (BlockPos pedestal : layout.pedestals()) {
            canvas.set(pedestal.getX(), pedestal.getY(), pedestal.getZ(), ModWardens.SEAL_PEDESTAL.get().defaultBlockState());
        }
    }

    /** The walkway lies level with the middle height of the ground round the pit. */
    @Override
    public int originY(HeightContext context) {
        int[] heights = new int[SURFACE_SAMPLES];
        for (int i = 0; i < SURFACE_SAMPLES; i++) {
            double angle = i * Math.PI * 2.0 / SURFACE_SAMPLES;
            heights[i] = context.surface(context.spot().x() + (int) Math.round(Math.cos(angle) * SAMPLE_RADIUS),
                    context.spot().z() + (int) Math.round(Math.sin(angle) * SAMPLE_RADIUS));
        }
        Arrays.sort(heights);
        return heights[SURFACE_SAMPLES / 2] - ChainedPitLayout.RIM_Y;
    }

    @Override
    public boolean inArena(Vec3 local) {
        return ChainedPitLayout.insideArena(local.x, local.y, local.z, -ARENA_BOTTOM, ARENA_TOP);
    }
}
