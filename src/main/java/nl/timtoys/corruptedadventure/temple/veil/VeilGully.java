package nl.timtoys.corruptedadventure.temple.veil;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import nl.timtoys.corruptedadventure.registry.ModBlocks;

import static nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout.*;

/**
 * The dry gully the Veil Cloister lies half sunk in, and the earth that has slid against its walls: an old river bed of
 * uneven width, ragged banks that run out into the land, a long way down at both ends, and a bank slide that buries one
 * side of the building. Pure functions of the local column.
 */
public final class VeilGully {
    /** The bed reaches about this far round the building. */
    private static final int BED_X = WALL + 5;
    private static final int BED_Z = WALL + 11;
    /** The banks never rise further than this above the bed; beyond it the land is left alone. */
    public static final int MAX_RISE = 24;

    private VeilGully() {
    }

    /**
     * The local y above which the land is cleared in this column (0 on the bed itself), or a number above
     * {@link #MAX_RISE} where the gully does not reach.
     */
    public static int ceiling(int x, int z) {
        if (Math.abs(x) >= REACH_X || Math.abs(z) >= REACH_Z) {
            return MAX_RISE + 1;
        }
        int side = x < 0 ? 0 : 1;
        // The width of the bed and the steepness of each bank wander along the gully.
        double width = BED_X + (smooth(z, side * 97, 17) - 0.5) * 12.0 + (smooth(z, side * 31, 6) - 0.5) * 4.0;
        double slope = 0.55 + smooth(z + 40, side * 53, 13) * 1.2;
        double across = Math.max(0.0, Math.abs(x) - width);
        double end = BED_Z + (smooth(x, 211, 11) - 0.5) * 12.0;
        double along = Math.max(0.0, Math.abs(z) - end);
        double rise = Math.max(across * slope, along * (0.28 + smooth(x, z, 19) * 0.15));
        if (rise <= 0.0) {
            return 0;
        }
        // Lumps and gullies in the banks themselves.
        rise += (smooth(x, z, 5) - 0.5) * 3.5 + (smooth(x + 71, z - 13, 2) - 0.5) * 1.2;
        // Near the edge of its reach the cut opens up, so it never ends in a straight step.
        double edge = Math.max(Math.abs(x) - (REACH_X - 8), Math.abs(z) - (REACH_Z - 8));
        if (edge > 0.0) {
            rise += edge * 2.0;
        }
        return Math.max(0, (int) Math.round(rise));
    }

    /**
     * How high the slid earth and rubble stand against the building in this column (0 = none): deep on the -x bank,
     * where it all but swallows the wall, shallow drifts elsewhere, and nothing before the two gates.
     */
    public static int slide(int x, int z) {
        int out = Math.max(Math.abs(x), Math.abs(z)) - WALL;
        if (out <= 0 || out > 14 || Math.abs(z) > WALL && Math.abs(x) <= 8) {
            return 0;
        }
        double heap;
        if (x < -WALL) {
            heap = 6.0 + smooth(z, 5, 11) * 9.0 - out * 1.0;
        } else {
            heap = smooth(x, z, 9) * 8.0 - 2.0 - out * 0.7;
        }
        heap += (smooth(x, z, 3) - 0.5) * 3.0;
        // Taper off beside the gates.
        if (Math.abs(z) > WALL) {
            heap = Math.min(heap, (Math.abs(x) - 8) * 0.8);
        }
        // Never so high that someone could walk over the wall into the court.
        return Math.clamp(Math.round(heap), 0, ROOF - 3);
    }

    /** The block of a slide at height {@code y}, {@code top} its highest. */
    public static BlockState rubble(int x, int y, int z, int top) {
        int noise = VeilCloisterBlocks.noise(x, y, z);
        if (y == top - 1) {
            return noise < 45 ? ModBlocks.DEAD_GRASS_BLOCK.get().defaultBlockState()
                    : noise < 70 ? ModBlocks.WITHERED_DIRT.get().defaultBlockState()
                    : noise < 85 ? Blocks.COARSE_DIRT.defaultBlockState() : Blocks.COBBLESTONE.defaultBlockState();
        }
        if (noise < 30) {
            return Blocks.COARSE_DIRT.defaultBlockState();
        }
        return noise < 70 ? ModBlocks.WITHERED_DIRT.get().defaultBlockState()
                : noise < 85 ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.STONE.defaultBlockState();
    }

    /** The top block of the bed or of a bank at local height {@code ceiling}. */
    public static BlockState surface(int x, int z, int ceiling) {
        int noise = VeilCloisterBlocks.noise(x, 3, z);
        if (ceiling == 0) {
            // The old stream: pale gravel winding down the middle, cracked earth beside it.
            double stream = Math.abs(x - (smooth(z, 401, 14) - 0.5) * 22.0);
            if (stream < 3.0 + smooth(z, 77, 5) * 3.0) {
                return noise < 65 ? Blocks.GRAVEL.defaultBlockState()
                        : noise < 80 ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState();
            }
            if (smooth(x, z, 6) < 0.45) {
                return Blocks.COARSE_DIRT.defaultBlockState();
            }
            return noise < 80 ? ModBlocks.WITHERED_DIRT.get().defaultBlockState() : Blocks.PACKED_MUD.defaultBlockState();
        }
        // Rock shows in bands where the banks were cut deepest.
        if (smooth(x, z, 7) > 0.62 && ceiling % 7 < 4) {
            return noise < 70 ? Blocks.STONE.defaultBlockState() : Blocks.ANDESITE.defaultBlockState();
        }
        if (noise < 35) {
            return ModBlocks.DEAD_GRASS_BLOCK.get().defaultBlockState();
        }
        return noise < 75 ? ModBlocks.WITHERED_DIRT.get().defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState();
    }

    /** Smooth value noise 0-1 with cells of {@code size} blocks. */
    static double smooth(int x, int z, int size) {
        int cx = Math.floorDiv(x, size);
        int cz = Math.floorDiv(z, size);
        double fx = fade((x - cx * size) / (double) size);
        double fz = fade((z - cz * size) / (double) size);
        double a = lattice(cx, cz, size) * (1 - fx) + lattice(cx + 1, cz, size) * fx;
        double b = lattice(cx, cz + 1, size) * (1 - fx) + lattice(cx + 1, cz + 1, size) * fx;
        return a * (1 - fz) + b * fz;
    }

    private static double fade(double t) {
        return t * t * (3 - 2 * t);
    }

    private static double lattice(int x, int z, int size) {
        return VeilCloisterBlocks.noise(x, size * 131, z) / 99.0;
    }
}
