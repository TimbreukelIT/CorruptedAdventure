package nl.timtoys.corruptedadventure.entity.dungeon;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.DungeonEncounterConfig;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.dungeon.encounter.EncounterScaling;
import nl.timtoys.corruptedadventure.dungeon.encounter.Roster;
import nl.timtoys.corruptedadventure.entity.dungeon.veil.VeilBrotherRoster;
import org.jetbrains.annotations.Nullable;

/**
 * The engine's generic test roster ({@code "sample"}, the sample dungeon): plain zombies with the announced blow of the
 * brothers, sized the generic way (+ a share of mobs and health per extra player); no mist rule, since the sample has no
 * lamps.
 */
public final class SampleRoster implements Roster {
    public static final String ID = "sample";

    @Override
    public int size(int points, int wave, int players) {
        return EncounterScaling.genericSize(points, players);
    }

    @Override
    @Nullable
    public Mob create(ServerLevel level, Vec3 at, float yaw, int wave, int players) {
        Zombie zombie = PlaceholderBodies.make(EntityType.ZOMBIE, level, at, yaw);
        if (zombie == null) {
            return null;
        }
        DungeonEncounterConfig config = ServerConfig.DUNGEON_ENCOUNTERS;
        PlaceholderBodies.health(zombie, config.brotherHealth.get() * EncounterScaling.healthFactor(players));
        PlaceholderBodies.speed(zombie, config.brotherSpeedFactor.get());
        return zombie;
    }

    @Override
    public void attach(Mob mob) {
        DungeonGoals.reset(mob);
        // The brothers' blow: the sample stands in for them.
        mob.goalSelector.addGoal(DungeonGoals.ATTACK_PRIORITY, new TelegraphedMeleeGoal(mob, VeilBrotherRoster::blow));
    }
}
