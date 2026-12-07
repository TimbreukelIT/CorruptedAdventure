package nl.timtoys.corruptedadventure.entity.warden.sun;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;

/**
 * Strides toward its prey but stays in the inner arena, clear of the pillars: a sentinel of eleven blocks does not weave
 * between columns.
 */
final class SunWardenMoveGoal extends Goal {
    private static final double LEASH = 7.5;
    private static final double REACH = 6.0;

    private final SunWarden warden;

    SunWardenMoveGoal(SunWarden warden) {
        this.warden = warden;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return warden.mayAttack() && warden.getTarget() != null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = warden.getTarget();
        if (target == null) {
            return;
        }
        warden.getLookControl().setLookAt(target, 12.0F, 30.0F);
        Vec3 center = warden.arenaCenter();
        Vec3 to = target.position().subtract(center);
        double flat = Math.sqrt(to.x * to.x + to.z * to.z);
        double scale = flat > LEASH ? LEASH / flat : 1.0;
        Vec3 goal = center.add(to.x * scale, 0.0, to.z * scale);
        if (warden.distanceToSqr(target) > REACH * REACH && warden.distanceToSqr(goal.x, warden.getY(), goal.z) > 4.0) {
            warden.getMoveControl().setWantedPosition(goal.x, warden.getY(), goal.z, 1.0);
        }
    }

    @Override
    public void stop() {
        warden.getNavigation().stop();
    }
}
