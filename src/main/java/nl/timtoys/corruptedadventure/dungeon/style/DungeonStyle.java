package nl.timtoys.corruptedadventure.dungeon.style;

import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import nl.timtoys.corruptedadventure.dungeon.field.DungeonNoise;
import nl.timtoys.corruptedadventure.dungeon.field.Field;
import nl.timtoys.corruptedadventure.dungeon.field.Strata;
import nl.timtoys.corruptedadventure.temple.blend.BlendStyle;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * How one boundary's dungeon looks: two palettes, that of the own ring and that of the next ({@code towardsExit} says
 * per local position how likely the next one is), how worn each spot is, the rock of the shell and how the parts at
 * the surface melt into the land.
 */
public record DungeonStyle(Palette inner, Palette outer, Field towardsExit, Field weather, Strata strata,
                           BlendStyle blend) {
    /** Plain worn stone bricks, for a blueprint that brings no style of its own. */
    public static DungeonStyle standard() {
        return Standard.STYLE;
    }

    /** The block of a voxel at a local position, or null for {@link Role#KEEP}. */
    @Nullable
    public BlockState state(Voxel v, int x, int y, int z, RandomSource random) {
        Palette palette = random.nextFloat() < towardsExit.at(x, y, z) ? outer : inner;
        return palette.state(v, weather.at(x, y, z), random);
    }

    private static final class Standard {
        static final DungeonStyle STYLE = create();

        private static DungeonStyle create() {
            Family bricks = Family.of(Blocks.STONE_BRICKS, Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB,
                    Blocks.STONE_BRICK_WALL);
            Family cracked = Family.of(Blocks.CRACKED_STONE_BRICKS, Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB,
                    Blocks.STONE_BRICK_WALL);
            Palette palette = Palette.builder()
                    .put(Role.WALL, Weighted.builder().fresh(bricks, 1).worn(cracked, 1).build())
                    .put(Role.LIGHT, Family.light(Blocks.LANTERN, Blocks.WALL_TORCH))
                    .build();
            Field none = (x, y, z) -> 0.0F;
            return new DungeonStyle(palette, palette, none, new DungeonNoise(1L, 6.0), Strata.standard(),
                    BlendStyle.of(List.of(Blocks.STONE_BRICKS.defaultBlockState()),
                            List.of(Blocks.COBBLESTONE.defaultBlockState())).slope(4, 10, 1));
        }
    }
}
