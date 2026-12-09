package nl.timtoys.corruptedadventure.temple.ashsworn;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.Vec3;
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
import nl.timtoys.corruptedadventure.worldgen.densityfunction.IslandField;

import java.util.Arrays;
import java.util.List;

import static nl.timtoys.corruptedadventure.temple.ashsworn.AshswornArenaPlan.*;

/**
 * The Temple of the Broken Spring: {@link AshswornTempleShape} in the frame of the shared temple code (local x = u,
 * z = −w, y = the plan's y − 1), on the rim of a horseshoe gorge ({@link AshswornGorge}).
 */
public final class AshswornTemple implements TempleDesign {
    /** The temple itself: protected, and no tree grows into it. */
    private static final int CORE_X = (int) Math.ceil(WALL_OUTER);
    /** Width of the slope to the land: where level, and at most. */
    private static final int SLOPE = 12;
    private static final int SLOPE_MAX = 18;
    /** The slope's rubble thins out to a third beyond it. */
    private static final int HALF_X = CORE_X + SLOPE_MAX * 4 / 3 + 1;
    private static final int LOWEST = -48;
    private static final int PLINTH_DEPTH = 6;
    /** Ground further below the floor than this does not count for the surroundings. */
    private static final int GROUND_BELOW = 14;
    private static final int INNER = (int) RADIUS;
    /** The generator reaches this high, to take away a hill that would hang over the temple. */
    private static final int SKY = 64;

    private final TempleLayout layout = new TempleLayout(
            new BoundingBox(-HALF_X, LOWEST, -HALF_X, HALF_X, SKY,
                    Math.max(HALF_X, -COURT_END + AshswornSurroundings.ROAD)),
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
            List.of(core()),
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

    private static BoundingBox core() {
        return new BoundingBox(-CORE_X, LOWEST, -(BASIN_END + 1), CORE_X, CANOPY_HEIGHT - 1, -COURT_END);
    }

    @Override
    public BoundingBox treeClearance() {
        return core();
    }

    /** The shared slope from the land up to the temple: burnt on the side of ring 3, overgrown towards the gorge. */
    private static void blend(TempleCanvas canvas) {
        AshswornNoise noise = new AshswornNoise(canvas.seed());
        Footprint built = Footprint.circle(0, 0, WALL_OUTER)
                .or(Footprint.box(-COURT_HALF, 0, COURT_HALF, -COURT_END))
                .or(Footprint.box(-(BASIN_HALF + 1), -(BASIN_END + 1), BASIN_HALF + 1, 0))
                .or(Footprint.circle(SPRING_U, -SPRING_W, 5.2))
                .or(Footprint.circle(-SPRING_U, -SPRING_W, 5.2));
        Footprint road = Footprint.box(-6, -COURT_END, 6, -COURT_END + AshswornSurroundings.ROAD);
        // The land heaves a little against the walls (higher makes stairs of its own layers); level by the gate and
        // the springs, rising gently away from them.
        TempleBlend.Edge edge = (x, z) -> {
            double rise = Math.max(0.0, noise.smooth(x, -z, 12.0, 72) * 7.0 - 2.5) + 2.0 * noise.collapse(x, -z);
            double away = z > 0 ? Math.clamp((Math.abs(x) + SPRING_U - 7) / 12.0, 0.0, 1.0) : 1.0;
            return (int) Math.round(rise * away);
        };
        for (boolean green : new boolean[]{false, true}) {
            // Each side only takes its own columns: the other counts as built.
            Footprint side = (x, z) -> noise.green(x, -z) == green ? built.distance(x, z) : 0.0;
            new TempleBlend(canvas, side, edge, green ? overgrownStyle() : burntStyle()).open(road).apply();
        }
        TempleBlend over = new TempleBlend(canvas, built, edge, burntStyle());
        canvas.columns((x, z) -> {
            if (built.distance(x, z) <= 0.0) {
                over.clearAbove(x, z, CANOPY_HEIGHT);
            }
        });
    }

    private static BlendStyle burntStyle() {
        return BlendStyle.of(states(ModBlocks.COLD_LAVA.get(), Blocks.BASALT, Blocks.BLACKSTONE, ModBlocks.COLD_LAVA_BRICKS.get()),
                        states(Blocks.BASALT, ModBlocks.COLD_LAVA.get(), Blocks.BLACKSTONE, ModBlocks.COLD_LAVA_BRICK_SLAB.get()))
                .slope(SLOPE, SLOPE_MAX, 3).limits(12, 3)
                .growth(states(Blocks.DEAD_BUSH, ModBlocks.ASH_LAYER.get()), Blocks.BASALT.defaultBlockState(), 0.08F);
    }

    private static BlendStyle overgrownStyle() {
        return BlendStyle.of(states(ModBlocks.MOSSY_TIDESTONE.get(), Blocks.MOSS_BLOCK, ModBlocks.COLD_LAVA_BRICKS.get()),
                        states(ModBlocks.MOSSY_TIDESTONE.get(), Blocks.MOSS_BLOCK, ModBlocks.MOSSY_TIDESTONE_SLAB.get()))
                .slope(SLOPE, SLOPE_MAX, 3).limits(12, 3)
                .growth(states(ModBlocks.VERDANT_FERN.get(), Blocks.MOSS_CARPET, Blocks.SHORT_GRASS), null, 0.22F);
    }

    private static List<BlockState> states(Block... blocks) {
        return Arrays.stream(blocks).map(Block::defaultBlockState).toList();
    }

    @Override
    public void build(TempleCanvas canvas) {
        // First the land, then the temple and its own touches on it.
        blend(canvas);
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
                int ground = canvas.ground(u, -w);
                // Far below is the gorge: nothing to stand on. The plan's y is the local y + 1.
                return ground < -GROUND_BELOW ? NO_GROUND : ground + 1;
            }

            @Override
            public void support(int u, int fromY, int w, BlockState state) {
                // The terrain is there already: asking the generator for each column's height stalls the server.
                // Over the gorge a solid skirt becomes a black wall: below the plinth only buttresses go on down.
                int lowest = Math.floorMod(u, 7) < 3 && Math.floorMod(w, 7) < 3 ? LOWEST : fromY - PLINTH_DEPTH;
                int solid = 0;
                for (int y = fromY - 1; y >= lowest && solid < 2; y--) {
                    if (TempleCanvas.isGround(canvas.get(u, y, -w))) {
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
