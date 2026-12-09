package nl.timtoys.corruptedadventure.config;

import net.neoforged.neoforge.common.ModConfigSpec;
import nl.timtoys.corruptedadventure.entity.warden.motion.TurnRates;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenGait;

import java.util.List;

/** The shared numbers of one seal warden ({@code [wardens.<name>]}); its attacks have blocks of their own. */
public final class WardenConfig {
    public final ModConfigSpec.DoubleValue baseHealth;
    public final ModConfigSpec.DoubleValue healthPerExtraPlayer;
    public final ModConfigSpec.DoubleValue armor;
    public final ModConfigSpec.DoubleValue movementSpeed;
    public final ModConfigSpec.DoubleValue attackDamage;
    public final ModConfigSpec.IntValue experience;
    private final ModConfigSpec.ConfigValue<List<? extends Double>> phaseShares;
    public final ModConfigSpec.DoubleValue turnApproach;
    public final ModConfigSpec.DoubleValue turnTrack;
    public final ModConfigSpec.DoubleValue turnRecovery;
    public final ModConfigSpec.DoubleValue turnAccel;
    public final ModConfigSpec.IntValue walkAccelTicks;
    public final ModConfigSpec.IntValue walkDecelTicks;
    public final ModConfigSpec.DoubleValue standOffStop;
    public final ModConfigSpec.DoubleValue standOffGo;

    public record Defaults(double baseHealth, double armor, double movementSpeed, double attackDamage, int experience,
                           List<Double> phaseShares) {
    }

    WardenConfig(ModConfigSpec.Builder builder, String name, Defaults defaults) {
        builder.push(name);
        baseHealth = builder.comment("Max health with one fighter.")
                .defineInRange("baseHealth", defaults.baseHealth(), 1.0, 10000.0);
        healthPerExtraPlayer = builder.comment("Extra max health per further fighter, as a part of baseHealth.")
                .defineInRange("healthPerExtraPlayer", 0.5, 0.0, 10.0);
        armor = builder.comment("Armor points.").defineInRange("armor", defaults.armor(), 0.0, 30.0);
        movementSpeed = builder.comment("Movement speed attribute (a zombie has 0.23).")
                .defineInRange("movementSpeed", defaults.movementSpeed(), 0.0, 1.0);
        attackDamage = builder.comment("Damage (half hearts) of its main attack, before armor.")
                .defineInRange("attackDamage", defaults.attackDamage(), 0.0, 100.0);
        experience = builder.comment("Experience for each player who gets the credit.")
                .defineInRange("experience", defaults.experience(), 0, 100000);
        phaseShares = builder.comment("Health shares (falling, between 0 and 1) at which the next phase starts.")
                .defineList("phaseShares", defaults.phaseShares(), () -> 0.5,
                        value -> value instanceof Double share && share > 0.0 && share < 1.0);
        TurnRates turn = TurnRates.STANDARD;
        turnApproach = builder.comment("Degrees a tick it turns while it walks (a warden may change it per phase).")
                .defineInRange("turnApproach", (double) turn.approach(), 0.5, 45.0);
        turnTrack = builder.comment("Degrees a tick it follows its target during an attack's tell, until the lock.")
                .defineInRange("turnTrack", (double) turn.track(), 0.0, 45.0);
        turnRecovery = builder.comment("Degrees a tick it turns while it stands or recovers.")
                .defineInRange("turnRecovery", (double) turn.recovery(), 0.0, 45.0);
        turnAccel = builder.comment("The most its turning speed changes in a tick (degrees a tick, a tick).")
                .defineInRange("turnAccel", (double) turn.accel(), 0.1, 45.0);
        WardenGait gait = WardenGait.STANDARD;
        walkAccelTicks = builder.comment("Ticks from standing to full walking speed.")
                .defineInRange("walkAccelTicks", gait.accelTicks(), 1, 100);
        walkDecelTicks = builder.comment("Ticks from full speed to standing when it stops walking.")
                .defineInRange("walkDecelTicks", gait.decelTicks(), 1, 100);
        standOffStop = builder.comment("It stops walking at its target this near (blocks, middle to middle) ...")
                .defineInRange("standOffStop", gait.stopRange(), 0.0, 64.0);
        standOffGo = builder.comment("... and walks again only beyond this (at least standOffStop).")
                .defineInRange("standOffGo", gait.goRange(), 0.0, 64.0);
        builder.pop();
    }

    /** Its turning speeds from the config (MOTION MB-2). */
    public TurnRates turnRates() {
        return new TurnRates(turnApproach.get().floatValue(), turnTrack.get().floatValue(), turnRecovery.get().floatValue(),
                turnAccel.get().floatValue());
    }

    /** Its walk from the config (MOTION MB-4); it walks, a warden that floats sets {@link WardenGait#gliding}. */
    public WardenGait gait() {
        WardenGait standard = WardenGait.STANDARD;
        double stop = standOffStop.get();
        return new WardenGait(turnApproach.get().floatValue(), walkAccelTicks.get(), walkDecelTicks.get(),
                standard.turnFirstDeg(), stop, Math.max(stop, standOffGo.get()), false);
    }

    /** The health shares at which phase 2, 3, ... start. */
    public List<? extends Double> phaseShares() {
        return phaseShares.get();
    }
}
