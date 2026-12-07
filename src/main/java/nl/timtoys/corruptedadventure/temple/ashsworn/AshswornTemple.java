package nl.timtoys.corruptedadventure.temple.ashsworn;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.registry.ModWardens;
import nl.timtoys.corruptedadventure.temple.HeightContext;
import nl.timtoys.corruptedadventure.temple.SiteSpot;
import nl.timtoys.corruptedadventure.temple.SpotContext;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;
import nl.timtoys.corruptedadventure.temple.TempleDesign;
import nl.timtoys.corruptedadventure.temple.TempleLayout;
import nl.timtoys.corruptedadventure.worldgen.densityfunction.IslandField;

import java.util.Arrays;
import java.util.List;

import static nl.timtoys.corruptedadventure.temple.ashsworn.AshswornArenaPlan.*;

/**
 * The Temple of the Broken Spring: {@link AshswornTempleShape} in the frame of the shared temple code (local x = u,
 * z = −w, y = the plan's y − 1), on the rim of a horseshoe gorge ({@link AshswornGorge}).
 */
public final class AshswornTemple implements TempleDesign {
    private static final int HALF_X = (int) Math.ceil(WALL_OUTER) + AshswornSurroundings.SKIRT;
    private static final int LOWEST = -48;
    private static final int PLINTH_DEPTH = 6;
    /** The window round the floor in which the surroundings look for ground. */
    private static final int GROUND_ABOVE = 24;
    private static final int GROUND_BELOW = 14;
    private static final int INNER = (int) RADIUS;

    private final TempleLayout layout = new TempleLayout(
            new BoundingBox(-HALF_X, LOWEST, -Math.max(BASIN_END + 1, HALF_X), HALF_X, CANOPY_HEIGHT - 1,
                    -COURT_END + AshswornSurroundings.ROAD),
            new BoundingBox(-INNER, -1, -INNER, INNER, CLEAR_HEIGHT - 1, INNER),
            BlockPos.ZERO,
            pedestals().stream().map(p -> local(p.u(), 1, p.w())).toList(),
            List.of(new TempleLayout.Gate(
                    new BoundingBox(-MAIN_GATE_HALF, 0, GATE_NEAR, MAIN_GATE_HALF, MAIN_GATE_HEIGHT - 1, GATE_FAR),
                    Blocks.WAXED_EXPOSED_COPPER_GRATE.defaultBlockState())),
            // The floor with the air above it, the water gate and the basin it empties.
            List.of(new BoundingBox(-INNER, -2, -INNER, INNER, 10, INNER),
                    new BoundingBox(-WATER_GATE_HALF, -1, -GATE_FAR, WATER_GATE_HALF, WATER_GATE_HEIGHT - 1, -GATE_NEAR),
                    new BoundingBox(-(BASIN_HALF - 1), 0, -(BASIN_END - 1), BASIN_HALF - 1, BASIN_LEVEL - 1, -(GATE_FAR + 1))),
            List.of(),
            new BlockPos(0, 0, -COURT_END - 4));

    /** A position of the plan (u, y, w) in the temple's local coordinates. */
    public static BlockPos local(int u, int y, int w) {
        return new BlockPos(u, y - 1, -w);
    }

    @Override
    public TempleLayout layout() {
        return layout;
    }

    @Override
    public SiteSpot locate(SpotContext context) {
        IslandField field = context.islands();
        if (field != null) {
            int[] at = context.onBoundary(context.random().nextDouble() * Math.PI * 2.0, 0.0);
            AshswornGorge.Site site = AshswornGorge.near(field, at[0], at[1]);
            if (site != null) {
                return new SiteSpot(site.x(), site.z(), site.toGorge().getOpposite());
            }
        }
        return context.defaultSpot();
    }

    /** The rim's level: the middle of the ground round the arena, so a pool or a rock does not set it. */
    @Override
    public int originY(HeightContext context) {
        SiteSpot spot = context.spot();
        Direction front = spot.facing();
        Direction side = front.getClockWise();
        int[][] offsets = {{0, 0}, {20, 0}, {36, 0}, {0, 20}, {0, -20}, {20, 16}, {20, -16}};
        int[] heights = new int[offsets.length];
        for (int i = 0; i < offsets.length; i++) {
            int f = offsets[i][0];
            int s = offsets[i][1];
            heights[i] = context.surface(spot.x() + front.getStepX() * f + side.getStepX() * s,
                    spot.z() + front.getStepZ() * f + side.getStepZ() * s);
        }
        Arrays.sort(heights);
        return heights[heights.length / 2];
    }

    @Override
    public boolean inArena(Vec3 local) {
        return local.x * local.x + local.z * local.z <= (RADIUS + 0.2) * (RADIUS + 0.2)
                && local.y >= -1.0 && local.y <= CLEAR_HEIGHT;
    }

    private static boolean isGround(BlockState state) {
        return state.blocksMotion() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES);
    }

    @Override
    public void build(TempleCanvas canvas) {
        AshswornTempleShape shape = new AshswornTempleShape(new AshswornTempleShape.Sink() {
            @Override
            public void set(int u, int y, int w, BlockState state) {
                // Air over air is skipped: most of the cleared space is empty already.
                if (!state.isAir() || !canvas.get(u, y - 1, -w).isAir()) {
                    canvas.set(u, y - 1, -w, state);
                }
            }

            @Override
            public int ground(int u, int w) {
                for (int y = GROUND_ABOVE; y >= -GROUND_BELOW; y--) {
                    if (isGround(canvas.get(u, y, -w))) {
                        // Local y of the free block, in the plan's frame.
                        return y + 2;
                    }
                }
                return NO_GROUND;
            }

            @Override
            public void support(int u, int fromY, int w, BlockState state) {
                // The terrain is there already: asking the generator for each column's height stalls the server.
                // Over the gorge a solid skirt becomes a black wall: below the plinth only buttresses go on down.
                int lowest = Math.floorMod(u, 7) < 3 && Math.floorMod(w, 7) < 3 ? LOWEST : fromY - PLINTH_DEPTH;
                int solid = 0;
                for (int y = fromY - 1; y >= lowest && solid < 2; y--) {
                    if (isGround(canvas.get(u, y, -w))) {
                        solid++;
                    } else {
                        solid = 0;
                        canvas.set(u, y, -w, state);
                    }
                }
            }
        }, canvas.seed());
        canvas.columns((x, z) -> shape.column(x, -z));
        for (BlockPos pedestal : layout.pedestals()) {
            canvas.set(pedestal.getX(), pedestal.getY(), pedestal.getZ(), ModWardens.SEAL_PEDESTAL.get().defaultBlockState());
        }
    }
}
