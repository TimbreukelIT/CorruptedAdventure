package nl.timtoys.corruptedadventure.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/**
 * {@code [dungeons.blocks]}: the timers of the dungeon blocks (D5b). Read when a timer starts, so an edit applies from
 * the next lamp that is lit.
 */
public final class DungeonBlocksConfig {
    public final ModConfigSpec.IntValue veilLampLitSeconds;
    public final ModConfigSpec.IntValue veilLampFlickerSeconds;

    DungeonBlocksConfig(ModConfigSpec.Builder builder) {
        builder.comment("The dungeon blocks (seal hearth, veil lamp, veil mist).").push(List.of("dungeons", "blocks"));
        veilLampLitSeconds = builder.comment("Seconds a veil lamp burns after a right-click, before it starts to flicker.",
                        "Lighting it again restarts this time.")
                .defineInRange("veilLampLitSeconds", 30, 1, 600);
        veilLampFlickerSeconds = builder.comment("Seconds a veil lamp flickers (light 12 and 6 by turns) before it goes out.")
                .defineInRange("veilLampFlickerSeconds", 3, 1, 30);
        builder.pop(2);
    }
}
