package nl.timtoys.corruptedadventure.datagen.lang;

import nl.timtoys.corruptedadventure.registry.ModCreativeTabs;
import nl.timtoys.corruptedadventure.registry.ModDungeonBlocks;

/** The dungeon blocks and their creative tab (D5b). */
public final class DungeonBlockText {
    private DungeonBlockText() {
    }

    public static void addEnglish(LangOutput lang) {
        lang.addBlock(ModDungeonBlocks.SEAL_HEARTH, "Seal Hearth");
        lang.addBlock(ModDungeonBlocks.VEIL_LAMP, "Veil Lamp");
        lang.addBlock(ModDungeonBlocks.VEIL_MIST_BARRIER, "Veil Mist");
        lang.add(ModCreativeTabs.DUNGEON_TITLE_KEY, "Corrupted Adventure: Dungeon Blocks");
    }

    public static void addDutch(LangOutput lang) {
        lang.addBlock(ModDungeonBlocks.SEAL_HEARTH, "Zegelhaard");
        lang.addBlock(ModDungeonBlocks.VEIL_LAMP, "Sluierlamp");
        lang.addBlock(ModDungeonBlocks.VEIL_MIST_BARRIER, "Sluiermist");
        lang.add(ModCreativeTabs.DUNGEON_TITLE_KEY, "Corrupted Adventure: dungeonblokken");
    }
}
