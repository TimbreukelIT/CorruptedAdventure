package nl.timtoys.corruptedadventure.dungeon.veil;

import nl.timtoys.corruptedadventure.dungeon.plan.DungeonBlueprints;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonSystems;
import nl.timtoys.corruptedadventure.dungeon.runtime.Mechanisms;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;

/**
 * Plugs De Onderkerk into the dungeon engine: its blueprint under {@link WardenKind#VEIL}, its own mechanisms and its
 * system.
 */
public final class VeilDungeon {
    private VeilDungeon() {
    }

    public static void register() {
        DungeonBlueprints.register(WardenKind.VEIL, VeilDungeonBlueprint.INSTANCE);
        Mechanisms.register(VeilLampMechanism.TYPE, new VeilLampMechanism());
        DungeonSystems.register(WardenKind.VEIL, VeilDungeonSystem::new);
    }
}
