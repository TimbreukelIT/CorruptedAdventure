package nl.timtoys.corruptedadventure.temple.veil;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import nl.timtoys.corruptedadventure.registry.ModBlocks;
import nl.timtoys.corruptedadventure.temple.blend.Footprint;

import static nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout.*;

/**
 * The floor of the dry gully the Veil Cloister lies half sunk in: an old river bed that winds in from far off, drops to
 * the temple, opens round it and climbs out again, and the earth that has slid against the walls. The banks from the bed
 * up to the land are {@code TempleBlend}'s. Pure functions of the local column.
 */
public final class VeilGully {
    /** The flat bed ends here and the way up begins. */
    private static final int FLAT = WALL + 10;
    private static final double RAMP = 0.3;
    /** Where the way up reaches the land. */
    private static final int END = FLAT + (int) (SUNK / RAMP);

    private VeilGully() {
    }

    /** The middle of the bed: straight past the temple, then winding. */
    private static double middle(int z) {
        double free = Math.clamp((Math.abs(z) - FLAT) / 16.0, 0.0, 1.0);
        return free * ((smooth(z, 501, 23) - 0.5) * 36.0 + (smooth(z, 77, 9) - 0.5) * 8.0);
    }

    /** The bed: wide and ragged round the temple, each bank on its own, narrow in the ravine beyond. */
    public static Footprint bed() {
        return (x, z) -> {
            double middle = middle(z);
            int side = x < middle ? 0 : 1;
            double open = WALL + 3 + (smooth(z, side * 97, 13) - 0.5) * 12.0 + (smooth(z, side * 31, 5) - 0.5) * 5.0;
            double narrow = 5.5 + (smooth(z, side * 53, 11) - 0.5) * 6.0;
            double pinch = Math.clamp((Math.abs(z) - WALL + 6) / 18.0, 0.0, 1.0);
            double width = open + (narrow - open) * pinch;
            return Math.hypot(Math.max(0.0, Math.abs(x - middle) - width), Math.max(0, Math.abs(z) - END));
        };
    }

    /** The path down the middle of the bed. */
    public static Footprint way() {
        return (x, z) -> Math.abs(x - middle(z)) - 3.0;
    }

    /** The height of the bed floor (first free y) at this distance along the gully. */
    public static int height(int z) {
        return (int) Math.clamp(Math.round((Math.abs(z) - FLAT) * RAMP), 0L, SUNK);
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

    /** The top block of the bed: pale gravel winding down the middle, cracked earth beside it. */
    public static BlockState floor(int x, int z) {
        int noise = VeilCloisterBlocks.noise(x, 3, z);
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
