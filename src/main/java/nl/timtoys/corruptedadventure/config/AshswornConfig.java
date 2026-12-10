package nl.timtoys.corruptedadventure.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * {@code [warden_ashsworn]}: the attacks and the arena of the Ashsworn, seal warden of border 3→4. His health, armour,
 * speed, phase shares and attack damage are in the shared warden config. Read live.
 */
public final class AshswornConfig {
    public final ModConfigSpec.IntValue pausePhase1Min;
    public final ModConfigSpec.IntValue pausePhase1Max;
    public final ModConfigSpec.IntValue pausePhase2Min;
    public final ModConfigSpec.IntValue pausePhase2Max;
    public final ModConfigSpec.IntValue pausePhase3Min;
    public final ModConfigSpec.IntValue pausePhase3Max;
    public final ModConfigSpec.IntValue rearTicks;
    public final ModConfigSpec.DoubleValue sweepKnockback;
    public final ModConfigSpec.DoubleValue slamDamageFactor;
    public final ModConfigSpec.DoubleValue slamRadius;
    public final ModConfigSpec.IntValue sealOpenTicks;
    public final ModConfigSpec.DoubleValue sealDamageFactor;
    public final ModConfigSpec.DoubleValue grabDamage;
    public final ModConfigSpec.DoubleValue grabRange;
    public final ModConfigSpec.IntValue grabCooldownTicks;
    public final ModConfigSpec.DoubleValue bubbleRadius;
    public final ModConfigSpec.DoubleValue ashDamage;
    public final ModConfigSpec.IntValue ashDamageTicks;
    public final ModConfigSpec.DoubleValue ashSight;
    public final ModConfigSpec.DoubleValue ashClear;
    public final ModConfigSpec.DoubleValue bubbleSight;
    public final ModConfigSpec.DoubleValue hazeSight;
    public final ModConfigSpec.DoubleValue steamSight;
    public final ModConfigSpec.IntValue lavaRingWidth;
    public final ModConfigSpec.IntValue lavaCrossWidth;
    public final ModConfigSpec.DoubleValue bridgeReach;
    public final ModConfigSpec.IntValue steamIntervalTicks;
    public final ModConfigSpec.DoubleValue steamDamage;
    public final ModConfigSpec.DoubleValue steamRadius;

    AshswornConfig(ModConfigSpec.Builder builder) {
        builder.comment("The Ashsworn, seal warden of the border between ring 3 and ring 4.").push("warden_ashsworn");
        pausePhase1Min = builder.comment("Ticks of rest after an attack or a string, per phase (a random number in [min, max]);",
                        "he stalks his prey meanwhile. The sweep's reach comes from its clip.")
                .defineInRange("pausePhase1Min", 30, 0, 400);
        pausePhase1Max = builder.defineInRange("pausePhase1Max", 40, 0, 400);
        pausePhase2Min = builder.defineInRange("pausePhase2Min", 25, 0, 400);
        pausePhase2Max = builder.defineInRange("pausePhase2Max", 30, 0, 400);
        pausePhase3Min = builder.defineInRange("pausePhase3Min", 15, 0, 400);
        pausePhase3Max = builder.defineInRange("pausePhase3Max", 20, 0, 400);
        rearTicks = builder.comment("From phase 2: ticks a fighter keeps behind him before he answers with the backhand.")
                .defineInRange("rearTicks", 40, 1, 400);
        sweepKnockback = builder.defineInRange("sweepKnockback", 1.4, 0.0, 5.0);
        slamDamageFactor = builder.comment("Ground slam damage as a factor of the attack damage; a jump avoids it.")
                .defineInRange("slamDamageFactor", 1.2, 0.0, 5.0);
        slamRadius = builder.defineInRange("slamRadius", 11.0, 3.0, 24.0);
        sealOpenTicks = builder.comment("Ticks the seal heart stays open after a slam (in phase 3 it never closes).")
                .defineInRange("sealOpenTicks", 60, 0, 600);
        sealDamageFactor = builder.comment("Factor on hits from the front while the seal heart is open.")
                .defineInRange("sealDamageFactor", 2.0, 1.0, 10.0);
        grabDamage = builder.comment("Damage (half hearts) of the ash grip.").defineInRange("grabDamage", 4.0, 0.0, 100.0);
        grabRange = builder.defineInRange("grabRange", 40.0, 6.0, 64.0);
        grabCooldownTicks = builder.defineInRange("grabCooldownTicks", 160, 20, 2400);
        bubbleRadius = builder.comment("Blocks of clean air round each seal pedestal in the ash cloud.")
                .defineInRange("bubbleRadius", 4.5, 1.0, 12.0);
        ashDamage = builder.comment("Phase 1: damage of the sparks in the ash cloud, outside the clean air.")
                .defineInRange("ashDamage", 1.0, 0.0, 100.0);
        ashDamageTicks = builder.defineInRange("ashDamageTicks", 60, 10, 1200);
        ashSight = builder.comment("Phase 1: blocks at which the ash cloud hides everything; he must stay a shape at ~20.")
                .defineInRange("ashSight", 42.0, 8.0, 256.0);
        ashClear = builder.comment("Blocks round the camera without any ash or steam; lower is thicker.")
                .defineInRange("ashClear", 10.0, 0.0, 64.0);
        bubbleSight = builder.comment("Phase 1: sight in the clean air round a pedestal.")
                .defineInRange("bubbleSight", 80.0, 8.0, 256.0);
        hazeSight = builder.comment("Phase 2: sight in the thinning ash.").defineInRange("hazeSight", 64.0, 8.0, 256.0);
        steamSight = builder.comment("Phase 3: sight in the steam.").defineInRange("steamSight", 52.0, 8.0, 256.0);
        lavaRingWidth = builder.comment("Phase 2: width of the ring of lava.").defineInRange("lavaRingWidth", 2, 1, 4);
        lavaCrossWidth = builder.comment("Phase 2: width of the cross of lava.").defineInRange("lavaCrossWidth", 1, 1, 4);
        bridgeReach = builder.comment("Phase 2: lava this near a pedestal stays cold, a bridge.")
                .defineInRange("bridgeReach", 4.0, 1.0, 10.0);
        steamIntervalTicks = builder.comment("Phase 3: ticks between two bursts of steam.")
                .defineInRange("steamIntervalTicks", 45, 10, 600);
        steamDamage = builder.defineInRange("steamDamage", 6.0, 0.0, 100.0);
        steamRadius = builder.defineInRange("steamRadius", 2.5, 0.5, 8.0);
        builder.pop();
    }
}
