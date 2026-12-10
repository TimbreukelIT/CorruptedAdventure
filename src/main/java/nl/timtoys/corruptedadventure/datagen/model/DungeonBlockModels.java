package nl.timtoys.corruptedadventure.datagen.model;

import net.neoforged.neoforge.client.model.generators.BlockStateProvider;
import net.neoforged.neoforge.client.model.generators.ConfiguredModel;
import net.neoforged.neoforge.client.model.generators.ItemModelProvider;
import net.neoforged.neoforge.client.model.generators.ModelFile;
import nl.timtoys.corruptedadventure.block.dungeon.VeilLampBlock;
import nl.timtoys.corruptedadventure.registry.ModDungeonBlocks;

/**
 * Blockstates, block models and item models of the dungeon blocks (D5b), written by {@code ModBlockStateProvider} and
 * {@code ModItemModelProvider}. The hearth and lamp models are element models written by
 * {@code tools/textures/dungeon_blocks.py} into {@code src/main/resources} (D5c); only the mist's cube is built here. The
 * lamp has three looks ({@code veil_lamp_off}, {@code _on}, {@code _flicker}, each also {@code _hanging}): off, lit
 * (lit, fixed and the bright flicker steps) and the dim flicker steps.
 */
public final class DungeonBlockModels {
    private DungeonBlockModels() {
    }

    public static void states(BlockStateProvider states) {
        states.simpleBlock(ModDungeonBlocks.SEAL_HEARTH.get(), model(states, "seal_hearth"));

        ModelFile[] standing = {model(states, "veil_lamp_off"), model(states, "veil_lamp_on"),
                model(states, "veil_lamp_flicker")};
        ModelFile[] hanging = {model(states, "veil_lamp_off_hanging"), model(states, "veil_lamp_on_hanging"),
                model(states, "veil_lamp_flicker_hanging")};
        states.getVariantBuilder(ModDungeonBlocks.VEIL_LAMP.get()).forAllStates(state -> {
            int look = look(state.getValue(VeilLampBlock.PHASE));
            return ConfiguredModel.builder()
                    .modelFile(state.getValue(VeilLampBlock.HANGING) ? hanging[look] : standing[look]).build();
        });

        states.simpleBlock(ModDungeonBlocks.VEIL_MIST_BARRIER.get(), states.models()
                .cubeAll("veil_mist_barrier", states.modLoc("block/veil_mist_barrier")).renderType("translucent"));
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

    /** A model that {@code dungeon_blocks.py} wrote into {@code src/main/resources} (checked to exist). */
    private static ModelFile model(BlockStateProvider states, String name) {
        return states.models().getExistingFile(states.modLoc("block/" + name));
    }
}
