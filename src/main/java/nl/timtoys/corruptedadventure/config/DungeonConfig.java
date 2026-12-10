package nl.timtoys.corruptedadventure.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/** {@code [dungeons]}: the runtime of the seal dungeons under the temples (phase 4, D4). */
public final class DungeonConfig {
    public final ModConfigSpec.IntValue emptyResetSeconds;
    public final ModConfigSpec.DoubleValue catchDamage;
    public final ModConfigSpec.IntValue syncRange;
    public final ModConfigSpec.IntValue checkpointLeaveSeconds;
    public final ModConfigSpec.BooleanValue protectDungeons;
    public final ModConfigSpec.IntValue restoreBlocksPerTick;
    public final ModConfigSpec.IntValue crumbleDelayTicks;
    // D4b: display animation of moving mechanisms.
    public final ModConfigSpec.IntValue maxActiveDisplays;

    DungeonConfig(ModConfigSpec.Builder builder) {
        builder.comment("The seal dungeons: shared state, resets, seal hearths and protection.").push("dungeons");
        emptyResetSeconds = builder.comment("Seconds a dungeon must be empty before its encounters and traps are put back",
                        "(levers, shortcuts and opened gates stay). Never while a player is inside.")
                .defineInRange("emptyResetSeconds", 300, 1, 86_400);
        catchDamage = builder.comment("Damage when a fall into an abyss throws a player back to their seal hearth; never",
                        "deadly (at most health - 1), nothing is lost.")
                .defineInRange("catchDamage", 4.0, 0.0, 40.0);
        syncRange = builder.comment("Blocks round a dungeon within which players get its fog regions and state, and the",
                        "dungeon stays awake. 128: the mist plume over a dungeon shows from afar.")
                .defineInRange("syncRange", 128, 8, 256);
        checkpointLeaveSeconds = builder.comment("Seconds outside the temple and dungeon (+ 32 blocks) before a player's seal",
                        "hearth forgets them.")
                .defineInRange("checkpointLeaveSeconds", 30, 1, 86_400);
        protectDungeons = builder.comment("Nobody breaks or builds in a dungeon and its rock shell outside creative mode",
                        "(light sources excepted); no ender pearls or chorus fruit in or out.")
                .define("protectDungeons", true);
        restoreBlocksPerTick = builder.comment("Blocks a dungeon section puts back per tick at its reset.")
                .defineInRange("restoreBlocksPerTick", 2000, 10, 1_000_000);
        crumbleDelayTicks = builder.comment("Ticks between stepping on a crumbling floor (it cracks and groans) and its fall.")
                .defineInRange("crumbleDelayTicks", 40, 1, 1200);
        // D4b: display animation of moving mechanisms.
        maxActiveDisplays = builder.comment("Block displays one dungeon may move at once (a gate opening or closing shows one per",
                        "block); a gate that would need more moves instantly. 0 = no animations.")
                .defineInRange("maxActiveDisplays", 64, 0, 1024);
        builder.pop();
    }
}
