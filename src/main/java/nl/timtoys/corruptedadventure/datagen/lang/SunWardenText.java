package nl.timtoys.corruptedadventure.datagen.lang;

/** The Sun Warden's own texts (its name is in {@link WardenText}). English and Dutch. */
public final class SunWardenText {
    private static final String DUNE_SAND = "block.corruptedadventure.dune_sand";

    private SunWardenText() {
    }

    public static void addEnglish(LangOutput lang) {
        lang.add(DUNE_SAND, "Dune Sand");
    }

    public static void addDutch(LangOutput lang) {
        lang.add(DUNE_SAND, "Duinzand");
    }
}
