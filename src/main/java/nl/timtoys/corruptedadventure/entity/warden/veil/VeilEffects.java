package nl.timtoys.corruptedadventure.entity.warden.veil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout;

/** The sounds and particles the server sends for The Veil Warden: announcements, blows and the awakening. */
final class VeilEffects {
    private VeilEffects() {
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch);
    }

    private static void particle(ServerLevel level, ParticleOptions particle, Vec3 at, int count, double spread, double speed) {
        level.sendParticles(particle, at.x, at.y, at.z, count, spread, spread, spread, speed);
    }

    static void wakeStart(ServerLevel level, TheVeilWarden warden) {
        sound(level, warden.position(), SoundEvents.BELL_BLOCK, 4.0F, 0.5F);
        sound(level, warden.position(), SoundEvents.END_PORTAL_SPAWN, 0.6F, 0.6F);
    }

    /** Lines of light run from the four pedestals into the statue; then the stone bursts off it. */
    static void waking(ServerLevel level, TheVeilWarden warden, int ticks) {
        WardenSite site = warden.site();
        Vec3 heart = warden.position().add(0.0, 6.0, 0.0);
        if (ticks < TheVeilWarden.STONE_BURSTS && ticks % 3 == 0) {
            double travelled = Math.min(1.0, ticks / 30.0);
            int p = VeilCloisterLayout.PEDESTAL;
            for (int x = -1; x <= 1; x += 2) {
                for (int z = -1; z <= 1; z += 2) {
                    Vec3 from = site.world(new Vec3(x * p, 1.2, z * p));
                    for (int i = 0; i <= 14; i++) {
                        particle(level, ParticleTypes.SOUL_FIRE_FLAME, from.lerp(heart, travelled * i / 14.0), 1, 0.02, 0.0);
                    }
                }
            }
        }
        if (ticks == TheVeilWarden.STONE_BURSTS) {
            particle(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE.defaultBlockState()), heart, 400, 1.6, 0.2);
            particle(level, ParticleTypes.CLOUD, heart, 80, 1.5, 0.15);
            sound(level, heart, SoundEvents.GENERIC_EXPLODE.value(), 2.0F, 0.6F);
            sound(level, heart, SoundEvents.WITHER_SPAWN, 0.7F, 1.3F);
        }
    }

    static void phaseStart(ServerLevel level, TheVeilWarden warden, int phase) {
        Vec3 chest = warden.position().add(0.0, 6.0, 0.0);
        sound(level, chest, SoundEvents.BELL_RESONATE, 3.0F, phase == 2 ? 0.7F : 0.5F);
        particle(level, ParticleTypes.CLOUD, chest, 200, 2.5, 0.2);
        if (phase == 3) {
            // The breast seal bursts.
            particle(level, ParticleTypes.END_ROD, chest, 80, 0.6, 0.25);
            sound(level, chest, SoundEvents.GLASS_BREAK, 3.0F, 0.5F);
        }
    }

    static void start(ServerLevel level, TheVeilWarden warden, VeilAction action) {
        Vec3 at = warden.position().add(0.0, 5.0, 0.0);
        switch (action) {
            case SWEEP -> sound(level, at, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 3.0F, 0.5F);
            case THRUST -> sound(level, at, SoundEvents.CHAIN_PLACE, 3.0F, 0.5F);
            case FLASH -> sound(level, at, SoundEvents.RESPAWN_ANCHOR_CHARGE, 3.0F, 0.7F);
            case DISSOLVE -> sound(level, at, SoundEvents.SOUL_ESCAPE.value(), 4.0F, 0.6F);
            case STRIKE -> sound(level, at, SoundEvents.BELL_BLOCK, 3.0F, 1.4F);
            case SLAM -> sound(level, at, SoundEvents.RAVAGER_ROAR, 2.0F, 0.6F);
            default -> {
            }
        }
    }

    static void markArc(ServerLevel level, Vec3 from, Vec3 facing, double radius, double halfAngle) {
        double middle = Math.atan2(facing.z, facing.x);
        int steps = (int) (radius * 3);
        for (int i = 0; i <= steps; i++) {
            double angle = middle + Math.toRadians(halfAngle) * (2.0 * i / steps - 1.0);
            particle(level, ParticleTypes.SOUL_FIRE_FLAME,
                    from.add(Math.cos(angle) * radius, 0.15, Math.sin(angle) * radius), 1, 0.03, 0.0);
        }
    }

    static void markLane(ServerLevel level, Vec3 from, Vec3 facing, double length, double halfWidth) {
        Vec3 side = new Vec3(-facing.z, 0.0, facing.x).scale(halfWidth);
        for (double d = 1.0; d <= length; d += 0.75) {
            Vec3 at = from.add(facing.scale(d)).add(0.0, 0.15, 0.0);
            particle(level, ParticleTypes.SOUL_FIRE_FLAME, at.add(side), 1, 0.03, 0.0);
            particle(level, ParticleTypes.SOUL_FIRE_FLAME, at.subtract(side), 1, 0.03, 0.0);
        }
    }

    static void markCircle(ServerLevel level, Vec3 centre, double radius) {
        int steps = (int) (radius * 8);
        for (int i = 0; i < steps; i++) {
            double angle = Math.PI * 2.0 * i / steps;
            particle(level, ParticleTypes.SOUL_FIRE_FLAME,
                    centre.add(Math.cos(angle) * radius, 0.15, Math.sin(angle) * radius), 1, 0.03, 0.0);
        }
    }

    /** The lantern drawing light in before a flash or a strike: more and brighter as the blow nears. */
    static void gather(ServerLevel level, Vec3 lantern, double progress) {
        particle(level, ParticleTypes.SOUL_FIRE_FLAME, lantern, 4 + (int) (progress * 20), 0.3 + (1.0 - progress), 0.01);
        particle(level, ParticleTypes.END_ROD, lantern, 1 + (int) (progress * 6), 0.4, 0.02);
    }

    static void swept(ServerLevel level, Vec3 from, Vec3 facing, double radius) {
        for (int i = 1; i <= 3; i++) {
            Vec3 at = from.add(facing.scale(radius * i / 4.0)).add(0.0, 1.5, 0.0);
            particle(level, ParticleTypes.SWEEP_ATTACK, at, 3, 1.5, 0.0);
        }
        sound(level, from, SoundEvents.PLAYER_ATTACK_SWEEP, 4.0F, 0.5F);
    }

    static void thrusted(ServerLevel level, Vec3 from, Vec3 facing, double length) {
        for (double d = 2.0; d <= length; d += 1.5) {
            particle(level, ParticleTypes.CLOUD, from.add(facing.scale(d)).add(0.0, 2.0, 0.0), 4, 0.3, 0.05);
        }
        sound(level, from, SoundEvents.TRIDENT_THROW.value(), 4.0F, 0.6F);
    }

    static void flashed(ServerLevel level, Vec3 lantern) {
        particle(level, ParticleTypes.FLASH, lantern, 3, 0.2, 0.0);
        particle(level, ParticleTypes.END_ROD, lantern, 120, 0.5, 0.6);
        sound(level, lantern, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 4.0F, 0.6F);
        sound(level, lantern, SoundEvents.BEACON_DEACTIVATE, 4.0F, 1.4F);
    }

    static void slammed(ServerLevel level, Vec3 at, double radius) {
        particle(level, new BlockParticleOption(ParticleTypes.BLOCK, Blocks.CALCITE.defaultBlockState()),
                at.add(0.0, 0.2, 0.0), 120, radius / 2.5, 0.3);
        particle(level, ParticleTypes.CLOUD, at.add(0.0, 0.4, 0.0), 40, radius / 3.0, 0.15);
        sound(level, at, SoundEvents.ANVIL_LAND, 3.0F, 0.5F);
        sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 0.8F);
    }

    static void vanished(ServerLevel level, TheVeilWarden warden) {
        particle(level, ParticleTypes.CLOUD, warden.position().add(0.0, 4.0, 0.0), 150, 1.8, 0.05);
    }

    /** A hit on it while it is only mist: it passes through. */
    static void glance(ServerLevel level, TheVeilWarden warden) {
        particle(level, ParticleTypes.CLOUD, warden.position().add(0.0, 2.5, 0.0), 12, 0.8, 0.05);
        BlockPos at = warden.blockPosition();
        level.playSound(null, at, SoundEvents.WOOL_HIT, SoundSource.HOSTILE, 1.5F, 0.5F);
    }

    static void coreHit(ServerLevel level, Vec3 at) {
        particle(level, ParticleTypes.END_ROD, at, 14, 0.3, 0.2);
        sound(level, at, SoundEvents.AMETHYST_CLUSTER_BREAK, 2.0F, 0.7F);
    }
}
