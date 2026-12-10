package nl.timtoys.corruptedadventure.dungeon.veil;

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
import nl.timtoys.corruptedadventure.registry.ModBlocks;
import nl.timtoys.corruptedadventure.temple.blend.BlendStyle;

import java.util.List;

/**
 * How De Onderkerk looks: the cloister's own old stone and tuff, darkening to deepslate and wearing worse the deeper it
 * goes, soul light in it; the canyon stone and scorched sandstone of ring 2 taking over along the bank stair out.
 * Built once, on first use (it needs the registered blocks).
 */
final class VeilDungeonStyle {
    private static volatile DungeonStyle style;

    private VeilDungeonStyle() {
    }

    static DungeonStyle get() {
        DungeonStyle known = style;
        if (known == null) {
            synchronized (VeilDungeonStyle.class) {
                known = style;
                if (known == null) {
                    known = create();
                    style = known;
                }
            }
        }
        return known;
    }

    private static DungeonStyle create() {
        Family stoneBricks = Family.of(Blocks.STONE_BRICKS, Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB,
                Blocks.STONE_BRICK_WALL);
        Family cracked = Family.of(Blocks.CRACKED_STONE_BRICKS, Blocks.STONE_BRICK_STAIRS, Blocks.STONE_BRICK_SLAB,
                Blocks.STONE_BRICK_WALL);
        Family mossy = Family.of(Blocks.MOSSY_STONE_BRICKS, Blocks.MOSSY_STONE_BRICK_STAIRS,
                Blocks.MOSSY_STONE_BRICK_SLAB, Blocks.MOSSY_STONE_BRICK_WALL);
        Family tuffBricks = Family.of(Blocks.TUFF_BRICKS, Blocks.TUFF_BRICK_STAIRS, Blocks.TUFF_BRICK_SLAB,
                Blocks.TUFF_BRICK_WALL);
        Family polishedTuff = Family.of(Blocks.POLISHED_TUFF, Blocks.POLISHED_TUFF_STAIRS, Blocks.POLISHED_TUFF_SLAB,
                Blocks.POLISHED_TUFF_WALL);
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
        Family cobble = Family.of(Blocks.COBBLESTONE, Blocks.COBBLESTONE_STAIRS, Blocks.COBBLESTONE_SLAB,
                Blocks.COBBLESTONE_WALL);
        Family bars = Family.of(Blocks.IRON_BARS).withPane(Blocks.IRON_BARS);
        Palette inner = Palette.builder()
                .put(Role.WALL, Weighted.builder().fresh(stoneBricks, 4).fresh(tuffBricks, 1)
                        .worn(cracked, 3).worn(mossy, 1).worn(crackedDeepslate, 2).worn(deepslateBricks, 1).build())
                .put(Role.CEILING, Weighted.builder().fresh(stoneBricks, 3).worn(cracked, 2).worn(deepslateBricks, 1).build())
                .put(Role.WALL_TRIM, Weighted.builder().fresh(tuffBricks, 3).worn(polishedTuff, 1).build())
                .put(Role.ARCH, Weighted.builder().fresh(deepslateBricks, 3).worn(crackedDeepslate, 1).build())
                .put(Role.PILLAR, Weighted.builder().fresh(tiles, 3).worn(crackedTiles, 1).build())
                .put(Role.FLOOR, Weighted.builder().fresh(andesite, 3).fresh(stoneBricks, 1).worn(cracked, 2)
                        .worn(cobble, 1).build())
                .put(Role.FLOOR_ACCENT, polishedDeepslate)
                .put(Role.STAIR, Weighted.builder().fresh(stoneBricks, 3).worn(cobble, 1).build())
                .put(Role.RAIL, deepslateBricks.withPane(Blocks.IRON_BARS))
                .put(Role.LIGHT, Family.light(Blocks.SOUL_LANTERN, Blocks.SOUL_WALL_TORCH))
                .put(Role.MECHANISM, bars)
                .put(Role.RUBBLE, Weighted.builder().fresh(cobble, 2).fresh(Family.of(Blocks.GRAVEL), 1).build())
                .put(Role.GROWTH, Family.of(Blocks.COBWEB))
                .build();
        Family canyonBricks = Family.of(ModBlocks.CANYON_STONE_BRICKS.get(), ModBlocks.CANYON_STONE_BRICK_STAIRS.get(),
                ModBlocks.CANYON_STONE_BRICK_SLAB.get(), ModBlocks.CANYON_STONE_BRICK_WALL.get());
        Family canyonCobble = Family.of(ModBlocks.CANYON_COBBLESTONE.get(), ModBlocks.CANYON_COBBLESTONE_STAIRS.get(),
                ModBlocks.CANYON_COBBLESTONE_SLAB.get(), ModBlocks.CANYON_COBBLESTONE_WALL.get());
        Family smooth = Family.of(ModBlocks.SMOOTH_SCORCHED_SANDSTONE.get(), ModBlocks.SMOOTH_SCORCHED_SANDSTONE_STAIRS.get(),
                ModBlocks.SMOOTH_SCORCHED_SANDSTONE_SLAB.get(), ModBlocks.SCORCHED_SANDSTONE_WALL.get());
        Family cut = Family.of(ModBlocks.CUT_SCORCHED_SANDSTONE.get(), ModBlocks.SCORCHED_SANDSTONE_STAIRS.get(),
                ModBlocks.CUT_SCORCHED_SANDSTONE_SLAB.get(), ModBlocks.SCORCHED_SANDSTONE_WALL.get());
        Family chiseled = Family.of(ModBlocks.CHISELED_SCORCHED_SANDSTONE.get(), ModBlocks.SCORCHED_SANDSTONE_STAIRS.get(),
                ModBlocks.SCORCHED_SANDSTONE_SLAB.get(), ModBlocks.SCORCHED_SANDSTONE_WALL.get());
        Palette outer = Palette.builder()
                .put(Role.WALL, Weighted.builder().fresh(canyonBricks, 3).worn(canyonCobble, 2).build())
                .put(Role.WALL_TRIM, smooth)
                .put(Role.ARCH, cut)
                .put(Role.PILLAR, chiseled)
                .put(Role.FLOOR, Weighted.builder().fresh(smooth, 2).worn(canyonCobble, 1).build())
                .put(Role.FLOOR_ACCENT, cut)
                .put(Role.STAIR, Weighted.builder().fresh(canyonBricks, 2).worn(canyonCobble, 1).build())
                .put(Role.LIGHT, Family.light(Blocks.LANTERN, Blocks.WALL_TORCH))
                .put(Role.MECHANISM, bars)
                .put(Role.RUBBLE, Weighted.builder().fresh(canyonCobble, 2).fresh(Family.of(Blocks.RED_SAND), 1).build())
                .build();
        DungeonNoise wear = new DungeonNoise(0x0D3E1C4L, 6.0);
        // Older and damper the deeper: from y -10 down to the font the worn stone takes over.
        Field weather = (x, y, z) -> Mth.clamp(wear.at(x, y, z) * 0.55F + (-y - 10) / 40.0F, 0.05F, 0.9F);
        // Ring 2's stone along the way out: from the Veil Gate up the bank.
        int gate = VeilDungeonLayout.VEIL_GATE.minX();
        Field towardsExit = (x, y, z) -> y < -3 || x >= gate ? 0.0F : Mth.clamp((gate - x) / 18.0F, 0.15F, 0.9F);
        BlendStyle blend = BlendStyle.of(
                        List.of(Blocks.STONE_BRICKS.defaultBlockState(), Blocks.CRACKED_STONE_BRICKS.defaultBlockState()),
                        List.of(Blocks.COBBLESTONE.defaultBlockState(), Blocks.GRAVEL.defaultBlockState(),
                                Blocks.COARSE_DIRT.defaultBlockState()))
                .slope(4, 10, 1).limits(6, 2);
        return new DungeonStyle(inner, outer, towardsExit, weather, Strata.standard(), blend);
    }
}
