package nl.timtoys.corruptedadventure.entity.dungeon;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import org.jetbrains.annotations.Nullable;

/**
 * The mark of a mob that belongs to a dungeon encounter (D7): an entity tag, plus in its persistent data which dungeon,
 * encounter and roster it came from (all saved with the entity). Such a mob never despawns by itself, drops no items
 * (the vanilla experience stays) and never turns into something else; only its encounter removes it.
 */
public final class DungeonMob {
    public static final String TAG = "corruptedadventure.dungeon_mob";
    private static final String DATA = "corruptedadventure:dungeon_mob";
    private static final String SUMMONS = "summons";

    private DungeonMob() {
    }

    /** What the system needs to find a mob again: dungeon key, encounter id, roster id. */
    public record Mark(String dungeon, String encounter, String roster) {
    }

    public static boolean is(Entity entity) {
        return entity.getTags().contains(TAG);
    }

    /** Marks a new mob before it is added to the level. */
    public static void mark(Mob mob, Mark mark) {
        mob.addTag(TAG);
        CompoundTag data = new CompoundTag();
        data.putString("dungeon", mark.dungeon());
        data.putString("encounter", mark.encounter());
        data.putString("roster", mark.roster());
        mob.getPersistentData().put(DATA, data);
        mob.setPersistenceRequired();
        mob.setCanPickUpLoot(false);
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            mob.setDropChance(slot, 0.0F);
        }
    }

    /**
     * A dungeon mob asks its encounter for {@code count} more of its roster's summons (the encounter decides how many
     * fit the caps, and where). Asked again before the encounter saw it: the larger count stands.
     */
    public static void requestSummons(Mob mob, int count) {
        if (!is(mob) || count <= 0) {
            return;
        }
        CompoundTag data = mob.getPersistentData().getCompound(DATA);
        data.putInt(SUMMONS, Math.max(count, data.getInt(SUMMONS)));
        mob.getPersistentData().put(DATA, data);
    }

    /** The summons a mob asked for since the last call, or 0; the request is gone after. */
    public static int takeSummons(Mob mob) {
        CompoundTag data = mob.getPersistentData().getCompound(DATA);
        int count = data.getInt(SUMMONS);
        if (count > 0) {
            data.remove(SUMMONS);
        }
        return count;
    }

    @Nullable
    public static Mark mark(Entity entity) {
        if (!is(entity)) {
            return null;
        }
        CompoundTag data = entity.getPersistentData().getCompound(DATA);
        if (!data.contains("roster")) {
            return null;
        }
        return new Mark(data.getString("dungeon"), data.getString("encounter"), data.getString("roster"));
    }
}
