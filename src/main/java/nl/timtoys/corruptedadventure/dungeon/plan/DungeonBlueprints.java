package nl.timtoys.corruptedadventure.dungeon.plan;

import nl.timtoys.corruptedadventure.entity.warden.WardenKind;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

/** The blueprint of each boundary that has a dungeon. A boundary stream registers its own from the mod constructor. */
public final class DungeonBlueprints {
    private static final Map<WardenKind, DungeonBlueprint> BLUEPRINTS = new ConcurrentHashMap<>();

    private DungeonBlueprints() {
    }

    public static void register(WardenKind kind, DungeonBlueprint blueprint) {
        BLUEPRINTS.put(kind, blueprint);
    }

    public static Optional<DungeonBlueprint> of(WardenKind kind) {
        return Optional.ofNullable(BLUEPRINTS.get(kind));
    }
}
