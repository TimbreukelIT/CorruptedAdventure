package nl.timtoys.corruptedadventure.datagen.model;

import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.model.generators.BlockModelBuilder;
import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import nl.timtoys.corruptedadventure.block.dungeon.VeilLampBlock;
import nl.timtoys.corruptedadventure.registry.ModDungeonBlocks;

/**
 * Blockstates, block models and item models of the dungeon blocks (D5b), written by {@code ModBlockStateProvider} and
 * {@code ModItemModelProvider}. Vanilla textures as placeholders; D5c swaps in its own models and textures here. The
 * lamp has three looks ({@code veil_lamp_off}, {@code _on}, {@code _flicker}, each also {@code _hanging}): off, lit
 * (lit, fixed and the bright flicker steps) and the dim flicker steps.
 */
public final class DungeonBlockModels {
    private DungeonBlockModels() {
    }

    public static void states(BlockStateProvider states) {
        // A low brazier of stone bricks; until D5c the flame is only its particles.
        BlockModelBuilder hearth = states.models().getBuilder("seal_hearth")
                .parent(states.models().getExistingFile(states.mcLoc("block/block")))
                .texture("particle", states.mcLoc("block/stone_bricks"))
                .texture("side", states.mcLoc("block/stone_bricks"))
                .texture("top", states.mcLoc("block/chiseled_stone_bricks"))
                .element().from(2, 0, 2).to(14, 8, 14)
                .allFaces((side, face) -> {
                    face.texture(side.getAxis() == Direction.Axis.Y ? "#top" : "#side");
                    if (side == Direction.DOWN) {
                        face.cullface(Direction.DOWN);
                    }
                })
                .end();
        states.simpleBlock(ModDungeonBlocks.SEAL_HEARTH.get(), hearth);

        // The lantern templates: the soul lantern lit, iron bars as the dark, empty cage.
        ResourceLocation lit = states.mcLoc("block/soul_lantern");
        ModelFile[] standing = {lamp(states, "off", "", states.mcLoc("block/iron_bars")),
                lamp(states, "on", "", lit), lamp(states, "flicker", "", lit)};
        ModelFile[] hanging = {lamp(states, "off", "_hanging", states.mcLoc("block/iron_bars")),
                lamp(states, "on", "_hanging", lit), lamp(states, "flicker", "_hanging", lit)};
        states.getVariantBuilder(ModDungeonBlocks.VEIL_LAMP.get()).forAllStates(state -> {
            int look = look(state.getValue(VeilLampBlock.PHASE));
            return ConfiguredModel.builder()
                    .modelFile(state.getValue(VeilLampBlock.HANGING) ? hanging[look] : standing[look]).build();
        });

        states.simpleBlock(ModDungeonBlocks.VEIL_MIST_BARRIER.get(), states.models()
                .cubeAll("veil_mist_barrier", states.mcLoc("block/white_stained_glass")).renderType("translucent"));
    }

    public static void items(ItemModelProvider items) {
        items.withExistingParent(ModDungeonBlocks.SEAL_HEARTH.getId().getPath(), items.modLoc("block/seal_hearth"));
        items.withExistingParent(ModDungeonBlocks.VEIL_LAMP.getId().getPath(), items.modLoc("block/veil_lamp_on"));
        items.withExistingParent(ModDungeonBlocks.VEIL_MIST_BARRIER.getId().getPath(), items.modLoc("block/veil_mist_barrier"));
    }

    /** 0 off, 1 on, 2 the dim flicker steps. */
    private static int look(VeilLampBlock.Phase phase) {
        if (phase == VeilLampBlock.Phase.OFF) {
            return 0;
        }
        return phase.flickering() && phase.light() < VeilLampBlock.Phase.LIT.light() ? 2 : 1;
    }

    private static ModelFile lamp(BlockStateProvider states, String look, String suffix, ResourceLocation texture) {
        String template = suffix.isEmpty() ? "block/template_lantern" : "block/template_hanging_lantern";
        return states.models().withExistingParent("veil_lamp_" + look + suffix, states.mcLoc(template))
                .texture("lantern", texture).renderType("cutout");
    }
}
