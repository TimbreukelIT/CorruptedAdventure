package nl.timtoys.corruptedadventure.entity.warden.veil;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.config.VeilWardenConfig;
import nl.timtoys.corruptedadventure.entity.warden.motion.StandOff;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout;
import org.jetbrains.annotations.Nullable;

import java.util.EnumSet;

/**
 * Between blows: it walks up to its prey with weight (in phase 3 round the fallen strip), turns to face it, and when
 * its pause is over it plants its feet, faces its prey and strikes with what its rhythm picked. In phase 2 it lingers
 * after a strike, gliding after its prey, and then goes into the mist. Holds MOVE and LOOK; the base takes those away
 * while an attack runs, so this goal is not running then (the runner does the attack).
 */
final class VeilFightGoal extends Goal {
    /** It strikes only once its stride is down to this share (its feet are planted). */
    private static final double PLANTED = 0.25;
    /** A plan it could not start yet (its prey keeps circling) is made again after this many ticks. */
    private static final int REPLAN_TICKS = 40;
    /** The least rest before a rear sweep. */
    private static final int REAR_REST = 10;
    /** Over the fallen strip: its half width across and along (block edges), from the courtyard's middle. */
    private static final double STRIP_X = VeilCloisterLayout.COLLAPSE_HALF_X + 0.5;
    private static final double STRIP_Z = VeilCloisterLayout.COLLAPSE_HALF_Z + 0.5;
    /** It walks this far from the strip's middle line beside it, and passes its ends this far along. */
    private static final double BESIDE = STRIP_X + 2.0;
    private static final double PASSAGE = STRIP_Z + 1.5;
    /** Half its width (its box is 2.5 wide). */
    private static final double HALF_WIDTH = 1.25;
    /**
     * Beside the plinth (3 x 3, a block high, in the strip's middle) within this far along the strip, the plinth stands
     * in its way across: over the pit it takes no step up.
     */
    private static final double PLINTH_BAND = 1.5 + HALF_WIDTH;
    /**
     * A walk settles at {@code WALK_SETTLE * v * v} blocks a tick for a walking speed {@code v} (vanilla: the input is
     * the speed and scales it, 0.98 input damping, the floor's 0.6 friction times 0.91 each tick); a glide at {@code v}.
     */
    private static final double WALK_SETTLE = 0.98 / (1.0 - 0.6 * 0.91);

    private final TheVeilWarden warden;
    @Nullable
    private VeilAttack planned;
    private long plannedAt;
    private StandOff standOff;

    VeilFightGoal(TheVeilWarden warden) {
        this.warden = warden;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private static VeilWardenConfig config() {
        return ServerConfig.VEIL_WARDEN;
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
        if (warden.overThePit()) {
            // Over the fallen strip it only holds its height to get off it: no blow from over the pit.
            reposition(target);
            return;
        }
        // The rear sweep answers a fighter who keeps behind it, even before the pause is over (but not straight away).
        boolean rearDue = warden.phase() >= 2 && warden.behindTicks() >= config().rearStrikeTicks.get()
                && warden.ticksSinceAttack() >= REAR_REST;
        if (rearDue && warden.strike(VeilAttack.REAR_SWEEP, target)) {
            return;
        }
        if (!warden.restedEnough()) {
            reposition(target);
            return;
        }
        if (warden.phase() == 2) {
            if (warden.level() instanceof ServerLevel level) {
                warden.mist().dissolve(level);
            }
            return;
        }
        long now = warden.level().getGameTime();
        // A plan holds while it still reaches (so the choice does not flicker), but not for ever.
        if (planned == null || now - plannedAt > REPLAN_TICKS || !warden.reaches(planned, target)) {
            planned = warden.plan(target);
            plannedAt = now;
        }
        if (planned == null) {
            // Out of reach: it walks on.
            reposition(target);
            return;
        }
        // Plant and face, then strike: a blow starts from its stance, never out of a stride or a turn.
        warden.turnToward(target.getX(), target.getZ(), warden.turnRates().recovery());
        if (warden.attackRunner().facing(target) && warden.walkShare() <= PLANTED) {
            warden.strike(planned, target);
            planned = null;
        }
    }

    /** During the pause: walk (or glide) up while its prey is out of reach (hysteresis), else stand and turn to it. */
    private void reposition(LivingEntity target) {
        boolean overThePit = warden.overThePit();
        boolean far = standOff.wantsToMove(warden.distanceTo2d(target));
        if (far || overThePit) {
            Vec3 goal = route(target.position());
            if (warden.distanceToSqr(goal.x, warden.getY(), goal.z) > 1.0) {
                // The move control turns it on its way.
                warden.getMoveControl().setWantedPosition(goal.x, warden.getY(), goal.z, speed());
                return;
            }
        }
        warden.turnToward(target.getX(), target.getZ(), warden.turnRates().recovery());
    }

    /** Speed modifier on its movement speed: walking, raging, lingering as mist, or gliding off the pit at its walk. */
    private double speed() {
        return switch (warden.phase()) {
            case 1 -> config().walkSpeed.get();
            case 2 -> config().glideSpeed.get();
            default -> warden.overThePit()
                    ? glideAtItsWalk(config().rageWalkSpeed.get(), warden.getAttributeValue(Attributes.MOVEMENT_SPEED))
                    : config().rageWalkSpeed.get();
        };
    }

    /** The glide's speed modifier that keeps the pace of walking at {@code walkModifier} (see {@link #WALK_SETTLE}). */
    static double glideAtItsWalk(double walkModifier, double movementSpeed) {
        return WALK_SETTLE * walkModifier * walkModifier * movementSpeed;
    }

    /**
     * Where to head for {@code goal} (world): inside its roaming square, and once the strip is open never across it:
     * off it first, along its own side to an end, round the end, then on.
     */
    private Vec3 route(Vec3 goal) {
        WardenSite site = warden.site();
        Vec3 from = site.local(warden.position());
        Vec3 to = clamp(site.local(goal));
        if (warden.pitOpen()) {
            to = round(from, to);
        }
        return site.world(new Vec3(to.x, 0.0, to.z));
    }

    /** {@link #route} in the courtyard's own frame: the goal itself, or the next corner on the way round. */
    static Vec3 round(Vec3 from, Vec3 to) {
        if (onStrip(from)) {
            // Off the strip toward its prey, unless the plinth stands in the way: then off on its own side.
            double toward = side(Math.abs(to.x) > 0.5 ? to.x : from.x);
            double side = Math.abs(from.z) < PLINTH_BAND && toward != side(from.x) ? side(from.x) : toward;
            return new Vec3(side * BESIDE, 0.0, from.z);
        }
        if (onStrip(to)) {
            // Its prey is down in the pit or on the plinth: to the edge on its own side.
            to = new Vec3(side(from.x) * BESIDE, 0.0, Math.clamp(to.z, -STRIP_Z, STRIP_Z));
        }
        if (!crossesStrip(from, to)) {
            return to;
        }
        double end = side(Math.abs(from.z + to.z) > 1.0E-3 ? from.z + to.z : from.z) * PASSAGE;
        Vec3 far = new Vec3(side(to.x) * BESIDE, 0.0, end);
        return crossesStrip(from, far) ? new Vec3(side(from.x) * BESIDE, 0.0, end) : far;
    }

    private static boolean onStrip(Vec3 local) {
        return Math.abs(local.x) <= STRIP_X && Math.abs(local.z) <= STRIP_Z;
    }

    /** Whether the straight way from {@code from} to {@code to} runs over the strip (clipping it against its four edges). */
    static boolean crossesStrip(Vec3 from, Vec3 to) {
        double dx = to.x - from.x;
        double dz = to.z - from.z;
        double[] p = {-dx, dx, -dz, dz};
        double[] q = {from.x + STRIP_X, STRIP_X - from.x, from.z + STRIP_Z, STRIP_Z - from.z};
        double enter = 0.0;
        double leave = 1.0;
        for (int i = 0; i < 4; i++) {
            if (p[i] == 0.0) {
                if (q[i] < 0.0) {
                    return false;
                }
            } else if (p[i] < 0.0) {
                enter = Math.max(enter, q[i] / p[i]);
            } else {
                leave = Math.min(leave, q[i] / p[i]);
            }
            if (enter > leave) {
                return false;
            }
        }
        return true;
    }

    private static double side(double value) {
        return value < 0.0 ? -1.0 : 1.0;
    }

    private static Vec3 clamp(Vec3 local) {
        return new Vec3(Math.clamp(local.x, -TheVeilWarden.ROAM, TheVeilWarden.ROAM), 0.0,
                Math.clamp(local.z, -TheVeilWarden.ROAM, TheVeilWarden.ROAM));
    }
}
