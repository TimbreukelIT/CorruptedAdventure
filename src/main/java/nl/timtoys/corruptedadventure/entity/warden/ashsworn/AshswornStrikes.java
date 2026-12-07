package nl.timtoys.corruptedadventure.entity.warden.ashsworn;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.AshswornConfig;
import nl.timtoys.corruptedadventure.config.ServerConfig;

import java.util.List;

/**
 * What each {@link AshswornAttack} shows while it winds up and does when it lands. Server side; every blow is announced
 * where it will fall: the sweep's arc, the slam's circle and the line of the grip are drawn in particles first.
 */
final class AshswornStrikes {
    /** Half the sweep's arc, degrees either side of where he looks. */
    private static final double SWEEP_ARC = 105.0;
    /** The grip catches those within this of its line. */
    private static final double GRIP_WIDTH = 2.5;

    private AshswornStrikes() {
    }

    static void warn(AshswornWarden warden, ServerLevel level, AshswornAttack attack, Vec3 aim, int tick) {
        AshswornConfig config = ServerConfig.ASHSWORN;
        if (tick == 1) {
            level.playSound(null, warden.getX(), warden.getY() + 6.0, warden.getZ(), switch (attack) {
                case SWEEP -> SoundEvents.BLAZE_AMBIENT;
                case SLAM -> SoundEvents.WARDEN_SONIC_CHARGE;
                case GRAB -> SoundEvents.SOUL_ESCAPE.value();
            }, warden.getSoundSource(), 3.0F, 0.5F);
        }
        if (tick % 3 != 0) {
            return;
        }
        double y = warden.getY() + 0.15;
        switch (attack) {
            case SWEEP -> {
                for (double a = -SWEEP_ARC; a <= SWEEP_ARC; a += 7.0) {
                    Vec3 p = around(warden, a, config.sweepReach.get());
                    level.sendParticles(ParticleTypes.SMALL_FLAME, p.x, y, p.z, 1, 0.1, 0.0, 0.1, 0.0);
                }
            }
            case SLAM -> {
                for (int a = 0; a < 360; a += 9) {
                    Vec3 p = around(warden, a, config.slamRadius.get());
                    level.sendParticles(ParticleTypes.FLAME, p.x, y, p.z, 1, 0.1, 0.0, 0.1, 0.0);
                }
            }
            case GRAB -> {
                Vec3 from = warden.position();
                Vec3 line = aim.subtract(from);
                for (double d = 2.0; d < line.horizontalDistance(); d += 0.8) {
                    Vec3 p = from.add(line.scale(d / line.horizontalDistance()));
                    level.sendParticles(ParticleTypes.LARGE_SMOKE, p.x, y + 0.2, p.z, 2, 0.25, 0.1, 0.25, 0.0);
                }
            }
        }
    }

    static void land(AshswornWarden warden, ServerLevel level, AshswornAttack attack, Vec3 aim) {
        switch (attack) {
            case SWEEP -> sweep(warden, level);
            case SLAM -> slam(warden, level);
            case GRAB -> grip(warden, level, aim);
        }
    }

    private static void sweep(AshswornWarden warden, ServerLevel level) {
        AshswornConfig config = ServerConfig.ASHSWORN;
        double reach = config.sweepReach.get();
        float damage = warden.attackDamage();
        for (ServerPlayer player : prey(warden)) {
            Vec3 to = player.position().subtract(warden.position());
            double angle = Mth.degreesDifference(warden.yBodyRot, (float) (Mth.atan2(to.z, to.x) * Mth.RAD_TO_DEG) - 90.0F);
            if (to.horizontalDistance() <= reach && Math.abs(angle) <= SWEEP_ARC && to.y < 5.0 && to.y > -3.0
                    && player.hurt(warden.damageSources().mobAttack(warden), damage)) {
                player.knockback(config.sweepKnockback.get(), -to.x, -to.z);
                player.hurtMarked = true;
                player.igniteForSeconds(2.0F);
            }
        }
        for (double a = -SWEEP_ARC; a <= SWEEP_ARC; a += 5.0) {
            Vec3 p = around(warden, a, reach * 0.8);
            level.sendParticles(ParticleTypes.LAVA, p.x, p.y + 2.0, p.z, 1, 0.2, 0.4, 0.2, 0.0);
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, p.x, p.y + 1.5, p.z, 1, 0.0, 0.0, 0.0, 0.0);
        }
        level.playSound(null, warden.getX(), warden.getY() + 4.0, warden.getZ(), SoundEvents.PLAYER_ATTACK_SWEEP,
                warden.getSoundSource(), 3.0F, 0.5F);
    }

    private static void slam(AshswornWarden warden, ServerLevel level) {
        AshswornConfig config = ServerConfig.ASHSWORN;
        double radius = config.slamRadius.get();
        float damage = (float) (warden.attackDamage() * config.slamDamageFactor.get());
        for (ServerPlayer player : prey(warden)) {
            Vec3 to = player.position().subtract(warden.position());
            // Whoever is off the floor when it lands is spared.
            if (to.horizontalDistance() <= radius && player.onGround() && Math.abs(to.y) < 3.0
                    && player.hurt(warden.damageSources().mobAttack(warden), damage)) {
                player.push(0.0, 0.6, 0.0);
                player.hurtMarked = true;
            }
        }
        BlockParticleOption rubble = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BASALT.defaultBlockState());
        for (double r = 2.0; r <= radius; r += 1.5) {
            for (int a = 0; a < 360; a += 15) {
                Vec3 p = around(warden, a, r);
                level.sendParticles(rubble, p.x, p.y + 0.2, p.z, 3, 0.3, 0.1, 0.3, 0.1);
            }
        }
        Vec3 point = around(warden, 0.0, 3.5);
        level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, point.x, point.y + 0.5, point.z, 1, 0.0, 0.0, 0.0, 0.0);
        level.playSound(null, point.x, point.y, point.z, SoundEvents.GENERIC_EXPLODE.value(), warden.getSoundSource(), 3.0F, 0.6F);
        warden.openSeal(config.sealOpenTicks.get());
    }

    private static void grip(AshswornWarden warden, ServerLevel level, Vec3 aim) {
        AshswornConfig config = ServerConfig.ASHSWORN;
        Vec3 from = warden.position();
        Vec3 line = aim.subtract(from).multiply(1.0, 0.0, 1.0);
        double length = line.length();
        if (length < 0.1) {
            return;
        }
        Vec3 way = line.scale(1.0 / length);
        for (ServerPlayer player : prey(warden)) {
            Vec3 to = player.position().subtract(from);
            double along = to.x * way.x + to.z * way.z;
            double off = Math.abs(to.x * way.z - to.z * way.x);
            if (along > 0.0 && along <= config.grabRange.get() && off <= GRIP_WIDTH) {
                player.hurt(warden.damageSources().mobAttack(warden), config.grabDamage.get().floatValue());
                double pull = Math.min(2.4, 0.4 + along * 0.1);
                player.setDeltaMovement(-way.x * pull, 0.45, -way.z * pull);
                player.hurtMarked = true;
                level.sendParticles(ParticleTypes.LARGE_SMOKE, player.getX(), player.getY() + 1.0, player.getZ(), 30,
                        0.4, 0.8, 0.4, 0.02);
            }
        }
        level.playSound(null, warden.getX(), warden.getY() + 5.0, warden.getZ(), SoundEvents.FIRECHARGE_USE,
                warden.getSoundSource(), 3.0F, 0.5F);
    }

    private static List<ServerPlayer> prey(AshswornWarden warden) {
        return warden.level().getEntitiesOfClass(ServerPlayer.class, warden.getBoundingBox().inflate(60.0), warden::isPrey);
    }

    /** A point at {@code degrees} off where his body faces, {@code distance} from his middle, at his feet. */
    private static Vec3 around(AshswornWarden warden, double degrees, double distance) {
        double a = (warden.yBodyRot + degrees) * Mth.DEG_TO_RAD;
        return warden.position().add(-Math.sin(a) * distance, 0.0, Math.cos(a) * distance);
    }
}
