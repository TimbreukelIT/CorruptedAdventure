package nl.timtoys.corruptedadventure.entity.warden.ashsworn;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.AshswornConfig;
import nl.timtoys.corruptedadventure.config.ServerConfig;

import javax.annotation.Nullable;
import java.util.EnumSet;

/** He walks at his prey and picks a blow by how far it is; while one runs he holds his ground. */
final class AshswornFightGoal extends Goal {
    /** He stops walking this near, between the hitboxes' middles. */
    private static final double STAND_OFF = 5.0;
    /** Nearer than this the sweep and slam are chosen; further the grip. */
    private static final double MELEE = 9.0;

    private final AshswornWarden warden;
    @Nullable
    private AshswornAttack attack;
    private Vec3 aim = Vec3.ZERO;
    private int tick;
    private int pause;
    private int grabCooldown;

    AshswornFightGoal(AshswornWarden warden) {
        this.warden = warden;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return warden.mayAttack() && warden.getTarget() != null && warden.getTarget().isAlive();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        pause = 20;
        attack = null;
    }

    @Override
    public void stop() {
        if (attack != null) {
            warden.stopTriggeredAnim(AshswornAnimations.ACTIONS, attack.animation());
            attack = null;
        }
        warden.getNavigation().stop();
    }

    @Override
    public void tick() {
        LivingEntity target = warden.getTarget();
        if (grabCooldown > 0) {
            grabCooldown--;
        }
        if (attack != null) {
            run();
            return;
        }
        if (target == null) {
            return;
        }
        warden.getLookControl().setLookAt(target, 10.0F, 30.0F);
        double distance = Math.hypot(target.getX() - warden.getX(), target.getZ() - warden.getZ());
        if (distance > STAND_OFF) {
            warden.getNavigation().moveTo(target, 1.0);
        } else {
            warden.getNavigation().stop();
            turnTo(target.position(), 6.0F);
        }
        if (--pause > 0) {
            return;
        }
        if (distance <= MELEE) {
            begin(warden.getRandom().nextFloat() < 0.6F ? AshswornAttack.SWEEP : AshswornAttack.SLAM, target);
        } else if (grabCooldown == 0 && distance <= ServerConfig.ASHSWORN.grabRange.get()) {
            begin(AshswornAttack.GRAB, target);
        }
    }

    private void begin(AshswornAttack next, LivingEntity target) {
        attack = next;
        tick = 0;
        aim = target.position();
        warden.getNavigation().stop();
        turnTo(aim, 180.0F);
        warden.triggerAnim(AshswornAnimations.ACTIONS, next.animation());
    }

    private void run() {
        AshswornConfig config = ServerConfig.ASHSWORN;
        tick++;
        warden.getNavigation().stop();
        turnTo(aim, 4.0F);
        ServerLevel level = (ServerLevel) warden.level();
        if (tick < attack.hitTick()) {
            AshswornStrikes.warn(warden, level, attack, aim, tick);
        } else if (tick == attack.hitTick()) {
            AshswornStrikes.land(warden, level, attack, aim);
        }
        if (tick >= attack.endTick()) {
            if (attack == AshswornAttack.GRAB) {
                grabCooldown = config.grabCooldownTicks.get();
                // The grip is followed up at once.
                pause = 8;
            } else {
                pause = config.attackPauseTicks.get();
            }
            attack = null;
        }
    }

    private void turnTo(Vec3 point, float step) {
        float yaw = (float) (Mth.atan2(point.z - warden.getZ(), point.x - warden.getX()) * Mth.RAD_TO_DEG) - 90.0F;
        float turned = Mth.approachDegrees(warden.yBodyRot, yaw, step);
        warden.setYRot(turned);
        warden.yBodyRot = turned;
        warden.yHeadRot = turned;
    }
}
