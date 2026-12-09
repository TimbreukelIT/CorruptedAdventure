package nl.timtoys.corruptedadventure.temple.veil;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import nl.timtoys.corruptedadventure.registry.ModBlocks;
import nl.timtoys.corruptedadventure.temple.blend.Footprint;
import org.jetbrains.annotations.Nullable;

import static nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout.*;

/**
 * What breaks the square of the cloister: chapels, an apse, a fallen wing and a tower stump of unequal size round the
 * walls, and the landslide that buries the back corner and runs over the wall into the upper gallery. Pure functions of
 * the local position.
 */
final class VeilOutworks {
    /** One part built against the wall: its ground plan, its height and whether a roof still sits on it. */
    private record Wing(int minX, int minZ, int maxX, int maxZ, int height, boolean roofed) {
        boolean covers(int x, int z) {
            return x >= minX && x <= maxX && z >= minZ && z <= maxZ;
        }
    }

    private static final Wing[] WINGS = {
            // The chapel of the lantern, still under its steep roof.
            new Wing(WALL + 1, -15, WALL + 9, -5, 12, true),
            // The long dormitory beside it, fallen to its lower courses.
            new Wing(WALL + 1, 3, WALL + 11, 19, 7, false),
            // A small roofless chapel on the other bank.
            new Wing(-WALL - 6, 5, -WALL - 1, 13, 10, false),
            // The apse behind, off the middle.
            new Wing(7, -WALL - 7, 17, -WALL - 1, 14, true),
            // The stump of a second tower beside the front gate.
            new Wing(13, WALL + 1, 20, WALL + 7, 15, false),
    };

    /** The middle of the landslide, beyond the back corner, and its height there. */
    private static final int SLIDE_X = -WALL - 6;
    private static final int SLIDE_Z = -WALL - 4;
    private static final int SLIDE_HEIGHT = 19;

    private VeilOutworks() {
    }

    /** The ground the wings and the landslide stand on. */
    static Footprint footprint() {
        Footprint all = Footprint.circle(SLIDE_X, SLIDE_Z, 14);
        for (Wing wing : WINGS) {
            all = all.or(Footprint.box(wing.minX(), wing.minZ(), wing.maxX(), wing.maxZ()));
        }
        return all;
    }

    /** The block of a wing outside the outer wall, or null where there is none. */
    @Nullable
    static BlockState wing(int x, int y, int z) {
        if (y < 0 || Math.max(Math.abs(x), Math.abs(z)) <= WALL) {
            return null;
        }
        for (Wing wing : WINGS) {
            if (!wing.covers(x, z)) {
                continue;
            }
            boolean alongX = wing.maxX() - wing.minX() >= wing.maxZ() - wing.minZ();
            // From the side walls to the ridge, across the short way.
            int across = alongX ? Math.min(z - wing.minZ(), wing.maxZ() - z) : Math.min(x - wing.minX(), wing.maxX() - x);
            boolean shell = x == wing.minX() || x == wing.maxX() || z == wing.minZ() || z == wing.maxZ();
            if (wing.roofed()) {
                int roof = wing.height() + across;
                if (y == roof || y == roof - 1 && across > 0) {
                    return VeilCloisterBlocks.noise(x, y, z) < 12 ? null : slate(x, y, z);
                }
                if (y < roof && shell) {
                    boolean window = across > 1 && across < 4 && y >= 4 && y <= 8;
                    return window ? Blocks.IRON_BARS.defaultBlockState() : VeilCloisterBlocks.masonry(x, y, z);
                }
                return y < roof ? Blocks.AIR.defaultBlockState() : null;
            }
            // Ragged: whole stretches gone, the rest standing at their own heights.
            int top = (int) Math.round(wing.height() * (0.3 + VeilGully.smooth(x + z, x - z, 5) * 0.9));
            if (shell) {
                return y < top ? VeilCloisterBlocks.masonry(x, y, z) : null;
            }
            int heap = (int) Math.round(VeilGully.smooth(x, z, 4) * Math.min(5, wing.height() / 2));
            if (y < heap) {
                return VeilGully.rubble(x, y, z, heap);
            }
            // What is left of the rafters.
            return y == top - 1 && Math.floorMod(alongX ? x : z, 4) == 0 && across < 3
                    ? ModBlocks.DEAD_LOG.get().defaultBlockState() : null;
        }
        return null;
    }

    /**
     * How high the landslide stands in this column (0 = none). Inside the walls it only fills behind the pillars and
     * never lower than the upper floor, so its face cannot be climbed from the court: whoever walks in over it drops
     * down and stays.
     */
    static int landslide(int x, int z) {
        int ring = Math.max(Math.abs(x), Math.abs(z));
        if (ring <= PILLARS) {
            return 0;
        }
        double distance = Math.hypot(x - SLIDE_X, z - SLIDE_Z);
        int height = (int) Math.round(SLIDE_HEIGHT - distance * 0.8
                + (VeilGully.smooth(x, z, 5) - 0.5) * 5.0 + (VeilGully.smooth(z, x, 2) - 0.5) * 2.0);
        if (ring <= WALL && height <= TRIBUNE + 1) {
            return 0;
        }
        return Math.max(0, height);
    }

    /** The landslide's block: sand stone, rock and the dead turf it brought down with it. */
    static BlockState earth(int x, int y, int z, int top) {
        int noise = VeilCloisterBlocks.noise(x, y, z);
        if (y == top - 1) {
            return noise < 55 ? ModBlocks.DEAD_GRASS_BLOCK.get().defaultBlockState()
                    : noise < 75 ? Blocks.SANDSTONE.defaultBlockState() : ModBlocks.WITHERED_DIRT.get().defaultBlockState();
        }
        // Bands, as the bank it slid from.
        if (Math.floorMod(y + noise / 40, 6) < 2) {
            return noise < 70 ? Blocks.SANDSTONE.defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        }
        return noise < 45 ? ModBlocks.WITHERED_DIRT.get().defaultBlockState()
                : noise < 70 ? Blocks.STONE.defaultBlockState()
                : noise < 85 ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState();
    }

    /** Roof slates, weathered unevenly. */
    static BlockState slate(int x, int y, int z) {
        int noise = VeilCloisterBlocks.noise(x, y, z);
        if (VeilGully.smooth(x, z, 6) < 0.4) {
            return noise < 50 ? Blocks.COBBLESTONE.defaultBlockState()
                    : noise < 80 ? Blocks.ANDESITE.defaultBlockState() : Blocks.TUFF.defaultBlockState();
        }
        return noise < 55 ? Blocks.DEEPSLATE_TILES.defaultBlockState()
                : noise < 75 ? Blocks.CRACKED_DEEPSLATE_TILES.defaultBlockState()
                : noise < 90 ? Blocks.COBBLED_DEEPSLATE.defaultBlockState() : Blocks.TUFF.defaultBlockState();
    }
}
