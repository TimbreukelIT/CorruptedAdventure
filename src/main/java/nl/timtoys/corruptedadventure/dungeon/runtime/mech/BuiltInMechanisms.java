package nl.timtoys.corruptedadventure.dungeon.runtime.mech;

import net.neoforged.bus.api.IEventBus;
import nl.timtoys.corruptedadventure.dungeon.runtime.Mechanisms;
import nl.timtoys.corruptedadventure.dungeon.runtime.anim.MechanismAnimator;

/** The generic mechanism types every dungeon can use; boundary-specific ones register their own. */
public final class BuiltInMechanisms {
    private BuiltInMechanisms() {
    }

    public static void register(IEventBus gameBus) {
        Mechanisms.register(SwapMechanism.TYPE, new SwapMechanism());
        Mechanisms.register(LeverMechanism.TYPE, new LeverMechanism());
        Mechanisms.register(ZoneTrigger.TYPE, new ZoneTrigger());
        Mechanisms.register(CrumbleMechanism.TYPE, new CrumbleMechanism());
        gameBus.addListener(LeverMechanism::onUse);
        MechanismAnimator.register(gameBus);
    }
}
