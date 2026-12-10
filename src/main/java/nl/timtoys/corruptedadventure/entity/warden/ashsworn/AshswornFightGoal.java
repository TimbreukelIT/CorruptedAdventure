package nl.timtoys.corruptedadventure.entity.warden.ashsworn;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.motion.StandOff;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Between attacks: during his pause he stalks his prey (slowly, a little aslant, never nearer than his stand-off), then
 * walks up until his blow reaches, plants his feet, faces it and strikes with what his rhythm picked. Holds MOVE and
 * LOOK; the base takes those away while an attack runs, so this goal is not running then (the runner does the attack).
 */
final class AshswornFightGoal extends Goal {
    /** He strikes only once his stride is down to this share (his feet are planted). */
    private static final double PLANTED = 0.25;
    /** A plan he could not start (his prey keeps moving) is made again after this many ticks. */
    private static final int REPLAN_TICKS = 40;
    /** The least rest before a backhand. */
    private static final int REAR_REST = 10;
    /** While he stalks he walks at this share of his pace (MOTION §3 M3). */
    private static final double STALK_PACE = 0.4;
    /** He stalks this many degrees aslant of the straight line to his prey. */
    private static final float STALK_SLANT = 25.0F;

    private final AshswornWarden warden;
    @Nullable
    private AshswornAttack planned;
    private long plannedAt;
    private StandOff standOff;
    private int slantSide = 1;

    AshswornFightGoal(AshswornWarden warden) {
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
        slantSide = warden.getRandom().nextBoolean() ? 1 : -1;
    }

    @Override
    public void stop() {
        planned = null;
        warden.getNavigation().stop();
    }

    @Override
    public void tick() {
        // Vanilla also ticks an every-tick goal on the odd tick after its own strike started (no flag check there):
        // the attack owns the turning while it runs.
        if (warden.attackRunner().isRunning() || !warden.mayStrike()) {
            return;
        }
        LivingEntity target = warden.getTarget();
        if (target == null) {
            return;
        }
        warden.getLookControl().setLookAt(target, 30.0F, 30.0F);
        double distance = warden.distanceTo2d(target);
        // The backhand answers a fighter who keeps behind him, even before the pause is over (but not straight away).
        // Closer in its blade passes over them: then he turns and strikes the usual way after his pause.
        boolean rearDue = warden.phase() >= 2 && warden.behindTicks() >= ServerConfig.ASHSWORN.rearTicks.get()
                && warden.ticksSinceAttack() >= REAR_REST && AshswornRhythm.reachesBehind(distance);
        if (rearDue) {
            if (warden.walkShare() > PLANTED) {
                // From his stance, like every attack: without a walk order his stride runs out first.
                return;
            }
            if (warden.strike(AshswornAttack.BACKHAND, target)) {
                return;
            }
        }
        if (!warden.restedEnough()) {
            stalk(target, distance);
            return;
        }
        long now = warden.level().getGameTime();
        if (planned == null || now - plannedAt > REPLAN_TICKS
                || planned.melee() && distance > AshswornRhythm.MELEE + 1.0) {
            planned = warden.plan(target);
            plannedAt = now;
        }
        if (planned == null) {
            // Nothing reaches yet: he walks up at his full pace.
            walkTo(target.getX(), target.getZ(), 1.0);
            return;
        }
        if (planned == AshswornAttack.BACKHAND) {
            // It needs no facing, only his stance.
            if (warden.walkShare() <= PLANTED) {
                warden.strike(planned, target);
                planned = null;
            }
            return;
        }
        // Plant and face, then strike: an attack starts from his stance, never out of a stride or a turn.
        warden.turnToward(target.getX(), target.getZ(), warden.turnRates().recovery());
        if (warden.attackRunner().facing(target) && warden.walkShare() <= PLANTED) {
            warden.strike(planned, target);
            planned = null;
            slantSide = -slantSide;
        }
    }

    /** During the pause: a slow walk aslant toward his prey while it is beyond his stand-off, else stand and turn. */
    private void stalk(LivingEntity target, double distance) {
        if (standOff.wantsToMove(distance)) {
            float yaw = SealWarden.yawTo(warden.position(), target.position()) + STALK_SLANT * slantSide;
            double ahead = Math.min(3.0, distance);
            double x = warden.getX() - Mth.sin(yaw * Mth.DEG_TO_RAD) * ahead;
            double z = warden.getZ() + Mth.cos(yaw * Mth.DEG_TO_RAD) * ahead;
            // The walking push grows with the square of the speed, so the root gives the share of his pace.
            walkTo(x, z, Math.sqrt(STALK_PACE));
        } else {
            warden.turnToward(target.getX(), target.getZ(), warden.turnRates().recovery());
        }
    }

    /** The move control turns him on his way. */
    private void walkTo(double x, double z, double speed) {
        warden.getMoveControl().setWantedPosition(x, warden.getY(), z, speed);
    }
}
