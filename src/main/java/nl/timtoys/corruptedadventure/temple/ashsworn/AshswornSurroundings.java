package nl.timtoys.corruptedadventure.temple.ashsworn;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.VineBlock;
import net.minecraft.world.level.block.state.BlockState;
import nl.timtoys.corruptedadventure.registry.ModBlocks;

import static nl.timtoys.corruptedadventure.temple.ashsworn.AshswornArenaPlan.*;

/**
 * What ties the Temple of the Broken Spring to its land: rock that rises out of the ground against the outer wall, the
 * buttresses that run down into it, basalt, ash and glowing tongues on the side of ring 3, moss and growth on the side
 * of the gorge, and the worn road that comes up out of the landscape. Only adds to the terrain; over the gorge, where
 * there is no ground to stand on, it adds nothing.
 */
final class AshswornSurroundings {
    /** How far beyond the outer wall the rock reaches. */
    static final int SKIRT = 11;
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
        double out = Math.max(0.0, d - WALL_OUTER);
        if (w < 0 && d > WALL_OUTER && Math.abs(u) > COURT_HALF && w < -(int) PODIUM_OUTER) {
            // The rock also banks up against the sides of the forecourt.
            out = Math.min(out, Math.abs(u) - COURT_HALF + 3.0);
        }
        if (d <= WALL_OUTER || out > SKIRT || w > 0 && Math.abs(u) <= BASIN_HALF + 1) {
            return;
        }
        int ground = sink.ground(u, w);
        if (ground == AshswornTempleShape.Sink.NO_GROUND) {
            return;
        }
        double fall = noise.collapse(u, w);
        double slope = 1.0 - out / SKIRT;
        // Broad hummocks, then columns of 2 x 2 as basalt breaks.
        double base = 2.0 + 9.0 * noise.smooth(u, w, 9.0, 72) + 4.0 * fall;
        int top = (int) Math.round(Math.pow(slope, 1.5) * base
                + 2.5 * (noise.roll(Math.floorDiv(u, 2), 73, Math.floorDiv(w, 2)) - 0.5));
        double pier = Math.abs(Math.IEEEremainder(Math.atan2(w, u) - Math.PI / 16.0, Math.PI / 8.0));
        boolean buttress = pier > Math.PI / 16.0 - 1.4 / d && fall < 0.3;
        if (buttress) {
            top = Math.max(top, (int) Math.round(13.0 - 1.8 * (d - WALL_OUTER)));
        }
        boolean green = green(u, w, d);
        if (top < ground) {
            // Nothing stands out here: only the ground itself changes, thinning outwards.
            if (noise.chance(u, 74, w, slope * 0.9)) {
                sink.set(u, ground - 1, w, green ? moss(u, ground - 1, w) : scorched(u, ground - 1, w));
            }
            return;
        }
        int foot = Math.min(ground, 0) - 1;
        for (int y = foot; y <= top; y++) {
            sink.set(u, y, w, buttress && y > top - 6 ? dressed(u, y, w, green) : rock(u, y, w, green, y == top));
        }
        sink.support(u, foot - 1, w, of(Blocks.BLACKSTONE));
        onTop(u, top + 1, w, green);
        // Vines hang down the wall's face, below the arches.
        if (green && d <= WALL_OUTER + 1.0 && fall <= 0.0 && noise.chance(u, 85, w, 0.45)) {
            int from = 6 + (int) (noise.roll(u, 86, w) * 7.0);
            for (int y = from; y > top + 1; y--) {
                sink.set(u, y, w, vine(u, w));
            }
        }
    }

    /** Moss and water have the side of the gorge, ash and fire the side of ring 3; they interleave in between. */
    boolean green(int u, int w, double d) {
        return w / Math.max(d, 1.0) + (noise.smooth(u, w, 5.0, 75) - 0.5) * 0.9 > 0.1;
    }

    private BlockState rock(int u, int y, int w, boolean green, boolean surface) {
        if (green) {
            return surface || noise.smooth(u + y, w - y, 3.0, 76) > 0.55 ? moss(u, y, w)
                    : of(noise.chance(u, y, w, 0.5) ? Blocks.TUFF : Blocks.BASALT);
        }
        // Tongues of fire that creep up towards the wall.
        double d = Math.hypot(u, w);
        double along = Math.atan2(w, u) * WALL_OUTER + 2.5 * Math.sin(d * 0.55) + Math.sin(d * 1.4);
        if (surface && Math.abs(Math.IEEEremainder(along, 15.0)) < 0.9) {
            return of(Blocks.MAGMA_BLOCK);
        }
        return scorched(u, y, w);
    }

    private BlockState scorched(int u, int y, int w) {
        double roll = noise.roll(u, y, w);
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

    private void onTop(int u, int y, int w, boolean green) {
        double roll = noise.roll(u, 79, w);
        if (!green) {
            if (roll < 0.35) {
                sink.set(u, y, w, ModBlocks.ASH_LAYER.get().defaultBlockState());
            }
        } else if (roll < 0.22) {
            sink.set(u, y, w, ModBlocks.VERDANT_FERN.get().defaultBlockState());
        } else if (roll < 0.34) {
            sink.set(u, y, w, leaves());
        } else if (roll < 0.55) {
            sink.set(u, y, w, of(Blocks.MOSS_CARPET));
        }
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
