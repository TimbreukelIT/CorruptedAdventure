package nl.timtoys.corruptedadventure.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * {@code [unbound_warden]}: the attacks and arena changes of The Unbound Warden, boundary 4-5
 * (fase-4-zegelwachters-concept.md). Health, armour, damage and the phase thresholds are the shared keys of the seal
 * wardens. Read live. Times in ticks, distances in blocks.
 */
public final class UnboundWardenConfig {
    public final ModConfigSpec.IntValue attackGapTicks;

    public final ModConfigSpec.IntValue sweepHitTicks;
    public final ModConfigSpec.DoubleValue sweepRange;
    public final ModConfigSpec.DoubleValue sweepDamageFactor;

    public final ModConfigSpec.IntValue chainThrowTicks;
    public final ModConfigSpec.DoubleValue chainRange;
    public final ModConfigSpec.DoubleValue chainPull;
    public final ModConfigSpec.DoubleValue chainDamageFactor;

    public final ModConfigSpec.IntValue mantleWarnTicks;
    public final ModConfigSpec.DoubleValue mantleReach;
    public final ModConfigSpec.DoubleValue mantleSpeed;
    public final ModConfigSpec.DoubleValue mantlePush;
    public final ModConfigSpec.DoubleValue mantleDamageFactor;
    public final ModConfigSpec.IntValue mantlePoisonTicks;

    public final ModConfigSpec.IntValue plateWindupTicks;
    public final ModConfigSpec.DoubleValue plateSpeed;
    public final ModConfigSpec.DoubleValue plateDamageFactor;

    public final ModConfigSpec.IntValue slamHitTicks;
    public final ModConfigSpec.DoubleValue slamRadius;
    public final ModConfigSpec.DoubleValue slamDamageFactor;

    public final ModConfigSpec.IntValue beamSwitchTicks;
    public final ModConfigSpec.DoubleValue beamHalfAngle;
    public final ModConfigSpec.DoubleValue beamDamageFactor;
    public final ModConfigSpec.DoubleValue lockDamageFactor;

    public final ModConfigSpec.IntValue mistDepth;
    public final ModConfigSpec.IntValue mistDepthRisen;
    public final ModConfigSpec.DoubleValue lowGravityFactor;

    public final ModConfigSpec.IntValue breakWarnTicks;
    public final ModConfigSpec.IntValue betweenBreakIntervalTicks;
    public final ModConfigSpec.IntValue socketFallIntervalTicks;
    public final ModConfigSpec.IntValue centreShrinkIntervalTicks;

    UnboundWardenConfig(ModConfigSpec.Builder builder) {
        builder.comment("The Unbound Warden, the seal warden of boundary 4-5").push("unbound_warden");
        attackGapTicks = builder.comment("Pause between two attacks").defineInRange("attackGapTicks", 30, 0, 1200);

        sweepHitTicks = builder.comment("Sword arc: ticks from its start to the blow (the animation lands at 28)")
                .defineInRange("sweepHitTicks", 28, 1, 200);
        sweepRange = builder.defineInRange("sweepRange", 11.0, 1.0, 40.0);
        sweepDamageFactor = builder.comment("Share of the attack damage").defineInRange("sweepDamageFactor", 1.0, 0.0, 10.0);

        chainThrowTicks = builder.comment("Chain throw: warning before the chain flies")
                .defineInRange("chainThrowTicks", 20, 6, 200);
        chainRange = builder.defineInRange("chainRange", 30.0, 4.0, 64.0);
        chainPull = builder.comment("Speed the caught are dragged with").defineInRange("chainPull", 1.4, 0.0, 4.0);
        chainDamageFactor = builder.defineInRange("chainDamageFactor", 0.4, 0.0, 10.0);

        mantleWarnTicks = builder.comment("Mantle wave: warning (1.5 s on the plate)").defineInRange("mantleWarnTicks", 30, 1, 200);
        mantleReach = builder.defineInRange("mantleReach", 26.0, 4.0, 48.0);
        mantleSpeed = builder.comment("Blocks the wave travels per tick").defineInRange("mantleSpeed", 0.9, 0.1, 4.0);
        mantlePush = builder.defineInRange("mantlePush", 1.25, 0.0, 4.0);
        mantleDamageFactor = builder.defineInRange("mantleDamageFactor", 0.5, 0.0, 10.0);
        mantlePoisonTicks = builder.defineInRange("mantlePoisonTicks", 60, 0, 1200);

        plateWindupTicks = builder.comment("Thrown plate (phase 2): warning").defineInRange("plateWindupTicks", 20, 1, 200);
        plateSpeed = builder.defineInRange("plateSpeed", 1.1, 0.2, 4.0);
        plateDamageFactor = builder.defineInRange("plateDamageFactor", 0.7, 0.0, 10.0);

        slamHitTicks = builder.comment("Slam from the pit (phase 3): ticks to the blow; the spot is fixed 10 ticks before")
                .defineInRange("slamHitTicks", 30, 12, 200);
        slamRadius = builder.defineInRange("slamRadius", 2.8, 0.5, 12.0);
        slamDamageFactor = builder.defineInRange("slamDamageFactor", 1.2, 0.0, 10.0);

        beamSwitchTicks = builder.comment("How long one pedestal's light rests on him before the next takes over")
                .defineInRange("beamSwitchTicks", 160, 20, 2400);
        beamHalfAngle = builder.comment("Degrees to either side of the beam from which a hit counts as in its light")
                .defineInRange("beamHalfAngle", 24.0, 1.0, 180.0);
        beamDamageFactor = builder.defineInRange("beamDamageFactor", 2.0, 1.0, 10.0);
        lockDamageFactor = builder.comment("Hits on the bared seal lock in phase 3")
                .defineInRange("lockDamageFactor", 2.0, 1.0, 10.0);

        mistDepth = builder.comment("Falling this far below the platforms throws you out to the forecourt")
                .defineInRange("mistDepth", 10, 2, 18);
        mistDepthRisen = builder.comment("The same once the mist has risen (phase 2 on)")
                .defineInRange("mistDepthRisen", 7, 2, 18);
        lowGravityFactor = builder.comment("Share of normal gravity for the fighters from phase 2 on")
                .defineInRange("lowGravityFactor", 0.55, 0.1, 1.0);

        breakWarnTicks = builder.comment("Warning before a piece of the arena falls (3 s on the plate)")
                .defineInRange("breakWarnTicks", 60, 1, 400);
        betweenBreakIntervalTicks = builder.comment("Phase 2: from one small platform to the next")
                .defineInRange("betweenBreakIntervalTicks", 100, 1, 2400);
        socketFallIntervalTicks = builder.comment("Phase 3: from one socket platform to the next")
                .defineInRange("socketFallIntervalTicks", 160, 1, 2400);
        centreShrinkIntervalTicks = builder.comment("Phase 3: from one ring of the centre platform to the next")
                .defineInRange("centreShrinkIntervalTicks", 200, 1, 2400);
        builder.pop();
    }
}
