package nl.timtoys.corruptedadventure.dungeon.sample;

import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import nl.timtoys.corruptedadventure.dungeon.field.DungeonNoise;
import nl.timtoys.corruptedadventure.dungeon.field.Field;
import nl.timtoys.corruptedadventure.dungeon.field.Strata;
import nl.timtoys.corruptedadventure.dungeon.style.DungeonStyle;
import nl.timtoys.corruptedadventure.dungeon.style.Family;
import nl.timtoys.corruptedadventure.dungeon.style.Palette;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Weighted;
import nl.timtoys.corruptedadventure.temple.blend.BlendStyle;

import java.util.List;

/**
 * The sample's look, vanilla blocks only: old stone and deepslate brick with soul light (ring 1), turning to sandstone
 * deeper down (ring 2), worn in patches.
 */
final class SampleStyle {
    private static final DungeonStyle STYLE = create();

    private SampleStyle() {
    }

    static DungeonStyle get() {
        return STYLE;
    }

    private static DungeonStyle create() {
        Family stoneBricks = Family.of(Blocks.STONE_BRICKS, Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB,
                Blocks.STONE_BRICK_WALL);
        Family cracked = Family.of(Blocks.CRACKED_STONE_BRICKS, Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB,
                Blocks.STONE_BRICK_WALL);
        Family mossy = Family.of(Blocks.MOSSY_STONE_BRICKS, Blocks.MOSSY_STONE_BRICK_STAIRS,
                Blocks.MOSSY_STONE_BRICK_SLAB, Blocks.MOSSY_STONE_BRICK_WALL);
        Family deepslateBricks = Family.of(Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICK_STAIRS,
                Blocks.DEEPSLATE_BRICK_SLAB, Blocks.DEEPSLATE_BRICK_WALL);
        Family crackedDeepslate = Family.of(Blocks.CRACKED_DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICK_STAIRS,
                Blocks.DEEPSLATE_BRICK_SLAB, Blocks.DEEPSLATE_BRICK_WALL);
        Family tiles = Family.of(Blocks.DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_STAIRS, Blocks.DEEPSLATE_TILE_SLAB,
                Blocks.DEEPSLATE_TILE_WALL);
        Family crackedTiles = Family.of(Blocks.CRACKED_DEEPSLATE_TILES, Blocks.DEEPSLATE_TILE_STAIRS,
                Blocks.DEEPSLATE_TILE_SLAB, Blocks.DEEPSLATE_TILE_WALL);
        Family andesite = Family.of(Blocks.POLISHED_ANDESITE, Blocks.POLISHED_ANDESITE_STAIRS,
                Blocks.POLISHED_ANDESITE_SLAB, Blocks.ANDESITE_WALL);
        Family polishedDeepslate = Family.of(Blocks.POLISHED_DEEPSLATE, Blocks.POLISHED_DEEPSLATE_STAIRS,
                Blocks.POLISHED_DEEPSLATE_SLAB, Blocks.POLISHED_DEEPSLATE_WALL);
        Family bars = Family.of(Blocks.IRON_BARS).withPane(Blocks.IRON_BARS);
        Palette inner = Palette.builder()
                .put(Role.WALL, Weighted.builder().fresh(stoneBricks, 3).worn(cracked, 2).worn(mossy, 1).build())
                .put(Role.CEILING, Weighted.builder().fresh(stoneBricks, 3).worn(cracked, 2).build())
                .put(Role.WALL_TRIM, Weighted.builder().fresh(deepslateBricks, 3).worn(crackedDeepslate, 1).build())
                .put(Role.ARCH, Weighted.builder().fresh(deepslateBricks, 3).worn(crackedDeepslate, 1).build())
                .put(Role.PILLAR, Weighted.builder().fresh(tiles, 3).worn(crackedTiles, 1).build())
                .put(Role.FLOOR, Weighted.builder().fresh(andesite, 3).fresh(stoneBricks, 1).worn(cracked, 1).build())
                .put(Role.FLOOR_ACCENT, polishedDeepslate)
                .put(Role.STAIR, Weighted.builder().fresh(stoneBricks, 3).worn(mossy, 1).build())
                .put(Role.RAIL, deepslateBricks)
                .put(Role.LIGHT, Family.light(Blocks.SOUL_LANTERN, Blocks.SOUL_WALL_TORCH))
                .put(Role.MECHANISM, bars)
                .build();
        Family sandstone = Family.of(Blocks.SANDSTONE, Blocks.SANDSTONE_STAIRS, Blocks.SANDSTONE_SLAB,
                Blocks.SANDSTONE_WALL);
        Family cut = Family.of(Blocks.CUT_SANDSTONE, Blocks.SANDSTONE_STAIRS, Blocks.CUT_SANDSTONE_SLAB,
                Blocks.SANDSTONE_WALL);
        Family smooth = Family.of(Blocks.SMOOTH_SANDSTONE, Blocks.SMOOTH_SANDSTONE_STAIRS, Blocks.SMOOTH_SANDSTONE_SLAB,
                Blocks.SANDSTONE_WALL);
        Palette outer = Palette.builder()
                .put(Role.WALL, Weighted.builder().fresh(cut, 2).fresh(sandstone, 1).worn(sandstone, 1).build())
                .put(Role.WALL_TRIM, smooth)
                .put(Role.ARCH, smooth)
                .put(Role.PILLAR, Family.of(Blocks.CHISELED_SANDSTONE, Blocks.SANDSTONE_STAIRS, Blocks.SANDSTONE_SLAB,
                        Blocks.SANDSTONE_WALL))
                .put(Role.FLOOR, smooth)
                .put(Role.FLOOR_ACCENT, cut)
                .put(Role.LIGHT, Family.light(Blocks.LANTERN, Blocks.WALL_TORCH))
                .put(Role.MECHANISM, bars)
                .build();
        DungeonNoise wear = new DungeonNoise(0x5A3D1EL, 5.0);
        Field weather = (x, y, z) -> wear.at(x, y, z) * 0.6F;
        Field towardsExit = (x, y, z) -> Mth.clamp((-y - 25) / 20.0F, 0.0F, 0.7F);
        BlendStyle blend = BlendStyle.of(
                        List.of(Blocks.STONE_BRICKS.defaultBlockState(), Blocks.MOSSY_STONE_BRICKS.defaultBlockState()),
                        List.of(Blocks.COBBLESTONE.defaultBlockState(), Blocks.MOSSY_COBBLESTONE.defaultBlockState(),
                                Blocks.GRAVEL.defaultBlockState()))
                .slope(4, 10, 1).limits(6, 2);
        return new DungeonStyle(inner, outer, towardsExit, weather, Strata.standard(), blend);
    }
}
