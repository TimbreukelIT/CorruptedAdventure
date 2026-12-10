package nl.timtoys.corruptedadventure.entity.dungeon.veil;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.DungeonEncounterConfig;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.dungeon.encounter.Roster;
import nl.timtoys.corruptedadventure.entity.dungeon.DungeonGoals;
import nl.timtoys.corruptedadventure.entity.dungeon.Mistborn;
import nl.timtoys.corruptedadventure.entity.dungeon.PlaceholderBodies;
import nl.timtoys.corruptedadventure.entity.dungeon.TelegraphedMeleeGoal;
import org.jetbrains.annotations.Nullable;

/**
 * The veiled brothers of the Undercroft ({@code "veil_brother"}), placeholder: a zombie body (D7 §6 a), slow, mistborn,
 * with the announced blow; one per spawn point, one more per extra player; no reinforcements, no doors, no items. The
 * statue variant ({@code "veil_brother_statue"}, the foot of the tower) already stands still in its niche before the
 * encounter and wakes when it starts. The real body follows after the sparring on the ring monsters (backlog).
 */
public final class VeilBrotherRoster implements Roster {
    public static final String ID = "veil_brother";
    public static final String STATUE_ID = "veil_brother_statue";

    private final boolean statue;

    public VeilBrotherRoster(boolean statue) {
        this.statue = statue;
    }

    @Override
    public int size(int points, int wave, int players) {
        return points + Math.max(0, players - 1);
    }

    @Override
    @Nullable
    public Mob create(ServerLevel level, Vec3 at, float yaw, int wave, int players) {
        Zombie brother = PlaceholderBodies.make(EntityType.ZOMBIE, level, at, yaw);
        if (brother == null) {
            return null;
        }
        DungeonEncounterConfig config = ServerConfig.DUNGEON_ENCOUNTERS;
        PlaceholderBodies.health(brother, config.brotherHealth.get());
        PlaceholderBodies.speed(brother, config.brotherSpeedFactor.get());
        brother.addTag(Mistborn.TAG);
        return brother;
    }

    @Override
    public void attach(Mob mob) {
        DungeonGoals.reset(mob);
        mob.goalSelector.addGoal(DungeonGoals.ATTACK_PRIORITY, new TelegraphedMeleeGoal(mob, VeilBrotherRoster::blow));
    }

    @Override
    public boolean dormant() {
        return statue;
    }

    /** The brothers' blow: a short glow of the hood, then the strike. */
    public static TelegraphedMeleeGoal.Numbers blow() {
        DungeonEncounterConfig config = ServerConfig.DUNGEON_ENCOUNTERS;
        return new TelegraphedMeleeGoal.Numbers(config.brotherDamage.get(), config.brotherReach.get(),
                config.brotherWindupTicks.get(), config.brotherRecoverTicks.get(), config.brotherCooldownTicks.get(), 1.0);
    }
}
