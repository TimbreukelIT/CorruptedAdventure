package nl.timtoys.corruptedadventure.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;

import java.util.List;

/** {@code [wardens]}: the seal wardens and their arenas (phase 4). */
public final class WardensConfig {
    public final ModConfigSpec.IntValue absentSeconds;
    public final ModConfigSpec.IntValue victorySeconds;
    public final ModConfigSpec.BooleanValue protectTemples;
    public final ModConfigSpec.IntValue restoreBlocksPerTick;
    public final WardenConfig veil;
    public final WardenConfig sun;
    public final WardenConfig ash;
    public final WardenConfig unbound;

    WardensConfig(ModConfigSpec.Builder builder) {
        builder.comment("The four seal wardens, one per ring boundary, in their temples.").push("wardens");
        absentSeconds = builder.comment("Seconds without a fighter inside (all logged out or gone, none dead or thrown out)",
                        "before the fight is given up: arena restored, the warden asleep and healed.")
                .defineInRange("absentSeconds", 15, 1, 3600);
        victorySeconds = builder.comment("Seconds after a victory before the arena is restored and a statue stands again.")
                .defineInRange("victorySeconds", 8, 1, 3600);
        protectTemples = builder.comment("Nobody breaks or builds in a temple outside creative mode.")
                .define("protectTemples", true);
        restoreBlocksPerTick = builder.comment("Blocks an arena puts back per tick after a fight (the big arenas change thousands).")
                .defineInRange("restoreBlocksPerTick", 2000, 10, 1_000_000);
        veil = new WardenConfig(builder, "veil",
                new WardenConfig.Defaults(400.0, 6.0, 0.23, 12.0, 100, List.of(0.6, 0.3)));
        sun = new WardenConfig(builder, "sun",
                new WardenConfig.Defaults(700.0, 8.0, 0.22, 15.0, 160, List.of(0.65, 0.3)));
        ash = new WardenConfig(builder, "ashsworn",
                new WardenConfig.Defaults(1000.0, 10.0, 0.21, 18.0, 240, List.of(0.66, 0.33)));
        unbound = new WardenConfig(builder, "unbound",
                new WardenConfig.Defaults(1500.0, 10.0, 0.22, 20.0, 320, List.of(0.6, 0.3)));
        builder.pop();
    }

    public WardenConfig of(WardenKind kind) {
        return switch (kind) {
            case VEIL -> veil;
            case SUN -> sun;
            case ASH -> ash;
            case UNBOUND -> unbound;
        };
    }
}
