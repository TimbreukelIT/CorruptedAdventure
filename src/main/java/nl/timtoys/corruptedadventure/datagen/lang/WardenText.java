package nl.timtoys.corruptedadventure.datagen.lang;

/** The shared texts of the seal wardens: their names, the ritual and {@code /ca warden}. English and Dutch. */
public final class WardenText {
    private static final String MESSAGE = "message.corruptedadventure.warden.";
    private static final String COMMAND = "commands.corruptedadventure.warden.";

    private WardenText() {
    }

    public static void addEnglish(LangOutput lang) {
        lang.add("entity.corruptedadventure.the_veil_warden", "The Veil Warden");
        lang.add("entity.corruptedadventure.sun_warden", "The Sun Warden");
        lang.add("entity.corruptedadventure.ashsworn", "The Ashsworn");
        lang.add("entity.corruptedadventure.unbound_warden", "The Unbound Warden");
        lang.add("entity.corruptedadventure.warden_dummy", "Seal Warden (placeholder)");
        lang.add("block.corruptedadventure.seal_pedestal", "Seal Pedestal");
        lang.add(MESSAGE + "needs_key", "This seal asks for: %1$s");
        lang.add(MESSAGE + "peaceful", "The warden does not stir on Peaceful");
        lang.add(MESSAGE + "thrown_out", "You were thrown out of the arena");
        lang.add(MESSAGE + "seal_broken", "You broke the seal of %1$s");
        lang.add(COMMAND + "no_arena", "No temple of %1$s in this dimension");
        lang.add(COMMAND + "unknown", "Unknown warden: %1$s");
        lang.add(COMMAND + "locate", "%1$s (seal %2$s): %3$s %4$s %5$s, %6$s, seals filled: %7$s");
        lang.add(COMMAND + "woke", "%1$s awakens");
        lang.add(COMMAND + "not_asleep", "%1$s cannot wake now");
        lang.add(COMMAND + "reset", "%1$s: arena restored, asleep");
        lang.add(COMMAND + "struck", "%1$s strikes: %2$s");
        lang.add(COMMAND + "cannot_strike", "%1$s cannot strike %2$s now (asleep, stunned or busy)");
        lang.add(COMMAND + "built", "Temple of %1$s built here");
        lang.add(COMMAND + "forgot", "Temple of %1$s back at its natural place");
        lang.add(COMMAND + "seal_broken", "Seal %1$s broken for %2$s players");
        lang.add(COMMAND + "seal_whole", "Seal %1$s whole again for %2$s players");
    }

    public static void addDutch(LangOutput lang) {
        lang.add("entity.corruptedadventure.the_veil_warden", "De Sluierwachter");
        lang.add("entity.corruptedadventure.sun_warden", "De Zonnewachter");
        lang.add("entity.corruptedadventure.ashsworn", "De Asgezworene");
        lang.add("entity.corruptedadventure.unbound_warden", "De Ontbonden Wachter");
        lang.add("entity.corruptedadventure.warden_dummy", "Zegelwachter (tijdelijk)");
        lang.add("block.corruptedadventure.seal_pedestal", "Zegelsokkel");
        lang.add(MESSAGE + "needs_key", "Dit zegel vraagt: %1$s");
        lang.add(MESSAGE + "peaceful", "De wachter verroert zich niet op Vredig");
        lang.add(MESSAGE + "thrown_out", "Je bent uit de arena geworpen");
        lang.add(MESSAGE + "seal_broken", "Je hebt het zegel van %1$s gebroken");
        lang.add(COMMAND + "no_arena", "Geen tempel van %1$s in deze dimensie");
        lang.add(COMMAND + "unknown", "Onbekende wachter: %1$s");
        lang.add(COMMAND + "locate", "%1$s (zegel %2$s): %3$s %4$s %5$s, %6$s, zegels gevuld: %7$s");
        lang.add(COMMAND + "woke", "%1$s ontwaakt");
        lang.add(COMMAND + "not_asleep", "%1$s kan nu niet ontwaken");
        lang.add(COMMAND + "reset", "%1$s: arena hersteld, hij slaapt");
        lang.add(COMMAND + "struck", "%1$s slaat: %2$s");
        lang.add(COMMAND + "cannot_strike", "%1$s kan %2$s nu niet (slaapt, verdoofd of bezig)");
        lang.add(COMMAND + "built", "Tempel van %1$s hier gebouwd");
        lang.add(COMMAND + "forgot", "Tempel van %1$s weer op zijn natuurlijke plek");
        lang.add(COMMAND + "seal_broken", "Zegel %1$s gebroken voor %2$s spelers");
        lang.add(COMMAND + "seal_whole", "Zegel %1$s weer heel voor %2$s spelers");
    }
}
