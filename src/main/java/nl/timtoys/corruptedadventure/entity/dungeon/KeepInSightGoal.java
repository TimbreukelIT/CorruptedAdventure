package nl.timtoys.corruptedadventure.entity.dungeon;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;

import java.util.EnumSet;
import java.util.function.DoubleSupplier;

/**
 * Walks towards its target until it sees it within {@code range}, then stands and watches it (a mob whose attack works
 * from a distance, like the Lanternbearer's flash). A target out of sight is followed round the cover for as long as
 * the mob keeps it: the vanilla target goal lets an unseen player go after about 3 s, and then it stands until it sees
 * someone again.
 */
public final class KeepInSightGoal extends Goal {
    private static final int REPATH_TICKS = 10;
    /** Stands from this share of the range on, so it does not stop and go at the edge. */
    private static final double SETTLE = 0.8;

    private final Mob mob;
    private final DoubleSupplier range;
    private int repath;

    public KeepInSightGoal(Mob mob, DoubleSupplier range) {
        this.mob = mob;
        this.range = range;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        return valid(target) && !inSight(target, range.getAsDouble());
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = mob.getTarget();
        return valid(target) && !inSight(target, range.getAsDouble() * SETTLE);
    }

    @Override
    public void start() {
        repath = 0;
    }

    @Override
    public void stop() {
        mob.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = mob.getTarget();
        if (target == null) {
            return;
        }
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (--repath <= 0) {
            repath = REPATH_TICKS;
            mob.getNavigation().moveTo(target, 1.0);
        }
    }

    private static boolean valid(LivingEntity target) {
        return target != null && target.isAlive() && !(target instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    private boolean inSight(LivingEntity target, double within) {
        return mob.distanceToSqr(target) <= within * within && mob.hasLineOfSight(target);
    }
}
