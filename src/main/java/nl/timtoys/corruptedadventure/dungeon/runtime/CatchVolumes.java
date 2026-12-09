package nl.timtoys.corruptedadventure.dungeon.runtime;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.dungeon.plan.HearthSpec;
import org.jetbrains.annotations.Nullable;

/**
 * Decision 31: a fall into an abyss is no death. A player in one of the plan's catch volumes is put back at their last
 * seal hearth of this dungeon (or at the entry) with a few hearts less, never deadly, nothing lost.
 */
final class CatchVolumes {
    private CatchVolumes() {
    }

    static void check(DungeonInstance dungeon, ServerPlayer player) {
        if (player.isCreative() || player.isSpectator() || !player.isAlive() || !dungeon.inCatchVolume(player.blockPosition())) {
            return;
        }
        Target target = target(dungeon, player);
        if (target == null) {
            return;
        }
        ServerLevel level = dungeon.level();
        player.stopRiding();
        player.teleportTo(level, target.at().x, target.at().y, target.at().z, target.yaw(), 0.0F);
        player.setDeltaMovement(Vec3.ZERO);
        player.resetFallDistance();
        player.hurtMarked = true;
        float damage = (float) Math.min(ServerConfig.DUNGEONS.catchDamage.get(), player.getHealth() - 1.0F);
        if (damage > 0.0F) {
            player.invulnerableTime = 0;
            player.hurt(level.damageSources().generic(), damage);
        }
        level.playSound(null, player.blockPosition(), SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.PLAYERS, 0.8F, 1.2F);
        player.displayClientMessage(Component.translatable("message.corruptedadventure.dungeon.caught"), true);
    }

    private record Target(Vec3 at, float yaw) {
    }

    /** The player's hearth of this dungeon, else the entry mark, else its first hearth. */
    @Nullable
    private static Target target(DungeonInstance dungeon, ServerPlayer player) {
        DungeonCheckpoint checkpoint = Hearths.checkpoint(player);
        HearthSpec hearth = checkpoint.dungeon().equals(dungeon.id()) ? dungeon.hearth(checkpoint.hearth()) : null;
        if (hearth != null) {
            return new Target(Hearths.respawnPoint(dungeon, hearth), Hearths.respawnYaw(dungeon, hearth));
        }
        BlockPos entry = dungeon.plan().marks().get("entry");
        if (entry != null) {
            return new Target(Vec3.atBottomCenterOf(dungeon.site().world(entry)), dungeon.site().facing().toYRot());
        }
        if (!dungeon.plan().hearths().isEmpty()) {
            HearthSpec first = dungeon.plan().hearths().getFirst();
            return new Target(Hearths.respawnPoint(dungeon, first), Hearths.respawnYaw(dungeon, first));
        }
        return null;
    }
}
