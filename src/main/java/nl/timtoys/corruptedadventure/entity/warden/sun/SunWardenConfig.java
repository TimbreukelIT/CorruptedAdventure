package nl.timtoys.corruptedadventure.entity.warden.sun;

import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * The Sun Warden's own numbers (server config); health, armor, speed and the glaive's damage (sweeps, lunge, rear
 * strike) are the shared ones.
 */
public final class SunWardenConfig {
    public static ModConfigSpec.IntValue PAUSE_PHASE_1_MIN;
    public static ModConfigSpec.IntValue PAUSE_PHASE_1_MAX;
    public static ModConfigSpec.IntValue PAUSE_PHASE_2_MIN;
    public static ModConfigSpec.IntValue PAUSE_PHASE_2_MAX;
    public static ModConfigSpec.IntValue PAUSE_PHASE_3_MIN;
    public static ModConfigSpec.IntValue PAUSE_PHASE_3_MAX;
    public static ModConfigSpec.IntValue REAR_TICKS;
    public static ModConfigSpec.DoubleValue APPROACH_STOP;
    public static ModConfigSpec.DoubleValue APPROACH_GO;
    public static ModConfigSpec.DoubleValue THROW_DAMAGE;
    public static ModConfigSpec.DoubleValue SPIKE_DAMAGE;
    public static ModConfigSpec.IntValue STORM_CALL_COOLDOWN;
    public static ModConfigSpec.IntValue DEW_STUN_TICKS;
    public static ModConfigSpec.IntValue DEW_CALM_TICKS;
    public static ModConfigSpec.DoubleValue DUNE_SPEED;
    public static ModConfigSpec.DoubleValue STORM_START;
    public static ModConfigSpec.DoubleValue STORM_END;
    public static ModConfigSpec.IntValue STORM_CLOSE_SECONDS;
    public static ModConfigSpec.DoubleValue STORM_DAMAGE;
    public static ModConfigSpec.DoubleValue HEART_MULTIPLIER;

    private SunWardenConfig() {
    }

    public static void define(ModConfigSpec.Builder builder) {
        builder.comment("The Sun Warden (seal 2): attacks and arena").push("sunWardenFight");
        PAUSE_PHASE_1_MIN = builder.comment("Ticks of rest after an attack (phase 1: single blows), at least ...")
                .defineInRange("pausePhase1Min", 24, 0, 600);
        PAUSE_PHASE_1_MAX = builder.comment("... and at most").defineInRange("pausePhase1Max", 40, 0, 600);
        PAUSE_PHASE_2_MIN = builder.comment("Ticks of rest after an attack or a string in phase 2")
                .defineInRange("pausePhase2Min", 16, 0, 600);
        PAUSE_PHASE_2_MAX = builder.defineInRange("pausePhase2Max", 30, 0, 600);
        PAUSE_PHASE_3_MIN = builder.comment("Ticks of rest after an attack or a string in phase 3")
                .defineInRange("pausePhase3Min", 8, 0, 600);
        PAUSE_PHASE_3_MAX = builder.defineInRange("pausePhase3Max", 20, 0, 600);
        REAR_TICKS = builder.comment("From phase 2: ticks a fighter must keep behind it before it strikes back")
                .defineInRange("rearStrikeTicks", 40, 1, 600);
        APPROACH_STOP = builder.comment("It stops walking up to its prey this near (blocks); its sweep reaches about 10. "
                        + "Used instead of [wardens.sun] standOffStop/standOffGo")
                .defineInRange("approachStop", 7.0, 0.0, 32.0);
        APPROACH_GO = builder.comment("... and walks again only beyond this")
                .defineInRange("approachGo", 10.0, 0.0, 32.0);
        THROW_DAMAGE = builder.defineInRange("sandFistDamage", 9.0, 0.0, 100.0);
        SPIKE_DAMAGE = builder.defineInRange("sandSpikeDamage", 10.0, 0.0, 100.0);
        STORM_CALL_COOLDOWN = builder.comment("Ticks between two storm calls (phase 2 and 3)")
                .defineInRange("stormCallCooldownTicks", 360, 20, 6000);
        DEW_STUN_TICKS = builder.comment("A touched seal pedestal's dew wave stuns it this long")
                .defineInRange("dewStunTicks", 80, 0, 600);
        DEW_CALM_TICKS = builder.comment("No new dunes for this long after a dew wave")
                .defineInRange("dewCalmTicks", 200, 0, 2400);
        DUNE_SPEED = builder.comment("Blocks per second the dunes slide")
                .defineInRange("duneSpeed", 1.6, 0.0, 10.0);
        STORM_START = builder.comment("Storm wall radius at the start of phase 3, as a share of the floor's radius")
                .defineInRange("stormStartShare", 0.97, 0.3, 1.0);
        STORM_END = builder.defineInRange("stormEndShare", 0.52, 0.2, 1.0);
        STORM_CLOSE_SECONDS = builder.comment("Seconds the phase 3 storm wall takes to close in")
                .defineInRange("stormCloseSeconds", 45, 1, 600);
        STORM_DAMAGE = builder.comment("Damage per second outside the storm wall")
                .defineInRange("stormDamage", 4.0, 0.0, 100.0);
        HEART_MULTIPLIER = builder.comment("Damage factor on the seal heart while it lies bare")
                .defineInRange("heartMultiplier", 2.0, 1.0, 10.0);
        builder.pop();
    }
}
