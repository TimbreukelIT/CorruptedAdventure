package nl.timtoys.corruptedadventure.temple.blend;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * How one temple melts into its land. The land's own blocks come from the world; this only says what of the temple
 * mixes into it and what lies and grows there.
 *
 * @param temple        temple material that shows through the ground near the walls
 * @param rubble        fallen pieces, thinning out away from the temple (full blocks, slabs, stairs)
 * @param plants        low or dead growth; each is only placed where it can survive
 * @param snag          a dead trunk, or null for none
 * @param width         width of the slope in blocks where the land is about level with the temple
 * @param maxWidth      width it may grow to for a big difference in height
 * @param terrace       height of the ledges of the slope; 1 for a smooth slope
 * @param maxFill       never raise a column more than this (a gorge stays a gorge: give the temple supports)
 * @param bank          how many blocks the ground may drift up against the walls
 * @param rubbleDensity 0 to 1
 * @param plantDensity  0 to 1
 */
public record BlendStyle(List<BlockState> temple, List<BlockState> rubble, List<BlockState> plants, @Nullable BlockState snag,
                         int width, int maxWidth, int terrace, int maxFill, int bank, float rubbleDensity,
                         float plantDensity) {
    public BlendStyle {
        temple = List.copyOf(temple);
        rubble = List.copyOf(rubble);
        plants = List.copyOf(plants);
    }

    /** The defaults, for a temple of these materials. */
    public static BlendStyle of(List<BlockState> temple, List<BlockState> rubble) {
        return new BlendStyle(temple, rubble, List.of(Blocks.DEAD_BUSH.defaultBlockState(), Blocks.SHORT_GRASS.defaultBlockState(),
                Blocks.FERN.defaultBlockState()), null, 16, 40, 3, 24, 2, 0.35F, 0.12F);
    }

    public BlendStyle slope(int width, int maxWidth, int terrace) {
        return new BlendStyle(temple, rubble, plants, snag, width, maxWidth, terrace, maxFill, bank, rubbleDensity, plantDensity);
    }

    public BlendStyle limits(int maxFill, int bank) {
        return new BlendStyle(temple, rubble, plants, snag, width, maxWidth, terrace, maxFill, bank, rubbleDensity, plantDensity);
    }

    public BlendStyle growth(List<BlockState> plants, @Nullable BlockState snag, float plantDensity) {
        return new BlendStyle(temple, rubble, plants, snag, width, maxWidth, terrace, maxFill, bank, rubbleDensity, plantDensity);
    }

    public BlendStyle rubbleDensity(float rubbleDensity) {
        return new BlendStyle(temple, rubble, plants, snag, width, maxWidth, terrace, maxFill, bank, rubbleDensity, plantDensity);
    }
}
