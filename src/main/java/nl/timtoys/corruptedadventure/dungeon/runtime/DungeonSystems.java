package nl.timtoys.corruptedadventure.dungeon.runtime;

import nl.timtoys.corruptedadventure.entity.warden.WardenKind;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Which systems each dungeon runs, registered from the mod constructor. Contract (D1·0): the runtime (D4) creates the
 * instances.
 */
public final class DungeonSystems {
    private static final Map<WardenKind, List<Supplier<DungeonSystem>>> BY_KIND = new EnumMap<>(WardenKind.class);
    private static final List<Supplier<DungeonSystem>> FOR_ALL = new ArrayList<>();

    private DungeonSystems() {
    }

    public static synchronized void register(WardenKind kind, Supplier<DungeonSystem> factory) {
        BY_KIND.computeIfAbsent(kind, k -> new ArrayList<>()).add(factory);
    }

    public static synchronized void registerForAll(Supplier<DungeonSystem> factory) {
        FOR_ALL.add(factory);
    }

    /** New instances of every system of {@code kind}: the shared ones first, in the order they were registered. */
    public static synchronized List<DungeonSystem> create(WardenKind kind) {
        List<DungeonSystem> systems = new ArrayList<>();
        FOR_ALL.forEach(factory -> systems.add(factory.get()));
        BY_KIND.getOrDefault(kind, List.of()).forEach(factory -> systems.add(factory.get()));
        return systems;
    }
}
