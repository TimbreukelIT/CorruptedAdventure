package nl.timtoys.corruptedadventure.entity.dungeon;

import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Vanilla bodies for the placeholder enemies (D7 §6: no entity types of their own until the ring monsters are designed):
 * made without {@code finalizeSpawn}, so no random gear, no babies, no jockeys; standing where the encounter wants them.
 */
public final class PlaceholderBodies {
    private PlaceholderBodies() {
    }

    @Nullable
    public static <T extends Mob> T make(EntityType<T> type, ServerLevel level, Vec3 at, float yaw) {
        T mob = type.create(level);
        if (mob == null) {
            return null;
        }
        mob.moveTo(at.x, at.y, at.z, yaw, 0.0F);
        mob.setYHeadRot(yaw);
        mob.setYBodyRot(yaw);
        if (mob instanceof Zombie zombie) {
            zombie.setBaby(false);
            zombie.setCanBreakDoors(false);
        }
        set(mob, Attributes.SPAWN_REINFORCEMENTS_CHANCE, 0.0);
        return mob;
    }

    /** Max health (and full health). */
    public static void health(Mob mob, double health) {
        set(mob, Attributes.MAX_HEALTH, health);
        mob.setHealth((float) health);
    }

    /** Movement speed as a share of the body's own. */
    public static void speed(Mob mob, double factor) {
        AttributeInstance speed = mob.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed != null) {
            speed.setBaseValue(speed.getBaseValue() * factor);
        }
    }

    public static void set(Mob mob, Holder<Attribute> attribute, double value) {
        AttributeInstance instance = mob.getAttribute(attribute);
        if (instance != null) {
            instance.setBaseValue(value);
        }
    }
}
