package nl.timtoys.corruptedadventure.entity.warden.unbound;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArenas;
import nl.timtoys.corruptedadventure.temple.unbound.ChainedPitLayout;
import nl.timtoys.corruptedadventure.temple.unbound.ChainedPitTemple;

/**
 * Falling into The Chained Pit does not kill: whoever drops into the mist is set down on the forecourt, with their
 * items. A fighter is then out of this fight but keeps the credit. Holds with the warden asleep too, so it does not
 * hang on the entity.
 */
public final class UnboundPitRules {
    private UnboundPitRules() {
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener(UnboundPitRules::onPlayerTick);
    }

    private static void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.serverLevel().dimension() == Level.OVERWORLD) {
            apply(player);
        }
    }

    /** Throws the player out if they are down in a pit's mist. */
    public static void apply(ServerPlayer player) {
        if (player.isSpectator() || player.isCreative() || !player.isAlive()) {
            return;
        }
        ServerLevel level = player.serverLevel();
        for (WardenArena arena : WardenArenas.of(level).all()) {
            if (arena.temple() instanceof ChainedPitTemple && inMist(arena, player.position())) {
                throwOut(level, arena, player);
                return;
            }
        }
    }

    private static boolean inMist(WardenArena arena, Vec3 position) {
        Vec3 local = arena.site().local(position);
        float synced = arena.value(UnboundWarden.VALUE_MIST_DEPTH);
        double depth = synced > 0 ? synced : ServerConfig.UNBOUND_WARDEN.mistDepth.get();
        return local.y < -depth && local.x * local.x + local.z * local.z <= ChainedPitLayout.PIT_RADIUS * ChainedPitLayout.PIT_RADIUS;
    }

    private static void throwOut(ServerLevel level, WardenArena arena, ServerPlayer player) {
        if (arena.isFighting() && arena.fate(player.getUUID()) == WardenArena.Fate.FIGHTING) {
            arena.eject(level, player);
        } else {
            Vec3 exit = arena.exit();
            player.stopRiding();
            player.teleportTo(exit.x, exit.y, exit.z);
            player.setDeltaMovement(Vec3.ZERO);
            player.resetFallDistance();
            player.hurtMarked = true;
        }
        level.playSound(null, player.blockPosition(), SoundEvents.CHORUS_FRUIT_TELEPORT, SoundSource.PLAYERS, 1.0F, 0.5F);
    }
}
