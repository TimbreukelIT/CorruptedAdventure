package nl.timtoys.corruptedadventure.dungeon.runtime;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** The mechanism types by name ({@code MechanismSpec.type}), registered from the mod constructor. */
public final class Mechanisms {
    private static final Map<String, Mechanism> TYPES = new ConcurrentHashMap<>();

    private Mechanisms() {
    }

    public static void register(String type, Mechanism mechanism) {
        TYPES.put(type, mechanism);
    }

    public static Optional<Mechanism> of(String type) {
        return Optional.ofNullable(TYPES.get(type));
    }
}
