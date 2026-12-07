package nl.timtoys.corruptedadventure.entity.warden.veil;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.config.VeilWardenConfig;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout;

import java.util.List;

/**
 * The Veil Warden's attacks, one at a time, run from its fight tick. Phase 1: sweep, thrust and lantern flash. Phase 2:
 * dissolve, wait in the mist, strike out of it and linger. Phase 3: faster sweeps and the slam that leaves the core low.
 * Every blow is announced: its direction is fixed when it starts (so it can be dodged), with a sound and a mark on the
 * ground until it lands.
 */
final class VeilFight {
    /** How far from the middle of the courtyard it goes: its own width short of the arches. */
    private static final double ROAM = VeilCloisterLayout.COURT - 2.5;
    /** It stops this close to its prey. */
    private static final double CLOSE = 4.5;
    private static final int FLASH_EVERY = 200;
    private static final double SWEEP_HALF_ANGLE = 105.0;
    private static final double THRUST_HALF_WIDTH = 1.7;
    private static final double STRIKE_RADIUS = 7.5;
    private static final double STRIKE_HALF_ANGLE = 70.0;
    private static final double STRIKE_APPEARS_AT = 4.0;
    private static final double SLAM_AHEAD = 4.0;
    /** A blow reaches from a little below its feet to this high. */
    private static final double HEIGHT = 5.0;

    private final TheVeilWarden warden;
    private int ticks;
    private int pause;
    private int sinceFlash;
    private int turn;
    private Vec3 facing = new Vec3(0.0, 0.0, 1.0);

    VeilFight(TheVeilWarden warden) {
        this.warden = warden;
    }

    void reset() {
        if (!warden.level().isClientSide()) {
            warden.setAction(VeilAction.NONE);
            warden.setVeiled(false);
        }
        ticks = 0;
        pause = 20;
        sinceFlash = FLASH_EVERY / 2;
        turn = 0;
    }

    private static VeilWardenConfig config() {
        return ServerConfig.VEIL_WARDEN;
    }

    private double pace() {
        return warden.phase() >= 3 ? config().ragePaceFactor.get() : 1.0;
    }

    void tick(ServerLevel level) {
        if (!warden.mayAttack()) {
            if (warden.action() != VeilAction.NONE || warden.isVeiled()) {
                warden.stopTriggeredAnim(TheVeilWarden.ATTACK, "dissolve");
                reset();
            }
            return;
        }
        sinceFlash++;
        VeilAction action = warden.action();
        LivingEntity target = warden.getTarget();
        if (action == VeilAction.NONE) {
            idle(level, target);
            return;
        }
        ticks++;
        if (action == VeilAction.HIDDEN) {
            hidden(level, target);
            return;
        }
        face(facing);
        if (ticks < action.impact()) {
            announce(level, action);
        } else if (ticks == action.impact()) {
            land(level, action);
        }
        if (ticks >= action.length()) {
            finish(action);
        }
    }

    private void idle(ServerLevel level, LivingEntity target) {
        if (pause > 0) {
            pause--;
        }
        if (target == null) {
            return;
        }
        Vec3 to = flat(target.position().subtract(warden.position()));
        double distance = to.length();
        if (distance > 0.05) {
            face(to.normalize());
        }
        if (distance > CLOSE) {
            glide(to.normalize());
        }
        if (pause > 0) {
            return;
        }
        VeilAction next = choose(distance);
        if (next != VeilAction.NONE) {
            start(level, next, distance > 0.05 ? to.normalize() : facing);
        }
    }

    private VeilAction choose(double distance) {
        int phase = warden.phase();
        if (phase == 2) {
            return VeilAction.DISSOLVE;
        }
        double sweepReach = config().sweepRadius.get() - 1.0;
        if (phase >= 3) {
            if (distance > config().sweepRadius.get()) {
                return VeilAction.NONE;
            }
            return turn % 2 == 0 && distance <= sweepReach ? VeilAction.SWEEP : VeilAction.SLAM;
        }
        if (sinceFlash >= FLASH_EVERY && distance <= config().flashRadius.get()) {
            return VeilAction.FLASH;
        }
        if (distance > config().thrustLength.get() - 1.0) {
            return VeilAction.NONE;
        }
        if (distance > sweepReach) {
            return VeilAction.THRUST;
        }
        return turn % 3 == 2 ? VeilAction.THRUST : VeilAction.SWEEP;
    }

    void start(ServerLevel level, VeilAction action, Vec3 direction) {
        facing = direction;
        ticks = 0;
        turn++;
        if (action == VeilAction.FLASH) {
            sinceFlash = 0;
        }
        face(facing);
        warden.setAction(action);
        if (action.animation() != null) {
            warden.triggerAnim(TheVeilWarden.ATTACK, action.animation());
        }
        VeilEffects.start(level, warden, action);
    }

    private void announce(ServerLevel level, VeilAction action) {
        if (ticks % 3 != 0) {
            return;
        }
        Vec3 from = warden.position();
        switch (action) {
            case SWEEP -> VeilEffects.markArc(level, from, facing, config().sweepRadius.get(), SWEEP_HALF_ANGLE);
            case THRUST -> VeilEffects.markLane(level, from, facing, config().thrustLength.get(), THRUST_HALF_WIDTH);
            case FLASH -> VeilEffects.gather(level, lantern(), ticks / (double) action.impact());
            case STRIKE -> {
                VeilEffects.gather(level, lantern(), ticks / (double) action.impact());
                VeilEffects.markArc(level, from, facing, STRIKE_RADIUS, STRIKE_HALF_ANGLE);
            }
            case SLAM -> VeilEffects.markCircle(level, from.add(facing.scale(SLAM_AHEAD)), config().slamRadius.get());
            default -> {
            }
        }
    }

    private void land(ServerLevel level, VeilAction action) {
        Vec3 from = warden.position();
        switch (action) {
            case SWEEP -> {
                for (ServerPlayer prey : prey(level)) {
                    if (VeilStrikes.inArc(from, facing, prey.position(), config().sweepRadius.get(), SWEEP_HALF_ANGLE)) {
                        hit(prey, config().sweepDamage.get(), flat(prey.position().subtract(from)), 1.1);
                    }
                }
                VeilEffects.swept(level, from, facing, config().sweepRadius.get());
            }
            case THRUST -> {
                for (ServerPlayer prey : prey(level)) {
                    if (VeilStrikes.inLane(from, facing, prey.position(), config().thrustLength.get(), THRUST_HALF_WIDTH)) {
                        hit(prey, config().thrustDamage.get(), facing, 1.7);
                    }
                }
                VeilEffects.thrusted(level, from, facing, config().thrustLength.get());
            }
            case FLASH -> {
                for (ServerPlayer prey : prey(level)) {
                    // Behind a pillar the light does not reach you.
                    if (VeilStrikes.near(from, prey.position(), config().flashRadius.get()) && warden.hasLineOfSight(prey)) {
                        prey.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, config().flashBlindTicks.get()), warden);
                        hit(prey, config().flashDamage.get(), flat(prey.position().subtract(from)), 1.8);
                    }
                }
                VeilEffects.flashed(level, lantern());
            }
            case STRIKE -> {
                for (ServerPlayer prey : prey(level)) {
                    if (VeilStrikes.inArc(from, facing, prey.position(), STRIKE_RADIUS, STRIKE_HALF_ANGLE)) {
                        hit(prey, config().strikeDamage.get(), facing, 0.9);
                    }
                }
                VeilEffects.swept(level, from, facing, STRIKE_RADIUS);
            }
            case SLAM -> {
                Vec3 at = from.add(facing.scale(SLAM_AHEAD));
                for (ServerPlayer prey : prey(level)) {
                    if (VeilStrikes.near(at, prey.position(), config().slamRadius.get())) {
                        hit(prey, config().slamDamage.get(), flat(prey.position().subtract(at)), 1.0);
                    }
                }
                VeilEffects.slammed(level, at, config().slamRadius.get());
            }
            case DISSOLVE -> {
                warden.setVeiled(true);
                VeilEffects.vanished(level, warden);
            }
            default -> {
            }
        }
    }

    private void finish(VeilAction action) {
        ticks = 0;
        if (action == VeilAction.DISSOLVE) {
            warden.setAction(VeilAction.HIDDEN);
            return;
        }
        warden.setAction(VeilAction.NONE);
        pause = action == VeilAction.STRIKE ? config().lingerTicks.get() : (int) (config().pauseTicks.get() / pace());
    }

    /** Gone: after a while it takes its place beside the prey and strikes. */
    private void hidden(ServerLevel level, LivingEntity target) {
        if (ticks < config().hiddenTicks.get() || target == null) {
            return;
        }
        Vec3 at = appearSpot(target.position());
        warden.setPos(at.x, at.y, at.z);
        warden.setVeiled(false);
        Vec3 to = flat(target.position().subtract(at));
        start(level, VeilAction.STRIKE, to.lengthSqr() > 1.0E-3 ? to.normalize() : facing);
    }

    /**
     * Where it comes out of the mist: beside the prey, from a different side each time. Prey standing in a pedestal's
     * light draws it into that light, where it can be hit.
     */
    Vec3 appearSpot(Vec3 prey) {
        WardenSite site = warden.site();
        Vec3 local = site.local(prey);
        int p = VeilCloisterLayout.PEDESTAL;
        Vec3 pedestal = new Vec3(Math.copySign(p, local.x), 0.0, Math.copySign(p, local.z));
        Vec3 from;
        if (VeilStrikes.near(local, pedestal, config().sightCircleRadius.get())) {
            from = flat(pedestal.subtract(local));
        } else {
            double angle = turn * 2.4;
            from = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
        }
        if (from.lengthSqr() < 0.25) {
            from = flat(local.scale(-1.0));
        }
        if (from.lengthSqr() < 0.25) {
            from = new Vec3(1.0, 0.0, 0.0);
        }
        Vec3 spot = local.add(from.normalize().scale(STRIKE_APPEARS_AT));
        return site.world(onFloor(spot.x, spot.z));
    }

    private void glide(Vec3 direction) {
        WardenSite site = warden.site();
        double speed = warden.getAttributeValue(Attributes.MOVEMENT_SPEED) * 0.7 * pace();
        Vec3 next = site.local(warden.position().add(direction.scale(speed)));
        Vec3 world = site.world(onFloor(next.x, next.z));
        warden.setPos(world.x, world.y, world.z);
    }

    /** A local spot within its reach of the courtyard, at floor height (a step up on the plinth). */
    private static Vec3 onFloor(double x, double z) {
        double cx = Math.clamp(x, -ROAM, ROAM);
        double cz = Math.clamp(z, -ROAM, ROAM);
        boolean plinth = Math.abs(cx) < 1.5 && Math.abs(cz) < 1.5;
        return new Vec3(cx, plinth ? 1.0 : 0.0, cz);
    }

    private void face(Vec3 direction) {
        float yaw = (float) Math.toDegrees(Math.atan2(-direction.x, direction.z));
        warden.setYRot(yaw);
        warden.yBodyRot = yaw;
        warden.yHeadRot = yaw;
    }

    private Vec3 lantern() {
        Vec3 right = new Vec3(-facing.z, 0.0, facing.x);
        return warden.position().add(right.scale(3.0)).add(facing.scale(0.5)).add(0.0, 8.6, 0.0);
    }

    private List<ServerPlayer> prey(ServerLevel level) {
        double floor = warden.getY();
        return level.getPlayers(player -> warden.isPrey(player)
                // Down to the bottom of the collapsed pit: it is no place to hide.
                && player.getY() > floor + VeilCloisterLayout.BED && player.getY() < floor + HEIGHT);
    }

    private void hit(ServerPlayer prey, double factor, Vec3 push, double knockback) {
        float damage = (float) (warden.getAttributeValue(Attributes.ATTACK_DAMAGE) * factor);
        if (prey.hurt(warden.damageSources().mobAttack(warden), damage) && push.lengthSqr() > 1.0E-4) {
            Vec3 away = push.normalize();
            prey.knockback(knockback, -away.x, -away.z);
            prey.hurtMarked = true;
        }
    }

    private static Vec3 flat(Vec3 v) {
        return new Vec3(v.x, 0.0, v.z);
    }
}
