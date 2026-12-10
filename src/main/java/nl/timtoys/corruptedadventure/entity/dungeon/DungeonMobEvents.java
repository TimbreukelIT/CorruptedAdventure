package nl.timtoys.corruptedadventure.entity.dungeon;

import net.minecraft.world.entity.Mob;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import nl.timtoys.corruptedadventure.dungeon.encounter.Rosters;

/**
 * The game-bus hooks of dungeon enemies (server side): their goals come back every time they join the level (goals
 * are not saved, so a mob loaded with its chunk would otherwise be a plain zombie again); they drop no items (the vanilla
 * experience stays: decision D7 §6, drops a); they never turn into something else (a zombie under water into a drowned);
 * and the mistborn rule.
 */
public final class DungeonMobEvents {
    private DungeonMobEvents() {
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener(EntityJoinLevelEvent.class, DungeonMobEvents::onJoin);
        gameBus.addListener(LivingDropsEvent.class, event -> {
            if (DungeonMob.is(event.getEntity())) {
                event.setCanceled(true);
            }
        });
        gameBus.addListener(LivingConversionEvent.Pre.class, event -> {
            if (DungeonMob.is(event.getEntity())) {
                event.setConversionTimer(600);
                event.setCanceled(true);
            }
        });
        gameBus.addListener(LivingIncomingDamageEvent.class, Mistborn::onIncomingDamage);
    }

    /** Goal reattach: the roster named in the mark gives the mob its goals again. */
    private static void onJoin(EntityJoinLevelEvent event) {
        if (event.getLevel().isClientSide() || !(event.getEntity() instanceof Mob mob)) {
            return;
        }
        DungeonMob.Mark mark = DungeonMob.mark(mob);
        if (mark != null) {
            Rosters.of(mark.roster()).ifPresent(roster -> roster.attach(mob));
        }
    }
}
