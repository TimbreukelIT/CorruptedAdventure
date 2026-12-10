package nl.timtoys.corruptedadventure.entity.dungeon;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;

/**
 * The common mind of a dungeon enemy: the vanilla goals of its body are thrown out (no villagers, turtle eggs, sun
 * fleeing, strolling off), it hunts players only, and a roster adds its own attack. Run at every join, so it must stand
 * being run twice.
 */
public final class DungeonGoals {
    public static final int ATTACK_PRIORITY = 2;
    public static final int SPECIAL_PRIORITY = 1;

    private DungeonGoals() {
    }

    public static void reset(Mob mob) {
        mob.goalSelector.removeAllGoals(goal -> true);
        mob.targetSelector.removeAllGoals(goal -> true);
        mob.goalSelector.addGoal(0, new FloatGoal(mob));
        mob.goalSelector.addGoal(8, new LookAtPlayerGoal(mob, Player.class, 8.0F));
        mob.goalSelector.addGoal(9, new RandomLookAroundGoal(mob));
        if (mob instanceof PathfinderMob pathfinder) {
            mob.targetSelector.addGoal(1, new HurtByTargetGoal(pathfinder));
        }
        mob.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(mob, Player.class, true));
        if (Mistborn.is(mob)) {
            mob.goalSelector.addGoal(0, new Mistborn.RefreshGoal(mob));
        }
    }
}
