package nl.timtoys.corruptedadventure.datagen.lang;

import nl.timtoys.corruptedadventure.registry.ModAshsworn;

/** The Ashsworn (seal warden of border 3→4): the temple's wet floor (its name is with the shared warden texts). */
public final class AshswornText {
    private AshswornText() {
    }

    public static void addEnglish(LangOutput lang) {
        lang.add(ModAshsworn.WET_BASALT.get().getDescriptionId(), "Wet Basalt");
    }

    public static void addDutch(LangOutput lang) {
        lang.add(ModAshsworn.WET_BASALT.get().getDescriptionId(), "Nat basalt");
    }
}
