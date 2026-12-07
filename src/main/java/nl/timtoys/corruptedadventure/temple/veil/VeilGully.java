package nl.timtoys.corruptedadventure.temple.veil;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import nl.timtoys.corruptedadventure.registry.ModBlocks;
import nl.timtoys.corruptedadventure.temple.blend.Footprint;

import static nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout.*;

/**
 * The floor of the dry gully the Veil Cloister lies half sunk in, an old river bed of uneven width, and the earth that
 * has slid against its walls. The banks from the bed up to the land are {@code TempleBlend}'s. Pure functions of the
 * local column.
 */
public final class VeilGully {
    /** The bed reaches about this far round the building. */
    private static final int BED_X = WALL + 7;
    private static final int BED_Z = WALL + 11;
    /** Past its ends the bed climbs out over a much longer way than its banks do. */
    private static final double END_STRETCH = 0.55;

    private VeilGully() {
    }

    /** The bed: its width wanders along the gully, each bank on its own. */
    public static Footprint bed() {
        return (x, z) -> {
            int side = x < 0 ? 0 : 1;
            double width = BED_X + (smooth(z, side * 97, 17) - 0.5) * 11.0 + (smooth(z, side * 31, 6) - 0.5) * 3.0;
            double end = BED_Z + (smooth(x, 211, 11) - 0.5) * 12.0;
            return Math.hypot(Math.max(0.0, Math.abs(x) - width), Math.max(0.0, Math.abs(z) - end) * END_STRETCH);
        };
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
