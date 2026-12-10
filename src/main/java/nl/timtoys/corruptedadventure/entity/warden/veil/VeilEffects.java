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

import java.util.List;

/** The sounds and particles the server sends for The Veil Warden: announcements, blows, the mist and the awakening. */
final class VeilEffects {
    /** A sound of the fight, with its volume and pitch. */
    enum Cue {
        SWORD_RAISED(SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 3.0F, 0.5F),
        STAFF_DRAWN(SoundEvents.CHAIN_PLACE, 3.0F, 0.5F),
        LANTERN_CHARGE(SoundEvents.RESPAWN_ANCHOR_CHARGE, 3.0F, 0.7F),
        OUT_OF_THE_MIST(SoundEvents.BELL_BLOCK, 3.0F, 1.4F),
        SLAM_ROAR(SoundEvents.RAVAGER_ROAR, 2.0F, 0.6F),
        SWING(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 0.5F),
        CUT(SoundEvents.PLAYER_ATTACK_STRONG, 3.0F, 0.6F),
        DISSOLVE(SoundEvents.SOUL_ESCAPE.value(), 4.0F, 0.6F),
        APPEAR(SoundEvents.BELL_RESONATE, 1.5F, 1.6F);

        private final SoundEvent sound;
        private final float volume;
        private final float pitch;

        Cue(SoundEvent sound, float volume, float pitch) {
            this.sound = sound;
            this.volume = volume;
            this.pitch = pitch;
        }
    }

    /** A point {@code distance} out at {@code angle} degrees from the warden's aim (positive: its left), on its floor. */
    @FunctionalInterface
    interface Frame {
        Vec3 at(float angle, double distance);
    }

    private VeilEffects() {
    }

    static void sound(ServerLevel level, Vec3 at, Cue cue) {
        sound(level, at, cue.sound, cue.volume, cue.pitch);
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

    /** The phase clip starts: it staggers, a low bell. */
    static void phaseStart(ServerLevel level, TheVeilWarden warden, int phase) {
        sound(level, warden.position().add(0.0, 6.0, 0.0), SoundEvents.BELL_RESONATE, 3.0F, phase == 2 ? 0.7F : 0.5F);
    }

    /** The phase clip's break frame: the veil tears open (phase 2), the breast seal bursts (phase 3). */
    static void phaseBreak(ServerLevel level, TheVeilWarden warden, int phase) {
        Vec3 chest = warden.position().add(0.0, 6.0, 0.0);
        particle(level, ParticleTypes.CLOUD, chest, 200, 2.5, 0.2);
        if (phase >= 3) {
            particle(level, ParticleTypes.END_ROD, chest, 80, 0.6, 0.25);
            sound(level, chest, SoundEvents.GLASS_BREAK, 3.0F, 0.5F);
        } else {
            sound(level, chest, SoundEvents.SOUL_ESCAPE.value(), 4.0F, 0.5F);
        }
    }

    /** Before the rear sweep: the mantle's mist puffs out behind it. */
    static void rearWarning(ServerLevel level, TheVeilWarden warden, Vec3 behind) {
        particle(level, ParticleTypes.CLOUD, behind.add(0.0, 3.0, 0.0), 30, 1.2, 0.04);
        sound(level, behind, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 3.0F, 0.4F);
    }

    /** The path the tips of {@code blades} will take, as soul fire on the floor. */
    static void markPath(ServerLevel level, Frame frame, List<VeilBlade> blades) {
        for (VeilBlade blade : blades) {
            for (int i = 0; i <= 4; i++) {
                float angle = blade.fromDeg() + (blade.toDeg() - blade.fromDeg()) * i / 4.0F;
                particle(level, ParticleTypes.SOUL_FIRE_FLAME, frame.at(angle, blade.tipDist()).add(0.0, 0.15, 0.0), 1,
                        0.03, 0.0);
            }
        }
    }

    /** The thrust's lane: its two edges out to {@code length}. */
    static void markLane(ServerLevel level, Frame frame, double length, double halfWidth) {
        for (double d = 1.0; d <= length; d += 0.75) {
            float angle = (float) Math.toDegrees(Math.atan2(halfWidth, d));
            double out = Math.hypot(d, halfWidth);
            particle(level, ParticleTypes.SOUL_FIRE_FLAME, frame.at(angle, out).add(0.0, 0.15, 0.0), 1, 0.03, 0.0);
            particle(level, ParticleTypes.SOUL_FIRE_FLAME, frame.at(-angle, out).add(0.0, 0.15, 0.0), 1, 0.03, 0.0);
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

    /** The lock: the aim is final. */
    static void glint(ServerLevel level, Vec3 tip) {
        particle(level, ParticleTypes.END_ROD, tip, 6, 0.15, 0.02);
        sound(level, tip, SoundEvents.AMETHYST_BLOCK_CHIME, 2.0F, 1.5F);
    }

    static void swept(ServerLevel level, Vec3 at) {
        particle(level, ParticleTypes.SWEEP_ATTACK, at, 2, 0.6, 0.0);
    }

    static void thrusted(ServerLevel level, Frame frame, double length) {
        for (double d = 2.0; d <= length; d += 1.5) {
            particle(level, ParticleTypes.CLOUD, frame.at(0.0F, d).add(0.0, 1.5, 0.0), 4, 0.3, 0.05);
        }
        sound(level, frame.at(0.0F, 0.0), SoundEvents.TRIDENT_THROW.value(), 4.0F, 0.6F);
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
        sound(level, at, SoundEvents.ANVIL_LAND, 3.0F, 0.5F);
        sound(level, at, SoundEvents.GENERIC_EXPLODE.value(), 1.0F, 0.8F);
    }

    /** The slam's shock where it runs now. */
    static void shockRing(ServerLevel level, Vec3 centre, double radius) {
        int steps = Math.max(8, (int) (radius * 6));
        for (int i = 0; i < steps; i++) {
            double angle = Math.PI * 2.0 * i / steps;
            particle(level, ParticleTypes.CLOUD, centre.add(Math.cos(angle) * radius, 0.3, Math.sin(angle) * radius), 1,
                    0.1, 0.02);
        }
    }

    /** Dying: the mantle's mist rises off it while it fades, thinning toward the end. */
    static void fading(ServerLevel level, TheVeilWarden warden, double progress) {
        int count = (int) (10 * (1.0 - progress)) + 2;
        for (int i = 0; i < count; i++) {
            Vec3 at = warden.position().add((level.random.nextDouble() - 0.5) * 3.0, level.random.nextDouble() * 8.0,
                    (level.random.nextDouble() - 0.5) * 3.0);
            level.sendParticles(ParticleTypes.CLOUD, at.x, at.y, at.z, 0, 0.0, 1.0, 0.0, 0.04);
        }
    }

    static void vanished(ServerLevel level, TheVeilWarden warden) {
        particle(level, ParticleTypes.CLOUD, warden.position().add(0.0, 4.0, 0.0), 150, 1.8, 0.05);
    }

    /** Where it will come out of the mist: a column of mist turning in, thicker as the moment nears. */
    static void mistColumn(ServerLevel level, Vec3 at, double progress) {
        for (int i = 0; i < 3 + (int) (progress * 6); i++) {
            double angle = level.random.nextDouble() * Math.PI * 2.0;
            double out = 1.6 * (1.0 - progress) + 0.4;
            Vec3 from = at.add(Math.cos(angle) * out, level.random.nextDouble() * 8.0, Math.sin(angle) * out);
            // Count 0: the offset is the particle's direction of flight, toward the column's middle.
            level.sendParticles(ParticleTypes.CLOUD, from.x, from.y, from.z, 0, -Math.cos(angle), 0.0, -Math.sin(angle),
                    0.05);
        }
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
