package nl.timtoys.corruptedadventure.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonLayout;

import java.util.List;

/**
 * {@code [dungeons.veil]}: De Onderkerk's own behaviour (D5): the breath of the mist font. Read every tick, so an edit
 * applies from the next breath.
 */
public final class VeilDungeonConfig {
    public final ModConfigSpec.IntValue breathIntervalSeconds;
    public final ModConfigSpec.IntValue breathWarningSeconds;
    public final ModConfigSpec.IntValue breathHeight;
    public final ModConfigSpec.IntValue breathBlindnessSeconds;
    public final ModConfigSpec.IntValue breathSlownessSeconds;

    VeilDungeonConfig(ModConfigSpec.Builder builder) {
        builder.comment("De Onderkerk, the dungeon under the Veil Cloister.").push(List.of("dungeons", "veil"));
        breathIntervalSeconds = builder.comment("Seconds between two breaths of the mist font while players are in it.")
                .defineInRange("breathIntervalSeconds", 20, 5, 300);
        breathWarningSeconds = builder.comment("Seconds of warning before a breath: the mist gathers in the middle, a rumble,",
                        "one stroke of the bell. Always shorter than the interval.")
                .defineInRange("breathWarningSeconds", 3, 1, 10);
        breathHeight = builder.comment("How high the white wave rolls over the font's floor; on the platforms (2 high) and",
                        "the tower stair you are safe, so it is never higher than the platforms.")
                .defineInRange("breathHeight", 2, 1, VeilDungeonLayout.PLATFORM_HEIGHT);
        breathBlindnessSeconds = builder.comment("Seconds of blindness the wave gives (no damage).")
                .defineInRange("breathBlindnessSeconds", 3, 0, 30);
        breathSlownessSeconds = builder.comment("Seconds of slowness the wave gives.")
                .defineInRange("breathSlownessSeconds", 2, 0, 30);
        builder.pop(2);
    }
}
