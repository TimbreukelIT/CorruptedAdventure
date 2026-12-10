package nl.timtoys.corruptedadventure.datagen.lang;

import nl.timtoys.corruptedadventure.entity.dungeon.veil.LanternBearerRoster;

/** The dungeon encounters (D7): the name and boss bar of the Undercroft's miniboss. */
public final class DungeonEncounterText {
    private DungeonEncounterText() {
    }

    public static void addEnglish(LangOutput lang) {
        lang.add(LanternBearerRoster.TITLE, "The First Lanternbearer");
    }

    public static void addDutch(LangOutput lang) {
        lang.add(LanternBearerRoster.TITLE, "De Eerste Lantaarndrager");
    }
}
