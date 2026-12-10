package nl.timtoys.corruptedadventure.datagen.lang;

/** The dungeon runtime (D4): the seal hearth, the catch, the teleport ban and {@code /ca dungeon state|flag|reset|hearth|anim}. */
public final class DungeonRuntimeText {
    private static final String MESSAGE = "message.corruptedadventure.dungeon.";
    private static final String COMMAND = "commands.corruptedadventure.dungeon.";
    private static final String STATE = COMMAND + "state.";
    private static final String ANIM = COMMAND + "anim.";

    private DungeonRuntimeText() {
    }

    public static void addEnglish(LangOutput lang) {
        lang.add(MESSAGE + "hearth_lit", "The seal hearth will remember you");
        lang.add(MESSAGE + "caught", "The hearth pulls you back out of the deep");
        lang.add(MESSAGE + "no_teleport", "The seal holds the air still");
        lang.add(COMMAND + "unknown", "No dungeon %1$s in this world");
        lang.add(COMMAND + "none", "No dungeon is running");
        lang.add(COMMAND + "no_section", "%1$s has no section %2$s");
        lang.add(COMMAND + "no_hearth", "%1$s has no hearth %2$s");
        lang.add(COMMAND + "flag_on", "%1$s: flag %2$s on");
        lang.add(COMMAND + "flag_on_permanent", "%1$s: flag %2$s on for good");
        lang.add(COMMAND + "flag_off", "%1$s: flag %2$s off");
        lang.add(COMMAND + "reset", "%1$s: section %2$s put back");
        lang.add(COMMAND + "reset_all", "%1$s: every entered section put back");
        lang.add(COMMAND + "hearth", "%1$s: hearth %2$s is your checkpoint");
        lang.add(STATE + "header", "Dungeon %1$s (%2$s, blueprint %3$s): %4$s players near, %5$s");
        lang.add(STATE + "active", "active");
        lang.add(STATE + "asleep", "asleep");
        lang.add(STATE + "permanent", "Flags for good: %1$s");
        lang.add(STATE + "transient", "Flags until the reset: %1$s");
        lang.add(STATE + "values", "Values: %1$s");
        lang.add(STATE + "sections", "Sections (* entered, ~ restoring, now/peak): %1$s");
        lang.add(STATE + "lights", "Placed lights: %1$s");
        // D4b: /ca dungeon anim
        lang.add(ANIM + "no_swap", "%1$s has no swap mechanism %2$s");
        lang.add(ANIM + "bad_motion", "No motion %1$s (slide:x,y,z:ticks, dissolve:ticks or sink:depth:ticks)");
        lang.add(ANIM + "open", "%1$s: %2$s opens (%3$s); the flags win again at the next reload");
        lang.add(ANIM + "close", "%1$s: %2$s closes (%3$s); the flags win again at the next reload");
    }

    public static void addDutch(LangOutput lang) {
        lang.add(MESSAGE + "hearth_lit", "De zegelhaard zal je onthouden");
        lang.add(MESSAGE + "caught", "De haard trekt je terug uit de diepte");
        lang.add(MESSAGE + "no_teleport", "Het zegel houdt de lucht stil");
        lang.add(COMMAND + "unknown", "Geen dungeon %1$s in deze wereld");
        lang.add(COMMAND + "none", "Er draait geen dungeon");
        lang.add(COMMAND + "no_section", "%1$s heeft geen sectie %2$s");
        lang.add(COMMAND + "no_hearth", "%1$s heeft geen haard %2$s");
        lang.add(COMMAND + "flag_on", "%1$s: vlag %2$s aan");
        lang.add(COMMAND + "flag_on_permanent", "%1$s: vlag %2$s blijvend aan");
        lang.add(COMMAND + "flag_off", "%1$s: vlag %2$s uit");
        lang.add(COMMAND + "reset", "%1$s: sectie %2$s teruggezet");
        lang.add(COMMAND + "reset_all", "%1$s: elke betreden sectie teruggezet");
        lang.add(COMMAND + "hearth", "%1$s: haard %2$s is je checkpoint");
        lang.add(STATE + "header", "Dungeon %1$s (%2$s, blauwdruk %3$s): %4$s spelers dichtbij, %5$s");
        lang.add(STATE + "active", "actief");
        lang.add(STATE + "asleep", "in rust");
        lang.add(STATE + "permanent", "Blijvende vlaggen: %1$s");
        lang.add(STATE + "transient", "Vlaggen tot de reset: %1$s");
        lang.add(STATE + "values", "Waarden: %1$s");
        lang.add(STATE + "sections", "Secties (* betreden, ~ herstel, nu/piek): %1$s");
        lang.add(STATE + "lights", "Geplaatste lichten: %1$s");
        // D4b: /ca dungeon anim
        lang.add(ANIM + "no_swap", "%1$s heeft geen wisselmechanisme %2$s");
        lang.add(ANIM + "bad_motion", "Geen beweging %1$s (slide:x,y,z:ticks, dissolve:ticks of sink:diepte:ticks)");
        lang.add(ANIM + "open", "%1$s: %2$s gaat open (%3$s); bij het volgende herladen gelden de vlaggen weer");
        lang.add(ANIM + "close", "%1$s: %2$s gaat dicht (%3$s); bij het volgende herladen gelden de vlaggen weer");
    }
}
