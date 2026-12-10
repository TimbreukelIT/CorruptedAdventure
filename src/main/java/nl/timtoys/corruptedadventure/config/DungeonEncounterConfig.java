package nl.timtoys.corruptedadventure.config;

import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;

/**
 * {@code [dungeons.encounters]}: the fixed fights of the seal dungeons (D7): pacing, scaling with the players, caps, and
 * the numbers of the placeholder enemies (the veiled brother, The First Lanternbearer). Read when they are used, so an
 * edit applies from the next spawn or attack.
 */
public final class DungeonEncounterConfig {
    public final ModConfigSpec.IntValue omenTicks;
    public final ModConfigSpec.IntValue waveDelayTicks;
    public final ModConfigSpec.DoubleValue mobsPerExtraPlayer;
    public final ModConfigSpec.DoubleValue healthPerExtraPlayer;
    public final ModConfigSpec.IntValue maxAliveSolo;
    public final ModConfigSpec.IntValue maxAlivePerExtraPlayer;
    public final ModConfigSpec.IntValue maxAliveLimit;
    public final ModConfigSpec.IntValue maxPerRun;

    public final ModConfigSpec.DoubleValue brotherHealth;
    public final ModConfigSpec.DoubleValue brotherSpeedFactor;
    public final ModConfigSpec.DoubleValue brotherDamage;
    public final ModConfigSpec.DoubleValue brotherReach;
    public final ModConfigSpec.IntValue brotherWindupTicks;
    public final ModConfigSpec.IntValue brotherRecoverTicks;
    public final ModConfigSpec.IntValue brotherCooldownTicks;

    public final ModConfigSpec.DoubleValue bearerHealth;
    public final ModConfigSpec.DoubleValue bearerScale;
    public final ModConfigSpec.DoubleValue bearerSpeedFactor;
    public final ModConfigSpec.DoubleValue bearerDamage;
    public final ModConfigSpec.DoubleValue bearerReach;
    public final ModConfigSpec.IntValue bearerWindupTicks;
    public final ModConfigSpec.IntValue bearerRecoverTicks;
    public final ModConfigSpec.IntValue bearerCooldownTicks;
    public final ModConfigSpec.IntValue flashWindupTicks;
    public final ModConfigSpec.DoubleValue flashRange;
    public final ModConfigSpec.IntValue flashBlindTicks;
    public final ModConfigSpec.IntValue flashRecoverTicks;
    public final ModConfigSpec.IntValue flashCooldownTicks;

    DungeonEncounterConfig(ModConfigSpec.Builder builder) {
        builder.comment("The fixed fights of the seal dungeons: waves, scaling, caps and the placeholder enemies.")
                .push(List.of("dungeons", "encounters"));
        omenTicks = builder.comment("Ticks of gathering mist and sound at a spawn point before a mob stands there.")
                .defineInRange("omenTicks", 20, 1, 200);
        waveDelayTicks = builder.comment("Ticks between the last mob of a wave falling and the omen of the next wave.")
                .defineInRange("waveDelayTicks", 60, 0, 1200);
        mobsPerExtraPlayer = builder.comment("Generic rosters: extra mobs per wave for each player beyond the first, as a",
                        "share of the wave (0.3 = +30 %, rounded up). The veiled brothers add one per extra player instead.")
                .defineInRange("mobsPerExtraPlayer", 0.3, 0.0, 2.0);
        healthPerExtraPlayer = builder.comment("Generic rosters and the miniboss: extra health per player beyond the first, as",
                        "a share (0.2 = +20 %).")
                .defineInRange("healthPerExtraPlayer", 0.2, 0.0, 2.0);
        maxAliveSolo = builder.comment("At most this many dungeon mobs fight at once in one dungeon with one player; more",
                        "of a wave come as others fall.")
                .defineInRange("maxAliveSolo", 4, 1, 64);
        maxAlivePerExtraPlayer = builder.comment("Extra mobs at once per player beyond the first.")
                .defineInRange("maxAlivePerExtraPlayer", 2, 0, 16);
        maxAliveLimit = builder.comment("Never more than this many at once, however many players (10 = four players).")
                .defineInRange("maxAliveLimit", 10, 1, 64);
        maxPerRun = builder.comment("At most this many mobs per encounter from its start to its reset, waves together.")
                .defineInRange("maxPerRun", 40, 1, 400);

        builder.comment("The veiled brother (placeholder until the ring monsters are designed).").push("brother");
        brotherHealth = builder.defineInRange("health", 20.0, 1.0, 1024.0);
        brotherSpeedFactor = builder.comment("Movement speed as a share of a zombie's.")
                .defineInRange("speedFactor", 0.8, 0.1, 3.0);
        brotherDamage = builder.defineInRange("damage", 5.0, 0.0, 100.0);
        brotherReach = builder.comment("Blocks in front of it that its blow reaches.")
                .defineInRange("reach", 2.5, 1.0, 8.0);
        brotherWindupTicks = builder.comment("Ticks its hood glows (particles and sound) before the blow lands.")
                .defineInRange("windupTicks", 12, 4, 100);
        brotherRecoverTicks = builder.comment("Ticks it stands still after the blow.")
                .defineInRange("recoverTicks", 30, 0, 200);
        brotherCooldownTicks = builder.comment("Ticks from the start of one blow to the earliest start of the next.")
                .defineInRange("cooldownTicks", 60, 10, 600);
        builder.pop();

        builder.comment("The First Lanternbearer, the miniboss of the Undercroft (placeholder body, real mechanic).")
                .push("lanternbearer");
        bearerHealth = builder.defineInRange("health", 80.0, 1.0, 2048.0);
        bearerScale = builder.comment("Size as a share of a wither skeleton's.")
                .defineInRange("scale", 1.35, 0.5, 3.0);
        bearerSpeedFactor = builder.comment("Movement speed as a share of a wither skeleton's.")
                .defineInRange("speedFactor", 0.9, 0.1, 3.0);
        bearerDamage = builder.defineInRange("damage", 8.0, 0.0, 100.0);
        bearerReach = builder.defineInRange("reach", 3.0, 1.0, 8.0);
        bearerWindupTicks = builder.defineInRange("windupTicks", 16, 4, 100);
        bearerRecoverTicks = builder.defineInRange("recoverTicks", 40, 0, 200);
        bearerCooldownTicks = builder.defineInRange("cooldownTicks", 70, 10, 600);
        flashWindupTicks = builder.comment("Ticks the lantern is raised (glow and a rising tone) before it flashes.")
                .defineInRange("flashWindupTicks", 20, 4, 200);
        flashRange = builder.comment("Blocks within which the flash blinds whoever sees the lantern (a pillar is cover).")
                .defineInRange("flashRange", 16.0, 2.0, 48.0);
        flashBlindTicks = builder.defineInRange("flashBlindTicks", 60, 1, 600);
        flashRecoverTicks = builder.comment("Ticks it stands still after the flash.")
                .defineInRange("flashRecoverTicks", 30, 0, 200);
        flashCooldownTicks = builder.comment("Ticks from the start of one flash to the earliest start of the next.")
                .defineInRange("flashCooldownTicks", 240, 40, 2400);
        builder.pop();

        builder.pop(2);
    }
}
