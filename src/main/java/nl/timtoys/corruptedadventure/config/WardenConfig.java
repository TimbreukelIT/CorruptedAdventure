package nl.timtoys.corruptedadventure.config;

import net.neoforged.neoforge.common.ModConfigSpec;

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
        builder.pop();
    }

    /** The health shares at which phase 2, 3, ... start. */
    public List<? extends Double> phaseShares() {
        return phaseShares.get();
    }
}
