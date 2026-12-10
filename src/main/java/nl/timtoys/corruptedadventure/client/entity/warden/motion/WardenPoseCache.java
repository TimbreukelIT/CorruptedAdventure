package nl.timtoys.corruptedadventure.client.entity.warden.motion;

import it.unimi.dsi.fastutil.ints.Int2ObjectMap;
import it.unimi.dsi.fastutil.ints.Int2ObjectOpenHashMap;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenRig;

/**
 * The client's motion state per warden ({@link WardenPose}), by entity id (MOTION MB-9): the baked model is shared by
 * every warden of a kind, so the state cannot live on it. Forgotten when the warden leaves the client's level, when the
 * level goes and on logout; a pose not drawn for {@link #FORGET_TICKS} is swept away as well. Render thread only.
 */
public final class WardenPoseCache {
    private static final int SWEEP_TICKS = 100;
    private static final int FORGET_TICKS = 600;
    private static final Int2ObjectMap<WardenPose> POSES = new Int2ObjectOpenHashMap<>();
    private static long clientTicks;

    private WardenPoseCache() {
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener((EntityLeaveLevelEvent event) -> {
            if (event.getLevel().isClientSide() && event.getEntity() instanceof SealWarden) {
                POSES.remove(event.getEntity().getId());
            }
        });
        gameBus.addListener((LevelEvent.Unload event) -> {
            if (event.getLevel().isClientSide()) {
                POSES.clear();
            }
        });
        gameBus.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> POSES.clear());
        gameBus.addListener((ClientTickEvent.Post event) -> sweep());
    }

    /** The state of {@code warden}, new when it has none yet or its renderer's rig changed. */
    static WardenPose pose(SealWarden warden, WardenRig rig) {
        WardenPose pose = POSES.get(warden.getId());
        if (pose == null || pose.rig() != rig) {
            pose = new WardenPose(rig);
            POSES.put(warden.getId(), pose);
        }
        pose.seen(clientTicks);
        return pose;
    }

    private static void sweep() {
        clientTicks++;
        if (clientTicks % SWEEP_TICKS == 0) {
            POSES.values().removeIf(pose -> clientTicks - pose.lastSeen() > FORGET_TICKS);
        }
    }
}
