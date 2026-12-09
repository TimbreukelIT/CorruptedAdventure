package nl.timtoys.corruptedadventure.dungeon.plan;

import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.temple.WardenSite;

import java.util.Map;

/**
 * Where a dungeon hangs: the temple's site (its local frame is the dungeon's) and the temple's openings by name
 * ({@code "entry"}, {@code "arena"}, {@code "exit"}).
 */
public record DungeonSite(WardenKind kind, WardenSite anchor, Map<String, Port> ports) {
    public DungeonSite {
        ports = Map.copyOf(ports);
    }
}
