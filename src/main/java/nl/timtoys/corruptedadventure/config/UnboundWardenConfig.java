package nl.timtoys.corruptedadventure.config;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * {@code [unbound_warden]}: the attacks and arena changes of The Unbound Warden, boundary 4-5
 * (fase-4-zegelwachters-concept.md). Health, armour, damage, turning and the phase thresholds are the shared keys of the
 * seal wardens; the attacks' ticks are those of their clips ({@code UnboundWardenMotion}). Read live. Times in ticks,
 * distances in blocks.
 */
public final class UnboundWardenConfig {
    public final ModConfigSpec.IntValue pausePhase1Min;
    public final ModConfigSpec.IntValue pausePhase1Max;
    public final ModConfigSpec.IntValue pausePhase2Min;
    public final ModConfigSpec.IntValue pausePhase2Max;
    public final ModConfigSpec.IntValue pausePhase3Min;
    public final ModConfigSpec.IntValue pausePhase3Max;
    public final ModConfigSpec.IntValue rearTicks;
    public final ModConfigSpec.DoubleValue driftStop;
    public final ModConfigSpec.DoubleValue driftGo;

    public final ModConfigSpec.DoubleValue sweepDamageFactor;

    public final ModConfigSpec.DoubleValue chainRange;
    public final ModConfigSpec.DoubleValue chainPull;
    public final ModConfigSpec.DoubleValue chainDamageFactor;

    public final ModConfigSpec.DoubleValue mantleReach;
    public final ModConfigSpec.DoubleValue mantleSpeed;
    public final ModConfigSpec.DoubleValue mantlePush;
    public final ModConfigSpec.DoubleValue mantleDamageFactor;
    public final ModConfigSpec.IntValue mantlePoisonTicks;

    public final ModConfigSpec.DoubleValue plateSpeed;
    public final ModConfigSpec.DoubleValue plateDamageFactor;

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
        pausePhase1Min = builder.comment("Ticks of rest after an attack (phase 1: single attacks), at least ...")
                .defineInRange("pausePhase1Min", 24, 0, 1200);
        pausePhase1Max = builder.comment("... and at most").defineInRange("pausePhase1Max", 40, 0, 1200);
        pausePhase2Min = builder.comment("Ticks of rest after an attack or a string in phase 2")
                .defineInRange("pausePhase2Min", 16, 0, 1200);
        pausePhase2Max = builder.defineInRange("pausePhase2Max", 30, 0, 1200);
        pausePhase3Min = builder.comment("Ticks of rest after an attack or a string in phase 3")
                .defineInRange("pausePhase3Min", 12, 0, 1200);
        pausePhase3Max = builder.defineInRange("pausePhase3Max", 24, 0, 1200);
        rearTicks = builder.comment("Phase 2: ticks a fighter must keep behind him before the mantle's wave answers")
                .defineInRange("rearTicks", 40, 1, 1200);
        driftStop = builder.comment("Phase 2: he stops drifting toward his prey this near (blocks, middle to middle; he coasts about 0.3 on,"
                        + " and his drifting sword arc comes down from 7.4 out) ...")
                .defineInRange("driftStandOffStop", 7.8, 0.0, 32.0);
        // New keys (were driftStop/driftGo, 4.5/7.0 and 6.5/8.5): a config file that has the old ones gets these defaults.
        driftGo = builder.comment("... and drifts again only beyond this").defineInRange("driftStandOffGo", 8.6, 0.0, 32.0);

        sweepDamageFactor = builder.comment("Sword arc: share of the attack damage").defineInRange("sweepDamageFactor", 1.0, 0.0, 10.0);

        chainRange = builder.defineInRange("chainRange", 40.0, 4.0, 64.0);
        chainPull = builder.comment("Speed the caught are dragged with").defineInRange("chainPull", 1.7, 0.0, 4.0);
        chainDamageFactor = builder.defineInRange("chainDamageFactor", 0.4, 0.0, 10.0);

        mantleReach = builder.defineInRange("mantleReach", 36.0, 4.0, 48.0);
        mantleSpeed = builder.comment("Blocks the wave travels per tick").defineInRange("mantleSpeed", 1.1, 0.1, 4.0);
        mantlePush = builder.defineInRange("mantlePush", 1.25, 0.0, 4.0);
        mantleDamageFactor = builder.defineInRange("mantleDamageFactor", 0.5, 0.0, 10.0);
        mantlePoisonTicks = builder.defineInRange("mantlePoisonTicks", 60, 0, 1200);

        plateSpeed = builder.defineInRange("plateSpeed", 1.3, 0.2, 4.0);
        plateDamageFactor = builder.defineInRange("plateDamageFactor", 0.7, 0.0, 10.0);

        slamRadius = builder.defineInRange("slamRadius", 3.5, 0.5, 12.0);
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
