package nl.timtoys.corruptedadventure.datagen.lang;

/** The Unbound Warden's own texts (its name is with the shared warden texts). English and Dutch. */
public final class UnboundWardenText {
    private UnboundWardenText() {
    }

    public static void addEnglish(LangOutput lang) {
        lang.add("entity.corruptedadventure.unbound_plate", "Unbound Plate");
    }

    public static void addDutch(LangOutput lang) {
        lang.add("entity.corruptedadventure.unbound_plate", "Ontbonden plaat");
    }
}
