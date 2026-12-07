package nl.timtoys.corruptedadventure.temple.ashsworn;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import nl.timtoys.corruptedadventure.registry.ModBlocks;

import static nl.timtoys.corruptedadventure.temple.ashsworn.AshswornArenaPlan.*;

/**
 * The temple's own touches on the land that the shared blend has shaped round it: the buttresses that run down into
 * the slope, glowing tongues and scorched stone on the side of ring 3, moss, leaves and vines on the side of the gorge,
 * and the worn road that comes up out of the landscape. Over the gorge, where there is no ground, it adds nothing.
 */
final class AshswornSurroundings {
    /** How far beyond the outer wall these touches reach. */
    static final int REACH = 11;
    /** How far beyond the outer wall a buttress runs out. */
    private static final double BUTTRESS_RUN = 7.0;
    /** Where tongues of rock run out from the walls (degrees in the plan) and how far beyond them. */
    private static final double[][] SPURS = {{6.0, 24.0}, {48.0, 14.0}, {147.0, 19.0}, {212.0, 23.0}, {338.0, 17.0}};
    /** Length of the road before the forecourt. */
    static final int ROAD = 26;

    private final AshswornTempleShape.Sink sink;
    private final AshswornNoise noise;

    AshswornSurroundings(AshswornTempleShape.Sink sink, AshswornNoise noise) {
        this.sink = sink;
        this.noise = noise;
    }

    void column(int u, int w) {
        if (w < COURT_END) {
            road(u, w);
            return;
        }
        double d = Math.hypot(u, w);
        if (d <= WALL_OUTER || w > 0 && Math.abs(u) <= BASIN_HALF + 1) {
            return;
        }
        int heap = Math.max(spur(u, w, d), debris(u, w, d));
        if (heap > 0) {
            outcrop(u, w, heap);
            return;
        }
        if (d > WALL_OUTER + REACH) {
            return;
        }
        int ground = sink.ground(u, w);
        if (ground == AshswornTempleShape.Sink.NO_GROUND) {
            return;
        }
        double fall = noise.collapse(u, w);
        boolean green = noise.green(u, w);
        double pier = Math.abs(Math.IEEEremainder(Math.atan2(w, u) - Math.PI / 16.0, Math.PI / 8.0));
        boolean buttress = pier > Math.PI / 16.0 - 1.4 / d && fall < 0.3 && d <= WALL_OUTER + BUTTRESS_RUN;
        int top = ground;
        if (buttress && (int) Math.round(13.0 - 1.8 * (d - WALL_OUTER)) >= ground) {
            top = (int) Math.round(13.0 - 1.8 * (d - WALL_OUTER)) + 1;
            int foot = Math.min(ground, 0) - 1;
            for (int y = foot; y < top; y++) {
                sink.set(u, y, w, dressed(u, y, w, green));
            }
            sink.support(u, foot - 1, w, of(Blocks.BLACKSTONE));
        } else if (noise.chance(u, 74, w, 0.75 * (1.0 - (d - WALL_OUTER) / REACH))) {
            sink.set(u, ground - 1, w, green ? moss(u, ground - 1, w) : scorched(u, w, d));
        }
        // Vines hang down the wall's face, below the arches.
        if (green && d <= WALL_OUTER + 1.0 && fall <= 0.0 && noise.chance(u, 85, w, 0.45)) {
            int from = 6 + (int) (noise.roll(u, 86, w) * 7.0);
            for (int y = from; y >= top; y--) {
                sink.set(u, y, w, vine(u, w));
            }
        } else if (green && noise.chance(u, 79, w, 0.1)) {
            sink.set(u, top, w, leaves());
        }
    }

    /** Height above the ground of the rock spur through this column, 0 outside them. */
    private int spur(int u, int w, double d) {
        int best = 0;
        for (double[] spur : SPURS) {
            double angle = Math.toRadians(spur[0]);
            double along = u * Math.cos(angle) + w * Math.sin(angle) - WALL_OUTER;
            if (along < -4.0 || along > spur[1]) {
                continue;
            }
            double across = Math.abs(w * Math.cos(angle) - u * Math.sin(angle) + 3.0 * Math.sin(along * 0.28 + spur[0]));
            double left = 1.0 - Math.max(0.0, along) / spur[1];
            double half = 1.0 + 4.5 * left + 2.0 * (noise.smooth(u, w, 4.0, 89) - 0.5);
            if (across < half) {
                double ridge = (1.0 + 10.0 * left * left) * (1.0 - 0.5 * across / half);
                best = Math.max(best, (int) Math.round(ridge
                        + 3.0 * (noise.roll(Math.floorDiv(u, 2), 90, Math.floorDiv(w, 2)) - 0.5)));
            }
        }
        return best;
    }

    /** Fans of fallen stone below the breaches, thinning outwards. */
    private int debris(int u, int w, double d) {
        double fall = noise.collapse(u, w);
        double out = (d - WALL_OUTER) / 20.0;
        if (fall <= 0.0 || out >= 1.0 || !noise.chance(u, 91, w, fall * (1.0 - out) * 0.8)) {
            return 0;
        }
        return 1 + (int) (noise.smooth(u, w, 3.0, 92) * 5.0 * (1.0 - out));
    }

    /** Rock (or fallen masonry) standing {@code height} above the ground of a column. */
    private void outcrop(int u, int w, int height) {
        int ground = sink.ground(u, w);
        if (ground == AshswornTempleShape.Sink.NO_GROUND) {
            return;
        }
        boolean green = noise.green(u, w);
        int top = ground + height;
        for (int y = ground - 1; y < top; y++) {
            BlockState state;
            if (green) {
                state = y == top - 1 || noise.smooth(u + y, w - y, 3.0, 93) > 0.55 ? moss(u, y, w)
                        : of(noise.chance(u, y, w, 0.5) ? Blocks.TUFF : Blocks.BASALT);
            } else {
                state = y == top - 1 ? scorched(u, w, Math.hypot(u, w))
                        : of(noise.chance(u, y, w, 0.65) ? Blocks.BASALT : Blocks.BLACKSTONE);
            }
            sink.set(u, y, w, state);
        }
        if (noise.chance(u, 94, w, 0.25)) {
            sink.set(u, top, w, green ? leaves() : ModBlocks.ASH_LAYER.get().defaultBlockState());
        }
    }

    /** Burnt stone, with tongues of fire that creep up towards the wall. */
    private BlockState scorched(int u, int w, double d) {
        double along = Math.atan2(w, u) * WALL_OUTER + 2.5 * Math.sin(d * 0.55) + Math.sin(d * 1.4);
        if (Math.abs(Math.IEEEremainder(along, 15.0)) < 0.9) {
            return of(Blocks.MAGMA_BLOCK);
        }
        double roll = noise.roll(u, 76, w);
        return roll < 0.45 ? of(Blocks.BASALT) : roll < 0.7 ? of(Blocks.BLACKSTONE)
                : roll < 0.85 ? of(Blocks.SMOOTH_BASALT) : ModBlocks.COLD_LAVA.get().defaultBlockState();
    }

    private BlockState moss(int u, int y, int w) {
        return noise.chance(u, y + 5, w, 0.6) ? of(Blocks.MOSS_BLOCK) : ModBlocks.MOSSY_TIDESTONE.get().defaultBlockState();
    }

    private BlockState dressed(int u, int y, int w, boolean green) {
        if (green && noise.smooth(u + y, w, 3.0, 77) > 0.5) {
            return ModBlocks.MOSSY_TIDESTONE.get().defaultBlockState();
        }
        return noise.chance(u, y, w, 0.7) ? ModBlocks.COLD_LAVA_BRICKS.get().defaultBlockState()
                : of(Blocks.POLISHED_BASALT);
    }

    static BlockState leaves() {
        return ModBlocks.VERDANT_LEAVES.get().defaultBlockState().setValue(LeavesBlock.PERSISTENT, true);
    }

    /** A vine on the face of the wall that lies towards the middle of the temple. */
    static BlockState vine(int u, int w) {
        Direction wall = Math.abs(u) > Math.abs(w) ? (u > 0 ? Direction.WEST : Direction.EAST)
                : (w > 0 ? Direction.SOUTH : Direction.NORTH);
        return Blocks.VINE.defaultBlockState().setValue(VineBlock.getPropertyForFace(wall), true);
    }

    /** The old road: paving at the court, broken to loose stones further out, climbing at most a step in two. */
    private void road(int u, int w) {
        int far = COURT_END - w;
        double middle = 3.0 * Math.sin(far * 0.17);
        double off = Math.abs(u - middle);
        if (far > ROAD || off > 3.5) {
            return;
        }
        int ground = sink.ground(u, w);
        if (ground == AshswornTempleShape.Sink.NO_GROUND) {
            return;
        }
        int rise = far / 2;
        int y = Math.max(-rise, Math.min(rise, ground - 1));
        double keep = 1.15 - (double) far / ROAD - (off > 2.5 ? 0.35 : 0.0);
        if (!noise.chance(u, 81, w, keep) && y == ground - 1) {
            return;
        }
        sink.set(u, y, w, noise.chance(u, 82, w, keep)
                ? of(noise.chance(u, 83, w, 0.7) ? Blocks.POLISHED_BLACKSTONE_BRICKS : Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS)
                : of(noise.chance(u, 83, w, 0.5) ? Blocks.BLACKSTONE : Blocks.GRAVEL));
        sink.support(u, y - 1, w, of(Blocks.BLACKSTONE));
        for (int above = y + 1; above <= y + 5; above++) {
            sink.set(u, above, w, of(Blocks.AIR));
        }
        // Stumps of the old braziers along the way.
        if (far % 9 == 4 && off > 2.5) {
            sink.set(u, y + 1, w, of(Blocks.POLISHED_BASALT));
        }
    }

    private static BlockState of(net.minecraft.world.level.block.Block block) {
        return block.defaultBlockState();
    }
}
