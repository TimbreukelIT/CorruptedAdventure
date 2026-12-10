package nl.timtoys.corruptedadventure.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The numbers of The Veil Warden's own attacks and arena, on top of the shared warden settings. Damage is a multiple of
 * the warden's attack damage; the wind-up, reach and damage ticks of each blow are fixed by its clip
 * ({@code VeilWardenMotion}).
 */
public final class VeilWardenConfig {
    public final ModConfigSpec.DoubleValue sweepDamage;
    public final ModConfigSpec.DoubleValue thrustDamage;
    public final ModConfigSpec.DoubleValue flashRadius;
    public final ModConfigSpec.DoubleValue flashDamage;
    public final ModConfigSpec.IntValue flashBlindTicks;
    public final ModConfigSpec.IntValue flashCooldownTicks;
    public final ModConfigSpec.DoubleValue strikeDamage;
    public final ModConfigSpec.DoubleValue slamRadius;
    public final ModConfigSpec.DoubleValue slamDamage;
    public final ModConfigSpec.DoubleValue rearDamage;
    public final ModConfigSpec.IntValue rearStrikeTicks;
    public final ModConfigSpec.DoubleValue underBladeShare;
    public final ModConfigSpec.IntValue pausePhase1Min;
    public final ModConfigSpec.IntValue pausePhase1Max;
    public final ModConfigSpec.IntValue pausePhase3Min;
    public final ModConfigSpec.IntValue pausePhase3Max;
    public final ModConfigSpec.DoubleValue approachStop;
    public final ModConfigSpec.DoubleValue approachGo;
    public final ModConfigSpec.DoubleValue walkSpeed;
    public final ModConfigSpec.DoubleValue rageWalkSpeed;
    public final ModConfigSpec.DoubleValue glideSpeed;
    public final ModConfigSpec.IntValue rageAccelTicks;
    public final ModConfigSpec.IntValue hiddenTicks;
    public final ModConfigSpec.IntValue lingerTicks;
    public final ModConfigSpec.DoubleValue mistSight;
    public final ModConfigSpec.DoubleValue sightCircleRadius;
    public final ModConfigSpec.DoubleValue coreDamageMultiplier;

    public VeilWardenConfig(ModConfigSpec.Builder builder) {
        builder.comment("The Veil Warden (seal warden of ring 1 to 2)").push("veilWarden");
        sweepDamage = builder.comment("Sword sweep damage, times attack damage").defineInRange("sweepDamage", 1.0, 0.0, 10.0);
        thrustDamage = builder.comment("Staff thrust damage, times attack damage").defineInRange("thrustDamage", 1.2, 0.0, 10.0);
        flashRadius = builder.comment("Reach of the lantern flash (needs line of sight)").defineInRange("flashRadius", 15.0, 2.0, 32.0);
        flashDamage = builder.comment("Flash damage, times attack damage").defineInRange("flashDamage", 0.35, 0.0, 10.0);
        flashBlindTicks = builder.comment("Ticks of blindness from the flash").defineInRange("flashBlindTicks", 40, 0, 200);
        flashCooldownTicks = builder.comment("Phase 1: ticks between two lantern flashes")
                .defineInRange("flashCooldownTicks", 200, 20, 2400);
        strikeDamage = builder.comment("Phase 2 strike out of the mist, times attack damage").defineInRange("strikeDamage", 1.2, 0.0, 10.0);
        slamRadius = builder.comment("Radius the phase 3 slam's shock runs out to").defineInRange("slamRadius", 4.5, 1.0, 12.0);
        slamDamage = builder.comment("Slam damage, times attack damage").defineInRange("slamDamage", 1.4, 0.0, 10.0);
        rearDamage = builder.comment("From phase 2: the rear sweep's damage, times attack damage")
                .defineInRange("rearDamage", 0.8, 0.0, 10.0);
        rearStrikeTicks = builder.comment("From phase 2: ticks a fighter must keep behind it before it sweeps back")
                .defineInRange("rearStrikeTicks", 40, 1, 600);
        underBladeShare = builder.comment("Its sword cuts: a fighter close in, under the blade, is caught by the arm and the hilt for",
                        "this share of the cut's damage (0: the blade passes over them)")
                .defineInRange("underBladeShare", 0.5, 0.0, 1.0);
        pausePhase1Min = builder.comment("Phase 1: ticks of rest after a blow, at least ...")
                .defineInRange("pausePhase1Min", 24, 0, 600);
        pausePhase1Max = builder.comment("... and at most").defineInRange("pausePhase1Max", 40, 0, 600);
        pausePhase3Min = builder.comment("Phase 3: ticks of rest after a blow or a string, at least ...")
                .defineInRange("pausePhase3Min", 8, 0, 600);
        pausePhase3Max = builder.comment("... and at most").defineInRange("pausePhase3Max", 20, 0, 600);
        approachStop = builder.comment("It stops walking up to its prey this near (blocks, middle to middle) ...")
                .defineInRange("approachStop", 4.5, 0.0, 32.0);
        approachGo = builder.comment("... and walks again only beyond this").defineInRange("approachGo", 6.0, 0.0, 32.0);
        walkSpeed = builder.comment("Phase 1: walking speed, times its movement speed")
                .defineInRange("walkSpeed", 1.6, 0.1, 5.0);
        rageWalkSpeed = builder.comment("Phase 3: walking speed, times its movement speed")
                .defineInRange("rageWalkSpeed", 1.85, 0.1, 5.0);
        glideSpeed = builder.comment("Phase 2: gliding after its prey while it lingers, times its movement speed")
                .defineInRange("glideSpeed", 0.35, 0.0, 5.0);
        rageAccelTicks = builder.comment("Phase 3: ticks from standing to full speed (phase 1: [wardens.veil] walkAccelTicks)")
                .defineInRange("rageAccelTicks", 6, 1, 100);
        hiddenTicks = builder.comment("Phase 2: ticks it stays gone in the mist").defineInRange("hiddenTicks", 40, 5, 400);
        lingerTicks = builder.comment("Phase 2: ticks it stays after a strike").defineInRange("lingerTicks", 50, 0, 400);
        mistSight = builder.comment("Phase 2: how far you see in the mist").defineInRange("mistSight", 3.0, 1.0, 32.0);
        sightCircleRadius = builder.comment("Phase 2: radius of the clear light round a seal pedestal")
                .defineInRange("sightCircleRadius", 5.0, 1.0, 16.0);
        coreDamageMultiplier = builder.comment("Phase 3: damage multiplier on the open core")
                .defineInRange("coreDamageMultiplier", 2.0, 1.0, 10.0);
        builder.pop();
    }
}
