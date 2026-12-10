package nl.timtoys.corruptedadventure.entity.warden.unbound;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.entity.warden.motion.StandOff;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenAttackRunner;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Between attacks: chained in phase 1 he only turns after his prey; unbound in phase 2 he drifts toward it (with
 * weight, inside his reach of the middle, stopping at its edge instead of sliding along it); hanging in the pit in
 * phase 3 he turns inside his cone. When his pause is over he faces his prey (in phase 2 also stands still) and strikes
 * with what his rhythm picked. Holds MOVE and LOOK; the base takes those away while an attack runs, so this goal is not
 * running then (the runner does the attack).
 */
final class UnboundFightGoal extends Goal {
    /** He strikes from a drift only once it is down to this share (he hangs still). */
    private static final double STILL = 0.25;
    /** A plan he could not start (his prey keeps circling) is made again after this many ticks. */
    private static final int REPLAN_TICKS = 40;
    /** The least rest before the wave answers a fighter behind him. */
    private static final int REAR_REST = 10;
    /** Drift speed, as a share of his movement speed (0.22 × 0.35 ≈ 0.077 blocks a tick, as before). */
    static final double DRIFT_SPEED = 0.35;

    private final UnboundWarden warden;
    @Nullable
    private UnboundAttack planned;
    private long plannedAt;
    private StandOff standOff;

    UnboundFightGoal(UnboundWarden warden) {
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
    }

    @Override
    public void tick() {
        LivingEntity target = warden.getTarget();
        // Vanilla ticks an every-tick goal once more on the odd tick after it struck (no flag check there): the attack
        // turns him then, not this goal (M2 review lesson 4).
        if (target == null || warden.attackRunner().isRunning() || !warden.mayStrike()) {
            return;
        }
        warden.getLookControl().setLookAt(target, 30.0F, 30.0F);
        long now = warden.level().getGameTime();
        boolean rearDue = warden.phase() == 2 && warden.behindTicks() >= warden.rearTicks()
                && warden.ticksSinceAttack() >= REAR_REST;
        if (rearDue && warden.strike(UnboundAttack.MANTLE, target)) {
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
        // Face it, then strike: an attack starts from his stance, never out of a turn or a drift.
        float yaw = warden.facingYaw(target.position());
        warden.turnToYaw(yaw, warden.turnRates().recovery());
        boolean facing = Math.abs(Mth.wrapDegrees(yaw - warden.getYRot())) <= WardenAttackRunner.START_CONE_DEG;
        if (facing && warden.driftShare() <= STILL) {
            warden.strike(planned, target);
            planned = null;
        }
    }

    /** During the pause: in phase 2 drift up while his prey is out of reach (hysteresis), else turn toward it. */
    private void reposition(LivingEntity target) {
        if (warden.phase() == 2 && standOff.wantsToMove(warden.distanceTo2d(target))) {
            Vec3 way = target.position().subtract(warden.position()).multiply(1.0, 0.0, 1.0);
            // He stops where the next stretch would carry him past his reach, rather than slide along its edge.
            Vec3 ahead = warden.position().add(way.normalize().scale(warden.brakingDistance()));
            if (way.lengthSqr() > 1.0E-4 && warden.mayDriftTo(ahead)) {
                warden.getMoveControl().setWantedPosition(target.getX(), warden.getY(), target.getZ(), DRIFT_SPEED);
                return;
            }
        }
        warden.turnToYaw(warden.facingYaw(target.position()), warden.turnRates().recovery());
    }
}
