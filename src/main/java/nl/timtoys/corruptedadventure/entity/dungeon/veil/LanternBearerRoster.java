package nl.timtoys.corruptedadventure.entity.dungeon.veil;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.WitherSkeleton;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.DungeonEncounterConfig;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.dungeon.encounter.EncounterScaling;
import nl.timtoys.corruptedadventure.dungeon.encounter.Roster;
import nl.timtoys.corruptedadventure.entity.dungeon.DungeonGoals;
import nl.timtoys.corruptedadventure.entity.dungeon.KeepInSightGoal;
import nl.timtoys.corruptedadventure.entity.dungeon.Mistborn;
import nl.timtoys.corruptedadventure.entity.dungeon.PlaceholderBodies;
import org.jetbrains.annotations.Nullable;

/**
 * The First Lanternbearer ({@code "veil_lanternbearer"}), the miniboss of the chapter hall, placeholder: a tall wither
 * skeleton with a soul lantern (D7 §6 a), mistborn (in the mist only his lantern shows), with a boss bar. He does not
 * strike: his attack is the flash ({@link LanternFlashGoal}), and under its blindness he calls in veiled brothers
 * ({@link #summons()}, decided 2026-12-10); he walks until he sees his target within {@code keepRange}. One of him,
 * more health per extra player. Whether he comes back after a reset is the spec's {@code once} (D7 §6: once per
 * world); his brothers fade when he falls.
 */
public final class LanternBearerRoster implements Roster {
    public static final String ID = "veil_lanternbearer";
    public static final String TITLE = "encounter.corruptedadventure.veil_lanternbearer";

    @Override
    public int size(int points, int wave, int players) {
        return 1;
    }

    @Override
    @Nullable
    public Mob create(ServerLevel level, Vec3 at, float yaw, int wave, int players) {
        WitherSkeleton bearer = PlaceholderBodies.make(EntityType.WITHER_SKELETON, level, at, yaw);
        if (bearer == null) {
            return null;
        }
        DungeonEncounterConfig config = ServerConfig.DUNGEON_ENCOUNTERS;
        PlaceholderBodies.set(bearer, Attributes.SCALE, config.bearerScale.get());
        PlaceholderBodies.health(bearer, config.bearerHealth.get() * EncounterScaling.healthFactor(players));
        PlaceholderBodies.speed(bearer, config.bearerSpeedFactor.get());
        PlaceholderBodies.set(bearer, Attributes.KNOCKBACK_RESISTANCE, 0.6);
        bearer.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Items.SOUL_LANTERN));
        bearer.setCustomName(Component.translatable(TITLE));
        bearer.addTag(Mistborn.TAG);
        return bearer;
    }

    @Override
    public void attach(Mob mob) {
        DungeonGoals.reset(mob);
        mob.goalSelector.addGoal(DungeonGoals.SPECIAL_PRIORITY, new LanternFlashGoal(mob));
        mob.goalSelector.addGoal(DungeonGoals.ATTACK_PRIORITY,
                new KeepInSightGoal(mob, () -> ServerConfig.DUNGEON_ENCOUNTERS.bearerKeepRange.get()));
    }

    @Override
    public String summons() {
        return VeilBrotherRoster.ID;
    }

    @Override
    public Component bossTitle() {
        return Component.translatable(TITLE);
    }

    @Override
    public BossEvent.BossBarColor bossColor() {
        return BossEvent.BossBarColor.WHITE;
    }
}
