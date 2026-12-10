package nl.timtoys.corruptedadventure.dungeon.encounter;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/**
 * What an encounter shows and sounds like (vanilla particles and sounds, server-side): the start, the mist that gathers
 * at a spawn point before a mob stands there (every spawn is announced), a statue that cracks awake, a mob called back
 * to its post, and the quiet after the last wave.
 */
final class EncounterEffects {
    private EncounterEffects() {
    }

    private static void sound(ServerLevel level, Vec3 at, SoundEvent sound, float volume, float pitch) {
        level.playSound(null, at.x, at.y, at.z, sound, SoundSource.HOSTILE, volume, pitch);
    }

    /** A player was seen: a low call from the spawn points. */
    static void started(ServerLevel level, Iterable<BlockPos> points) {
        for (BlockPos point : points) {
            Vec3 at = Vec3.atBottomCenterOf(point).add(0.0, 1.0, 0.0);
            sound(level, at, SoundEvents.TRIAL_SPAWNER_DETECT_PLAYER, 1.0F, 0.6F);
        }
    }

    /** Mist and soul light gather where a mob will stand, thicker towards the end; one breath at the start. */
    static void omen(ServerLevel level, BlockPos point, int left, int total) {
        Vec3 at = Vec3.atBottomCenterOf(point);
        double progress = 1.0 - left / (double) Math.max(1, total);
        if (left == total) {
            sound(level, at, SoundEvents.SOUL_ESCAPE.value(), 1.0F, 0.6F);
            sound(level, at, SoundEvents.TRIAL_SPAWNER_AMBIENT, 1.0F, 0.7F);
        }
        if (left % 2 == 0) {
            level.sendParticles(ParticleTypes.CLOUD, at.x, at.y + 0.3, at.z, 2 + (int) (progress * 4), 0.35, 0.15, 0.35, 0.01);
            level.sendParticles(ParticleTypes.SOUL, at.x, at.y + 0.2 + progress * 1.4, at.z, 1 + (int) (progress * 3),
                    0.25, 0.3, 0.25, 0.01);
        }
    }

    /** It stands: a puff of mist round the new body. */
    static void spawned(ServerLevel level, Mob mob) {
        level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY(0.5), mob.getZ(), 12, mob.getBbWidth() * 0.5,
                mob.getBbHeight() * 0.4, mob.getBbWidth() * 0.5, 0.02);
        sound(level, mob.position(), SoundEvents.TRIAL_SPAWNER_SPAWN_MOB, 1.0F, 0.8F);
    }

    /** A statue cracks: stone dust, a grinding at the start. */
    static void waking(ServerLevel level, Mob statue, int left, int total) {
        if (left == total) {
            sound(level, statue.position(), SoundEvents.GRINDSTONE_USE, 1.0F, 0.5F);
            sound(level, statue.position(), SoundEvents.DEEPSLATE_BREAK, 1.0F, 0.6F);
        }
        if (left % 2 == 0) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.STONE_BRICKS.defaultBlockState()),
                    statue.getX(), statue.getY(0.6), statue.getZ(), 6, statue.getBbWidth() * 0.4, statue.getBbHeight() * 0.35,
                    statue.getBbWidth() * 0.4, 0.05);
        }
    }

    static void woke(ServerLevel level, Mob mob) {
        sound(level, mob.position(), SoundEvents.STONE_BREAK, 1.0F, 0.5F);
        level.sendParticles(ParticleTypes.POOF, mob.getX(), mob.getY(0.5), mob.getZ(), 8, 0.3, 0.6, 0.3, 0.02);
    }

    /** Called back to its post: gone in mist here, there again in mist. */
    static void leashed(ServerLevel level, Vec3 from, Vec3 to) {
        level.sendParticles(ParticleTypes.CLOUD, from.x, from.y + 1.0, from.z, 10, 0.3, 0.6, 0.3, 0.02);
        level.sendParticles(ParticleTypes.CLOUD, to.x, to.y + 1.0, to.z, 10, 0.3, 0.6, 0.3, 0.02);
    }

    /** Called in under the flash: mist and soul fire rise where it stands. */
    static void summoned(ServerLevel level, Mob mob) {
        level.sendParticles(ParticleTypes.CLOUD, mob.getX(), mob.getY(0.4), mob.getZ(), 14, mob.getBbWidth() * 0.5,
                mob.getBbHeight() * 0.4, mob.getBbWidth() * 0.5, 0.02);
        level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, mob.getX(), mob.getY(0.8), mob.getZ(), 6, 0.2, 0.3, 0.2, 0.02);
        sound(level, mob.position(), SoundEvents.SOUL_ESCAPE.value(), 1.0F, 0.6F);
    }

    /** Its summoner is gone: it falls apart into mist. */
    static void faded(ServerLevel level, Mob mob) {
        level.sendParticles(ParticleTypes.CLOUD, mob.getX(), mob.getY(0.5), mob.getZ(), 18, mob.getBbWidth() * 0.5,
                mob.getBbHeight() * 0.45, mob.getBbWidth() * 0.5, 0.03);
        sound(level, mob.position(), SoundEvents.PHANTOM_FLAP, 0.8F, 0.6F);
    }

    /** The last one fell. */
    static void cleared(ServerLevel level, Vec3 at) {
        sound(level, at, SoundEvents.TRIAL_SPAWNER_CLOSE_SHUTTER, 1.0F, 0.7F);
        sound(level, at, SoundEvents.SOUL_ESCAPE.value(), 0.8F, 1.2F);
    }
}
