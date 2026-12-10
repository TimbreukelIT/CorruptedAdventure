package nl.timtoys.corruptedadventure.entity.dungeon.veil;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.DungeonEncounterConfig;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.entity.dungeon.DungeonMob;

import java.util.EnumSet;

/**
 * The Lanternbearer's flash: he stops and raises his lantern ({@code flashWindupTicks}: soul light gathers at it, a tone
 * that rises in steps, arms up), then it flashes: blindness ({@code flashBlindTicks}) for every player within
 * {@code flashRange} who has the lantern in sight; behind a pillar the light does not reach you (the six pillars of the
 * chapter hall are the cover). When it blinded someone he asks his encounter for {@code summonCount} brothers
 * ({@link DungeonMob#requestSummons}). Then he stands still for {@code flashRecoverTicks}. The cooldown counts from the
 * raise.
 * Once raised, the flash always comes and nothing cuts it short.
 */
public final class LanternFlashGoal extends Goal {
    private static final int TONE_STEPS = 5;

    private final Mob mob;
    private int ticks;
    private int windup;
    private int recover;
    private boolean flashed;
    private long readyAt;
    private long raisedAt = -1L;

    public LanternFlashGoal(Mob mob) {
        this.mob = mob;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private static DungeonEncounterConfig config() {
        return ServerConfig.DUNGEON_ENCOUNTERS;
    }

    @Override
    public boolean canUse() {
        LivingEntity target = mob.getTarget();
        if (target == null || !target.isAlive() || target instanceof Player player && (player.isCreative() || player.isSpectator())) {
            return false;
        }
        double range = config().flashRange.get();
        return mob.level().getGameTime() >= readyAt && mob.distanceToSqr(target) <= range * range && mob.hasLineOfSight(target);
    }

    @Override
    public boolean canContinueToUse() {
        // Never ends before the flash, also with no recovery at all.
        return mob.isAlive() && (!flashed || ticks < windup + recover);
    }

    @Override
    public boolean isInterruptable() {
        return false;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        ticks = 0;
        flashed = false;
        windup = config().flashWindupTicks.get();
        recover = config().flashRecoverTicks.get();
        long now = mob.level().getGameTime();
        raisedAt = now;
        readyAt = now + config().flashCooldownTicks.get();
        mob.getNavigation().stop();
        mob.setAggressive(true);
    }

    @Override
    public void stop() {
        mob.setAggressive(false);
        raisedAt = -1L;
    }

    @Override
    public void tick() {
        mob.getNavigation().stop();
        LivingEntity target = mob.getTarget();
        if (target != null && !flashed) {
            mob.getLookControl().setLookAt(target, 30.0F, 30.0F);
        }
        if (!(mob.level() instanceof ServerLevel level)) {
            ticks++;
            return;
        }
        if (ticks < windup) {
            raise(level, ticks);
        } else if (!flashed) {
            flash(level);
            flashed = true;
        }
        ticks++;
    }

    /** Where the lantern hangs: in front of his chest, higher the further it is raised. */
    private Vec3 lantern(double raised) {
        Vec3 ahead = Vec3.directionFromRotation(0.0F, mob.yBodyRot).scale(mob.getBbWidth() * 0.7);
        return mob.position().add(ahead).add(0.0, mob.getBbHeight() * (0.55 + 0.4 * raised), 0.0);
    }

    private void raise(ServerLevel level, int tick) {
        double progress = tick / (double) windup;
        Vec3 at = lantern(progress);
        if (tick % 2 == 0) {
            level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 2 + (int) (progress * 6), 0.15, 0.15, 0.15, 0.01);
            level.sendParticles(ParticleTypes.END_ROD, at.x, at.y, at.z, 1, 0.3, 0.3, 0.3, 0.02);
        }
        int step = Math.max(1, windup / TONE_STEPS);
        if (tick % step == 0) {
            float pitch = 0.5F + 1.5F * (float) Math.min(1.0, progress + 1.0 / TONE_STEPS);
            level.playSound(null, at.x, at.y, at.z, SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.HOSTILE, 1.5F, pitch);
        }
    }

    private void flash(ServerLevel level) {
        Vec3 at = lantern(1.0);
        double range = config().flashRange.get();
        int blinded = 0;
        for (ServerPlayer player : level.players()) {
            if (player.isAlive() && !player.isSpectator() && !player.isCreative()
                    && player.distanceToSqr(mob) <= range * range && mob.hasLineOfSight(player)) {
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, config().flashBlindTicks.get()), mob);
                blinded++;
            }
        }
        // Under cover of the blindness he calls in brothers (his encounter decides how many fit); who hid behind a
        // pillar saw nothing, and nothing comes.
        if (blinded > 0) {
            DungeonMob.requestSummons(mob, config().summonCount.get());
        }
        level.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, at.x, at.y, at.z, 30, 0.6, 0.6, 0.6, 0.15);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.BELL_BLOCK, SoundSource.HOSTILE, 2.0F, 1.4F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, SoundSource.HOSTILE, 1.5F, 0.6F);
    }

    /** Game time the running raise started, or -1 (tests). */
    public long raisedAt() {
        return raisedAt;
    }
}
