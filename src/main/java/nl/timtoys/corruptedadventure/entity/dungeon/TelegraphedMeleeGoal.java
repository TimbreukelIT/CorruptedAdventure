package nl.timtoys.corruptedadventure.entity.dungeon;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.EnumSet;
import java.util.function.Supplier;

/**
 * A dungeon enemy's blow, always announced: it closes in, then stops and its hood glows (soul light at the head, a low
 * breath, arms raised) for {@code windup} ticks, facing where it saw its prey; the blow lands in that direction (an arc in
 * front, as far as {@code reach}), so stepping aside or back avoids it. After the blow it stands still for
 * {@code recover} ticks, its opening. The cooldown counts from the start of the wind-up, the real start of the attack.
 * An attack that has started always runs to its end (nothing interrupts it and its tick does not turn it).
 */
public final class TelegraphedMeleeGoal extends Goal {
    /** The numbers of one kind of enemy, read at the start of each attack. */
    public record Numbers(double damage, double reach, int windup, int recover, int cooldown, double speed) {
    }

    private enum Stage { CHASE, WINDUP, RECOVER }

    private static final double HALF_ANGLE = 60.0;
    private static final int REPATH_TICKS = 10;

    private final Mob mob;
    private final Supplier<Numbers> numbers;
    private Numbers current;
    private Stage stage = Stage.CHASE;
    private int stageTicks;
    private int repath;
    private long readyAt;
    private long windupStartedAt = -1L;
    private Vec3 facing = Vec3.ZERO;
    private float lockedYaw;

    public TelegraphedMeleeGoal(Mob mob, Supplier<Numbers> numbers) {
        this.mob = mob;
        this.numbers = numbers;
        this.current = numbers.get();
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return prey(mob.getTarget());
    }

    @Override
    public boolean canContinueToUse() {
        return stage != Stage.CHASE || prey(mob.getTarget());
    }

    /** A wind-up or a recovery is never cut short. */
    @Override
    public boolean isInterruptable() {
        return stage == Stage.CHASE;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    static boolean prey(LivingEntity target) {
        return target != null && target.isAlive() && !(target instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    @Override
    public void start() {
        stage = Stage.CHASE;
        stageTicks = 0;
        repath = 0;
        current = numbers.get();
    }

    @Override
    public void stop() {
        stage = Stage.CHASE;
        mob.setAggressive(false);
        mob.getNavigation().stop();
    }

    @Override
    public void tick() {
        stageTicks++;
        switch (stage) {
            case CHASE -> chase();
            case WINDUP -> windup();
            case RECOVER -> recover();
        }
    }

    private void chase() {
        LivingEntity target = mob.getTarget();
        if (!prey(target)) {
            return;
        }
        mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        if (--repath <= 0) {
            repath = REPATH_TICKS;
            mob.getNavigation().moveTo(target, current.speed());
        }
        long now = mob.level().getGameTime();
        if (now >= readyAt && inReach(target) && mob.hasLineOfSight(target)) {
            beginWindup(target, now);
        }
    }

    private boolean inReach(LivingEntity target) {
        double reach = current.reach() + target.getBbWidth() * 0.5;
        return flat(mob.position(), target.position()) <= reach && Math.abs(target.getY() - mob.getY()) < 2.0;
    }

    private void beginWindup(LivingEntity target, long now) {
        current = numbers.get();
        stage = Stage.WINDUP;
        stageTicks = 0;
        windupStartedAt = now;
        readyAt = now + current.cooldown();
        mob.getNavigation().stop();
        Vec3 towards = target.position().subtract(mob.position());
        facing = new Vec3(towards.x, 0.0, towards.z).normalize();
        if (facing.lengthSqr() < 1.0E-6) {
            facing = Vec3.directionFromRotation(0.0F, mob.getYRot());
        }
        lockedYaw = (float) (Mth.atan2(facing.z, facing.x) * Mth.RAD_TO_DEG) - 90.0F;
        mob.setAggressive(true);
        if (mob.level() instanceof ServerLevel level) {
            level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.HOSTILE,
                    1.0F, 0.55F);
        }
        holdFacing();
    }

    private void windup() {
        holdFacing();
        if (mob.level() instanceof ServerLevel level && stageTicks % 2 == 0) {
            double head = mob.getEyeY() + 0.15;
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, mob.getX(), head, mob.getZ(), 2, mob.getBbWidth() * 0.3, 0.1,
                    mob.getBbWidth() * 0.3, 0.005);
        }
        if (stageTicks >= current.windup()) {
            strike();
            stage = Stage.RECOVER;
            stageTicks = 0;
        }
    }

    private void strike() {
        mob.swing(InteractionHand.MAIN_HAND);
        if (!(mob.level() instanceof ServerLevel level)) {
            return;
        }
        Vec3 from = mob.position();
        for (ServerPlayer player : level.players()) {
            if (prey(player) && Math.abs(player.getY() - mob.getY()) < 2.0
                    && inArc(from, facing, player.position(), current.reach() + player.getBbWidth() * 0.5)
                    && mob.hasLineOfSight(player)
                    && player.hurt(mob.damageSources().mobAttack(mob), (float) current.damage())) {
                player.knockback(0.4, -facing.x, -facing.z);
            }
        }
        level.playSound(null, mob.getX(), mob.getY(), mob.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP, SoundSource.HOSTILE, 1.0F, 0.7F);
        Vec3 swept = from.add(facing.scale(current.reach() * 0.6));
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, swept.x, mob.getY(0.6), swept.z, 1, 0.0, 0.0, 0.0, 0.0);
    }

    private void recover() {
        holdFacing();
        if (stageTicks >= current.recover()) {
            stage = Stage.CHASE;
            stageTicks = 0;
            repath = 0;
            mob.setAggressive(false);
        }
    }

    private void holdFacing() {
        mob.getNavigation().stop();
        mob.setYRot(lockedYaw);
        mob.yBodyRot = lockedYaw;
        mob.yHeadRot = lockedYaw;
    }

    /** Game time the running wind-up started, or -1 when none runs (tests). */
    public long windupStartedAt() {
        return stage == Stage.WINDUP ? windupStartedAt : -1L;
    }

    public boolean attacking() {
        return stage != Stage.CHASE;
    }

    /** Distance on the ground plane. */
    private static double flat(Vec3 a, Vec3 b) {
        double dx = b.x - a.x;
        double dz = b.z - a.z;
        return Math.sqrt(dx * dx + dz * dz);
    }

    /** Within {@code radius} and the arc of {@link #HALF_ANGLE} round {@code facing}; point-blank always counts. */
    private static boolean inArc(Vec3 from, Vec3 facing, Vec3 target, double radius) {
        double distance = flat(from, target);
        if (distance > radius) {
            return false;
        }
        if (distance < 1.5) {
            return true;
        }
        return ((target.x - from.x) * facing.x + (target.z - from.z) * facing.z) / distance
                >= Math.cos(Math.toRadians(HALF_ANGLE));
    }
}
