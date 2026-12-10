package nl.timtoys.corruptedadventure.client.entity.warden;

import net.neoforged.bus.api.IEventBus;
import nl.timtoys.corruptedadventure.client.entity.warden.fx.WardenFxClient;
import nl.timtoys.corruptedadventure.client.entity.warden.fx.WardenShake;
import nl.timtoys.corruptedadventure.client.entity.warden.motion.WardenPoseCache;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenFx;

/** The client side of the wardens' motion kit (MOTION MB-9 to MB-11): the camera shake, the pose cache and the fx. */
public final class WardenMotionClient {
    private WardenMotionClient() {
    }

    /** Registers the listeners and returns the fx to set as {@link WardenFx}. */
    public static WardenFx register(IEventBus gameBus) {
        WardenShake.register(gameBus);
        WardenPoseCache.register(gameBus);
        return new WardenFxClient();
    }
}
