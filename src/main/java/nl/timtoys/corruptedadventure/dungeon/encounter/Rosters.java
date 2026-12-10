package nl.timtoys.corruptedadventure.dungeon.encounter;

import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

/** The rosters by id ({@code EncounterSpec.roster}); registered from the mod constructor. */
public final class Rosters {
    private static final Map<String, Roster> BY_ID = new ConcurrentHashMap<>();

    private Rosters() {
    }

    public static void register(String id, Roster roster) {
        if (BY_ID.putIfAbsent(id, roster) != null) {
            throw new IllegalStateException("Roster " + id + " is registered twice");
        }
    }

    public static Optional<Roster> of(String id) {
        return Optional.ofNullable(BY_ID.get(id));
    }

    public static Set<String> ids() {
        return new TreeSet<>(BY_ID.keySet());
    }
}
