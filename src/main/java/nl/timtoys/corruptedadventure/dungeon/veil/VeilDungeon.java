package nl.timtoys.corruptedadventure.dungeon.veil;

import nl.timtoys.corruptedadventure.dungeon.plan.DungeonBlueprints;
import nl.timtoys.corruptedadventure.dungeon.runtime.Mechanisms;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;

/** Plugs De Onderkerk into the dungeon engine: its blueprint under {@link WardenKind#VEIL} and its own mechanisms. */
public final class VeilDungeon {
    private VeilDungeon() {
    }

    public static void register() {
        DungeonBlueprints.register(WardenKind.VEIL, VeilDungeonBlueprint.INSTANCE);
        Mechanisms.register(VeilLampMechanism.TYPE, new VeilLampMechanism());
    }
}
