package nl.timtoys.corruptedadventure.entity.warden.sun;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.entity.warden.motion.StandOff;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Between attacks: it walks up to its prey (with weight, inside its leash, clear of the pillars), turns to face it,
 * and when its pause is over it plants its feet, faces its prey and strikes with what its rhythm picked. Holds MOVE and
 * LOOK; the base takes those away while an attack runs, so this goal is not running then (the runner does the attack).
 */
final class SunWardenFightGoal extends Goal {
    /** It stays this near the arena's middle: a sentinel of eleven blocks does not weave between columns. */
    static final double LEASH = 7.5;
    /** It strikes only once its stride is down to this share (its feet are planted). */
    private static final double PLANTED = 0.25;
    /** A plan it could not start (its prey keeps circling) is made again after this many ticks. */
    private static final int REPLAN_TICKS = 40;
    /** The least rest before a rear strike. */
    private static final int REAR_REST = 10;

    private final SunWarden warden;
    @Nullable
    private SunAttack planned;
    private long plannedAt;
    private StandOff standOff;

    SunWardenFightGoal(SunWarden warden) {
        this.warden = warden;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return warden.mayStrike() && warden.getTarget() != null && !warden.attackRunner().isRunning();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        standOff = warden.gait().standOff();
        planned = null;
    }

    @Override
    public void stop() {
        planned = null;
        warden.getNavigation().stop();
    }

    @Override
    public void tick() {
        LivingEntity target = warden.getTarget();
        // Vanilla ticks an every-tick goal on odd ticks without the flag check: not while its own attack runs.
        if (target == null || warden.attackRunner().isRunning() || !warden.mayStrike()) {
            return;
        }
        warden.getLookControl().setLookAt(target, 30.0F, 30.0F);
        long now = warden.level().getGameTime();
        // The rear strike answers a fighter who keeps behind it, even before the pause is over (but not straight away).
        boolean rearDue = warden.phase() >= 2 && warden.behindTicks() >= SunWardenConfig.REAR_TICKS.get()
                && warden.ticksSinceAttack() >= REAR_REST;
        if (rearDue && warden.strike(SunAttack.REAR_STRIKE, target)) {
            return;
        }
        if (!warden.restedEnough()) {
            reposition(target);
            return;
        }
        if (planned == null || now - plannedAt > REPLAN_TICKS) {
            planned = warden.plan(target);
            plannedAt = now;
        }
        if (planned == SunAttack.REAR_STRIKE) {
            warden.strike(planned, target);
            planned = null;
            return;
        }
        // Plant and face, then strike: an attack starts from its stance, never out of a stride or a turn.
        warden.turnToward(target.getX(), target.getZ(), warden.turnRates().recovery());
        if (warden.attackRunner().facing(target) && warden.walkShare() <= PLANTED) {
            warden.strike(planned, target);
            planned = null;
        }
    }

    /** During the pause: walk up while its prey is out of reach (hysteresis), else stand and turn toward it. */
    private void reposition(LivingEntity target) {
        Vec3 center = warden.arenaCenter();
        Vec3 to = target.position().subtract(center);
        double flat = Math.sqrt(to.x * to.x + to.z * to.z);
        double scale = flat > LEASH ? LEASH / flat : 1.0;
        Vec3 goal = center.add(to.x * scale, 0.0, to.z * scale);
        boolean far = standOff.wantsToMove(warden.distanceTo2d(target));
        if (far && warden.distanceToSqr(goal.x, warden.getY(), goal.z) > 4.0) {
            // The move control turns it on its way.
            warden.getMoveControl().setWantedPosition(goal.x, warden.getY(), goal.z, 1.0);
        } else {
            warden.turnToward(target.getX(), target.getZ(), warden.turnRates().recovery());
        }
    }
}
