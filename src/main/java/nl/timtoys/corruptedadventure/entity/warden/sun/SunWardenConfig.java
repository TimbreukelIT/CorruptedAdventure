package nl.timtoys.corruptedadventure.entity.warden.sun;

import net.neoforged.neoforge.common.ModConfigSpec;

/** The Sun Warden's own numbers (server config); health, armor, speed and the sweep's damage are the shared ones. */
public final class SunWardenConfig {
    public static ModConfigSpec.IntValue ATTACK_PAUSE;
    public static ModConfigSpec.DoubleValue SWEEP_REACH;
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
        ATTACK_PAUSE = builder.comment("Ticks between two attacks (two thirds of it in phase 3)")
                .defineInRange("attackPauseTicks", 30, 0, 600);
        SWEEP_REACH = builder.defineInRange("sweepReach", 14.0, 4.0, 24.0);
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
