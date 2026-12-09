package nl.timtoys.corruptedadventure.dungeon.protect;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityTeleportEvent;
import nl.timtoys.corruptedadventure.temple.TempleProtection;

/**
 * Decision 37: no ender pearl, chorus fruit or enderman/shulker hop into, out of or within a protected dungeon or temple,
 * so no closed gate or puzzle is skipped. Creative players may.
 */
public final class DungeonTeleportGuard {
    private DungeonTeleportGuard() {
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener(DungeonTeleportGuard::onPearl);
        gameBus.addListener(DungeonTeleportGuard::onChorus);
        gameBus.addListener(DungeonTeleportGuard::onEnderEntity);
    }

    private static void onPearl(EntityTeleportEvent.EnderPearl event) {
        guard(event, event.getPlayer());
    }

    private static void onChorus(EntityTeleportEvent.ChorusFruit event) {
        guard(event, event.getEntityLiving());
    }

    private static void onEnderEntity(EntityTeleportEvent.EnderEntity event) {
        guard(event, event.getEntityLiving());
    }

    private static void guard(EntityTeleportEvent event, Entity entity) {
        if (!(entity.level() instanceof ServerLevel level) || entity instanceof Player player && player.isCreative()) {
            return;
        }
        if (blocked(level, event.getPrev(), event.getTarget())) {
            event.setCanceled(true);
            if (entity instanceof Player player) {
                player.displayClientMessage(Component.translatable("message.corruptedadventure.dungeon.no_teleport"), true);
            }
        }
    }

    /** Whether a hop from {@code from} to {@code to} starts or ends in a protected temple or dungeon. */
    public static boolean blocked(ServerLevel level, Vec3 from, Vec3 to) {
        return TempleProtection.isProtected(level, BlockPos.containing(from))
                || TempleProtection.isProtected(level, BlockPos.containing(to));
    }
}
