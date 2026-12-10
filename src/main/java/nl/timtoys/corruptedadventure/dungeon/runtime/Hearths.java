package nl.timtoys.corruptedadventure.dungeon.runtime;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.portal.DimensionTransition;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerRespawnPositionEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.dungeon.plan.HearthSpec;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.registry.ModAttachments;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * The seal hearths (decision 33). Walking into a hearth's activation box makes it the player's checkpoint (sound,
 * flames, a line above the hotbar); right-clicking the hearth block says so again. Dying in the dungeon or its arena
 * brings them back at that hearth, while their own bed (or anchor) stays their spawn point for everything else. The
 * hearth forgets them once they are away from temple and dungeon for {@code checkpointLeaveSeconds}, or after their own
 * victory over the warden.
 */
public final class Hearths {
    /** The signal the seal hearth block fires when used ({@code DungeonSignals.fire}). */
    public static final String SIGNAL = "hearth";
    private static final int DEATH_MARGIN = 8;
    private static final Map<UUID, Long> AWAY_SINCE = new HashMap<>();

    private Hearths() {
    }

    static void register(IEventBus gameBus) {
        gameBus.addListener(Hearths::onRespawnPosition);
        gameBus.addListener(PlayerEvent.PlayerLoggedOutEvent.class, event -> AWAY_SINCE.remove(event.getEntity().getUUID()));
        gameBus.addListener(ServerStoppedEvent.class, event -> AWAY_SINCE.clear());
    }

    public static DungeonCheckpoint checkpoint(Player player) {
        return player.getData(ModAttachments.DUNGEON_CHECKPOINT);
    }

    public static void forget(Player player) {
        player.removeData(ModAttachments.DUNGEON_CHECKPOINT);
        AWAY_SINCE.remove(player.getUUID());
    }

    /** Makes {@code hearth} the player's checkpoint; with {@code announce} also when it already was. */
    public static void light(DungeonInstance dungeon, ServerPlayer player, HearthSpec hearth, boolean announce) {
        DungeonCheckpoint now = new DungeonCheckpoint(dungeon.id(), hearth.id());
        boolean changed = !now.equals(checkpoint(player));
        if (changed) {
            player.setData(ModAttachments.DUNGEON_CHECKPOINT, now);
            ServerLevel level = dungeon.level();
            BlockPos block = dungeon.site().world(hearth.block());
            level.playSound(null, block, SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, SoundSource.BLOCKS, 1.0F, 0.8F);
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, block.getX() + 0.5, block.getY() + 1.0, block.getZ() + 0.5,
                    24, 0.35, 0.5, 0.35, 0.02);
        }
        if (changed || announce) {
            player.displayClientMessage(Component.translatable("message.corruptedadventure.dungeon.hearth_lit"), true);
        }
    }

    public static Vec3 respawnPoint(DungeonInstance dungeon, HearthSpec hearth) {
        return Vec3.atBottomCenterOf(dungeon.site().world(hearth.respawn()));
    }

    /** The plan's yaw (0 = along local +Z) in the world. */
    public static float respawnYaw(DungeonInstance dungeon, HearthSpec hearth) {
        return hearth.yaw() + dungeon.site().facing().toYRot();
    }

    /** Every tick of an active dungeon: whoever stands in a hearth's activation box lights it. */
    static void tick(DungeonInstance dungeon, List<ServerPlayer> near) {
        for (HearthSpec hearth : dungeon.plan().hearths()) {
            BoundingBox box = dungeon.world(hearth.activate());
            for (ServerPlayer player : near) {
                if (!player.isSpectator() && player.isAlive() && box.isInside(player.blockPosition())) {
                    light(dungeon, player, hearth, false);
                }
            }
        }
    }

    /** The hearth block was used. */
    static void onSignal(DungeonInstance dungeon, BlockPos pos, ServerPlayer by) {
        for (HearthSpec hearth : dungeon.plan().hearths()) {
            if (dungeon.site().world(hearth.block()).equals(pos)) {
                light(dungeon, by, hearth, true);
                return;
            }
        }
    }

    /** The warden fell: who fought (and lived) is done with this dungeon's hearth. */
    static void forgetVictors(DungeonInstance dungeon, WardenArena arena) {
        for (ServerPlayer player : dungeon.level().getServer().getPlayerList().getPlayers()) {
            WardenArena.Fate fate = arena.fate(player.getUUID());
            if (fate != null && fate != WardenArena.Fate.DEAD && checkpoint(player).dungeon().equals(dungeon.id())) {
                forget(player);
            }
        }
    }

    /** Every {@code PRESENCE_TICKS}: checkpoints of players long enough away from temple and dungeon are forgotten. */
    static void checkAway(ServerLevel overworld, Dungeons dungeons, long now) {
        long limit = ServerConfig.DUNGEONS.checkpointLeaveSeconds.get() * 20L;
        for (ServerPlayer player : overworld.getServer().getPlayerList().getPlayers()) {
            DungeonCheckpoint checkpoint = checkpoint(player);
            if (checkpoint.isNone()) {
                AWAY_SINCE.remove(player.getUUID());
                continue;
            }
            DungeonInstance dungeon = dungeons.find(checkpoint.dungeon());
            // A dead player waits on the death screen where they fell (perhaps far below the dungeon): never away.
            boolean around = dungeon != null && player.level() == overworld
                    && (player.isDeadOrDying() || dungeon.isAround(player.blockPosition(), DungeonInstance.NEAR));
            if (around) {
                AWAY_SINCE.remove(player.getUUID());
            } else if (now - AWAY_SINCE.computeIfAbsent(player.getUUID(), uuid -> now) >= limit) {
                forget(player);
            }
        }
    }

    /** Died in the dungeon (or fell out below it) or in its temple: up again at the hearth; the bed is kept. */
    private static void onRespawnPosition(PlayerRespawnPositionEvent event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || event.isFromEndFight()) {
            return;
        }
        DungeonCheckpoint checkpoint = checkpoint(player);
        if (checkpoint.isNone() || !(player.level() instanceof ServerLevel level)) {
            return;
        }
        Dungeons dungeons = Dungeons.existing(level);
        DungeonInstance dungeon = dungeons == null ? null : dungeons.find(checkpoint.dungeon());
        HearthSpec hearth = dungeon == null ? null : dungeon.hearth(checkpoint.hearth());
        if (hearth == null || !diedThere(dungeon, player.blockPosition())) {
            return;
        }
        DimensionTransition original = event.getDimensionTransition();
        Vec3 at = respawnPoint(dungeon, hearth);
        event.setDimensionTransition(new DimensionTransition(level, at, Vec3.ZERO, respawnYaw(dungeon, hearth), 0.0F,
                original.missingRespawnBlock(), original.postDimensionTransition()));
        // copyOriginalSpawnPosition stays as vanilla decided: the bed or anchor remains the spawn point.
    }

    private static boolean diedThere(DungeonInstance dungeon, BlockPos pos) {
        BoundingBox bounds = dungeon.bounds();
        boolean belowOrIn = pos.getX() >= bounds.minX() - DEATH_MARGIN && pos.getX() <= bounds.maxX() + DEATH_MARGIN
                && pos.getZ() >= bounds.minZ() - DEATH_MARGIN && pos.getZ() <= bounds.maxZ() + DEATH_MARGIN
                && pos.getY() <= bounds.maxY() + DEATH_MARGIN;
        return belowOrIn || dungeon.isAround(pos, DEATH_MARGIN);
    }
}
