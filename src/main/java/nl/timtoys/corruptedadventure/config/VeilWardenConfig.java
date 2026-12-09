package nl.timtoys.corruptedadventure.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The numbers of The Veil Warden's own attacks and arena, on top of the shared warden settings. Damage is a multiple of
 * the warden's attack damage; the wind-up of each blow is fixed by its animation.
 */
public final class VeilWardenConfig {
    public final ModConfigSpec.DoubleValue sweepRadius;
    public final ModConfigSpec.DoubleValue sweepDamage;
    public final ModConfigSpec.DoubleValue thrustLength;
    public final ModConfigSpec.DoubleValue thrustDamage;
    public final ModConfigSpec.DoubleValue flashRadius;
    public final ModConfigSpec.DoubleValue flashDamage;
    public final ModConfigSpec.IntValue flashBlindTicks;
    public final ModConfigSpec.DoubleValue strikeDamage;
    public final ModConfigSpec.DoubleValue slamRadius;
    public final ModConfigSpec.DoubleValue slamDamage;
    public final ModConfigSpec.IntValue pauseTicks;
    public final ModConfigSpec.IntValue hiddenTicks;
    public final ModConfigSpec.IntValue lingerTicks;
    public final ModConfigSpec.DoubleValue mistSight;
    public final ModConfigSpec.DoubleValue sightCircleRadius;
    public final ModConfigSpec.DoubleValue coreDamageMultiplier;
    public final ModConfigSpec.DoubleValue ragePaceFactor;

    public VeilWardenConfig(ModConfigSpec.Builder builder) {
        builder.comment("The Veil Warden (seal warden of ring 1 to 2)").push("veilWarden");
        sweepRadius = builder.comment("Reach of the sword sweep in blocks").defineInRange("sweepRadius", 9.0, 2.0, 16.0);
        sweepDamage = builder.comment("Sweep damage, times attack damage").defineInRange("sweepDamage", 1.0, 0.0, 10.0);
        thrustLength = builder.comment("Reach of the staff thrust").defineInRange("thrustLength", 12.5, 2.0, 20.0);
        thrustDamage = builder.comment("Thrust damage, times attack damage").defineInRange("thrustDamage", 1.2, 0.0, 10.0);
        flashRadius = builder.comment("Reach of the lantern flash (needs line of sight)").defineInRange("flashRadius", 15.0, 2.0, 32.0);
        flashDamage = builder.comment("Flash damage, times attack damage").defineInRange("flashDamage", 0.35, 0.0, 10.0);
        flashBlindTicks = builder.comment("Ticks of blindness from the flash").defineInRange("flashBlindTicks", 40, 0, 200);
        strikeDamage = builder.comment("Phase 2 strike out of the mist, times attack damage").defineInRange("strikeDamage", 1.2, 0.0, 10.0);
        slamRadius = builder.comment("Radius of the phase 3 slam").defineInRange("slamRadius", 4.5, 1.0, 12.0);
        slamDamage = builder.comment("Slam damage, times attack damage").defineInRange("slamDamage", 1.4, 0.0, 10.0);
        pauseTicks = builder.comment("Ticks between two attacks").defineInRange("pauseTicks", 30, 0, 200);
        hiddenTicks = builder.comment("Phase 2: ticks it stays gone in the mist").defineInRange("hiddenTicks", 40, 5, 400);
        lingerTicks = builder.comment("Phase 2: ticks it stays after a strike").defineInRange("lingerTicks", 50, 0, 400);
        mistSight = builder.comment("Phase 2: how far you see in the mist").defineInRange("mistSight", 3.0, 1.0, 32.0);
        sightCircleRadius = builder.comment("Phase 2: radius of the clear light round a seal pedestal")
                .defineInRange("sightCircleRadius", 5.0, 1.0, 16.0);
        coreDamageMultiplier = builder.comment("Phase 3: damage multiplier on the open core")
                .defineInRange("coreDamageMultiplier", 2.0, 1.0, 10.0);
        ragePaceFactor = builder.comment("Phase 3: how much faster it moves and attacks again")
                .defineInRange("ragePaceFactor", 1.35, 1.0, 3.0);
        builder.pop();
    }
}
