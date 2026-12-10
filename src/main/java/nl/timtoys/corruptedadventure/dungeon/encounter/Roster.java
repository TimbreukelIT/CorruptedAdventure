package nl.timtoys.corruptedadventure.dungeon.encounter;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.BossEvent;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The enemies of an encounter ({@code EncounterSpec.roster}, registered in {@link Rosters}): how many a wave brings and
 * what one of them is. The encounter system adds, marks, counts and removes them; a roster only makes and arms them.
 */
public interface Roster {
    /** How many mobs wave {@code wave} (from 0) brings for {@code players} (at least 1) with {@code points} spawn points. */
    int size(int points, int wave, int players);

    /**
     * A new mob standing at {@code at}, facing {@code yaw}, with its attributes, equipment and tags, not yet in the level;
     * null if it cannot be made.
     */
    @Nullable
    Mob create(ServerLevel level, Vec3 at, float yaw, int wave, int players);

    /** Its goals, every time it joins the level (goals are not saved). */
    void attach(Mob mob);

    /** A miniboss shows a boss bar with this title to the players fighting it; null for none. */
    @Nullable
    default Component bossTitle() {
        return null;
    }

    default BossEvent.BossBarColor bossColor() {
        return BossEvent.BossBarColor.WHITE;
    }

    /**
     * Its first wave already stands at the spawn points before the encounter starts, as statues (no AI, unharmed), and
     * wakes when it starts.
     */
    default boolean dormant() {
        return false;
    }

    /**
     * The roster this one's mobs call in ({@link nl.timtoys.corruptedadventure.entity.dungeon.DungeonMob#requestSummons}),
     * or null. Summons belong to the run (caps, reset, sweep) but not to a wave, and fade when no summoner is left.
     */
    @Nullable
    default String summons() {
        return null;
    }
}
