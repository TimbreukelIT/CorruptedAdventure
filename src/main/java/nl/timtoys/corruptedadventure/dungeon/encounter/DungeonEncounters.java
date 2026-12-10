package nl.timtoys.corruptedadventure.dungeon.encounter;

import net.neoforged.bus.api.IEventBus;
import nl.timtoys.corruptedadventure.dungeon.runtime.DungeonSystems;
import nl.timtoys.corruptedadventure.entity.dungeon.DungeonMobEvents;
import nl.timtoys.corruptedadventure.entity.dungeon.SampleRoster;
import nl.timtoys.corruptedadventure.entity.dungeon.veil.LanternBearerRoster;
import nl.timtoys.corruptedadventure.entity.dungeon.veil.VeilBrotherRoster;

/** The encounters of the seal dungeons (D7): the system in every dungeon, the rosters, the hooks of their mobs. */
public final class DungeonEncounters {
    private DungeonEncounters() {
    }

    public static void register(IEventBus gameBus) {
        Rosters.register(SampleRoster.ID, new SampleRoster());
        Rosters.register(VeilBrotherRoster.ID, new VeilBrotherRoster(false));
        Rosters.register(VeilBrotherRoster.STATUE_ID, new VeilBrotherRoster(true));
        Rosters.register(LanternBearerRoster.ID, new LanternBearerRoster());
        DungeonSystems.registerForAll(EncounterSystem::new);
        DungeonMobEvents.register(gameBus);
    }
}
