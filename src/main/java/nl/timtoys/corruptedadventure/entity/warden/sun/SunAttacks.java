package nl.timtoys.corruptedadventure.entity.warden.sun;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.registry.ModBlocks;
import nl.timtoys.corruptedadventure.temple.sun.SunTempleShape;

import java.util.ArrayList;
import java.util.List;

/**
 * What the Sun Warden's attacks do, tick by tick, each announced before it lands: the glaive's arc glows on the floor,
 * the sand fist is drawn far back, the ground boils where spikes come up, and the storm call swells before its gust.
 * Server only.
 */
final class SunAttacks {
    private static final double ORB_SPEED = 1.15;
    private static final int SPIKE_STAY = 30;
    private static final double GUST_RADIUS = SunTempleShape.FLOOR_RADIUS * 0.9;

    private final SunWarden warden;
    private final List<Orb> orbs = new ArrayList<>();
    private final List<Vec3> spikeSpots = new ArrayList<>();
    private final List<BlockPos> spikeBlocks = new ArrayList<>();
    private int spikeTicks;

    private static final class Orb {
        private Vec3 at;
        private final Vec3 velocity;
        private int age;

        private Orb(Vec3 at, Vec3 velocity) {
            this.at = at;
            this.velocity = velocity;
        }
    }

    SunAttacks(SunWarden warden) {
        this.warden = warden;
    }

    void reset() {
        orbs.clear();
        spikeSpots.clear();
        if (warden.level() instanceof ServerLevel level) {
            lowerSpikes(level);
        }
    }

    void begin(ServerLevel level, SunAttack attack) {
        switch (attack) {
            case SWEEP -> play(level, SoundEvents.IRON_GOLEM_ATTACK, 0.5F);
            case THROW -> play(level, SoundEvents.SAND_BREAK, 0.5F);
            case SPIKES -> markSpikes(level);
            case STORM_CALL -> play(level, SoundEvents.RAVAGER_ROAR, 0.6F);
        }
    }

    /** Ticks of the running attack; {@code tick} counts from 1. */
    void tick(ServerLevel level, SunAttack attack, int tick) {
        switch (attack) {
            case SWEEP -> {
                if (tick < attack.hit && tick % 4 == 0) {
                    showArc(level);
                } else if (tick == attack.hit) {
                    sweep(level);
                }
            }
            case THROW -> {
                if (tick == attack.hit) {
                    throwOrb(level);
                }
            }
            case SPIKES -> {
                if (tick < attack.hit && tick % 3 == 0) {
                    boil(level);
                } else if (tick == attack.hit) {
                    raiseSpikes(level);
                }
            }
            case STORM_CALL -> {
                if (tick % 3 == 0) {
                    sand(level, warden.position().add(0.0, 1.0, 0.0), 30, 4.0);
                }
                if (tick == attack.hit) {
                    gust(level);
                }
            }
        }
    }

    /** Every fight tick, whatever the warden does: orbs in flight and spikes standing. */
    void tickWorld(ServerLevel level) {
        orbs.removeIf(orb -> fly(level, orb));
        if (spikeTicks > 0 && --spikeTicks == 0) {
            lowerSpikes(level);
        }
    }

    // ------------------------------------------------------------------------------------------------ sweep

    private void showArc(ServerLevel level) {
        double reach = SunWardenConfig.SWEEP_REACH.get();
        double facing = Math.toRadians(warden.yBodyRot + 90.0F);
        for (int i = -9; i <= 9; i++) {
            double angle = facing + i * Math.PI / 18.0;
            level.sendParticles(ParticleTypes.SMALL_FLAME, warden.getX() + Math.cos(angle) * reach, warden.getY() + 0.2,
                    warden.getZ() + Math.sin(angle) * reach, 1, 0.1, 0.05, 0.1, 0.0);
        }
    }

    private void sweep(ServerLevel level) {
        double reach = SunWardenConfig.SWEEP_REACH.get();
        Vec3 facing = Vec3.directionFromRotation(0.0F, warden.yBodyRot);
        play(level, SoundEvents.PLAYER_ATTACK_SWEEP, 0.5F);
        for (int i = -6; i <= 6; i++) {
            double angle = Math.atan2(facing.z, facing.x) + i * Math.PI / 12.0;
            level.sendParticles(ParticleTypes.SWEEP_ATTACK, warden.getX() + Math.cos(angle) * reach * 0.7,
                    warden.getY() + 1.5, warden.getZ() + Math.sin(angle) * reach * 0.7, 1, 0.0, 0.0, 0.0, 0.0);
        }
        float damage = (float) warden.getAttributeValue(Attributes.ATTACK_DAMAGE);
        for (ServerPlayer player : prey(level)) {
            Vec3 to = player.position().subtract(warden.position());
            double flat = Math.sqrt(to.x * to.x + to.z * to.z);
            // The front half circle, low: a player on a pillar or far behind is clear of it.
            if (flat <= reach && Math.abs(to.y) < 3.0 && to.x * facing.x + to.z * facing.z >= -0.1 * flat
                    && player.hurt(warden.damageSources().mobAttack(warden), damage)) {
                shove(player, to, 1.4, 0.45);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ sand fist

    private void throwOrb(ServerLevel level) {
        if (warden.getTarget() == null) {
            return;
        }
        Vec3 right = Vec3.directionFromRotation(0.0F, warden.yBodyRot + 90.0F);
        Vec3 from = warden.position().add(right.scale(2.5)).add(0.0, 8.0, 0.0);
        Vec3 to = warden.getTarget().position().add(0.0, 0.9, 0.0);
        orbs.add(new Orb(from, to.subtract(from).normalize().scale(ORB_SPEED)));
        play(level, SoundEvents.SNOWBALL_THROW, 0.5F);
    }

    private boolean fly(ServerLevel level, Orb orb) {
        Vec3 next = orb.at.add(orb.velocity);
        HitResult hit = level.clip(new ClipContext(orb.at, next, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, warden));
        boolean struck = hit.getType() != HitResult.Type.MISS;
        Vec3 at = struck ? hit.getLocation() : next;
        for (ServerPlayer player : prey(level)) {
            if (player.getBoundingBox().inflate(1.0).clip(orb.at, at).isPresent()) {
                at = player.position().add(0.0, 0.9, 0.0);
                struck = true;
                break;
            }
        }
        orb.at = at;
        sand(level, at, 22, 0.55);
        if (!struck && ++orb.age < 60) {
            return false;
        }
        burst(level, at);
        return true;
    }

    private void burst(ServerLevel level, Vec3 at) {
        sand(level, at, 90, 1.8);
        level.playSound(null, BlockPos.containing(at), SoundEvents.SAND_BREAK, SoundSource.HOSTILE, 3.0F, 0.6F);
        for (ServerPlayer player : prey(level)) {
            if (player.position().add(0.0, 0.9, 0.0).distanceToSqr(at) <= 3.0 * 3.0
                    && player.hurt(warden.damageSources().mobAttack(warden), SunWardenConfig.THROW_DAMAGE.get().floatValue())) {
                // "Throws back": away from the warden, hard.
                shove(player, player.position().subtract(warden.position()), 1.8, 0.5);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 40, 0), warden);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ spikes

    private void markSpikes(ServerLevel level) {
        spikeSpots.clear();
        Vec3 center = warden.arenaCenter();
        for (ServerPlayer player : prey(level)) {
            spikeSpots.add(new Vec3(player.getBlockX() + 0.5, center.y, player.getBlockZ() + 0.5));
        }
        for (int i = 0; i < 12; i++) {
            double angle = warden.getRandom().nextDouble() * Math.PI * 2;
            double radius = 4.0 + warden.getRandom().nextDouble() * (SunTempleShape.FLOOR_RADIUS - 6.0);
            spikeSpots.add(new Vec3(Math.floor(center.x + Math.cos(angle) * radius) + 0.5, center.y,
                    Math.floor(center.z + Math.sin(angle) * radius) + 0.5));
        }
        play(level, SoundEvents.SAND_HIT, 0.4F);
    }

    private void boil(ServerLevel level) {
        BlockParticleOption crumbs = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.SAND.defaultBlockState());
        for (Vec3 spot : spikeSpots) {
            level.sendParticles(crumbs, spot.x, spot.y + 0.3, spot.z, 8, 0.4, 0.1, 0.4, 0.05);
        }
    }

    private void raiseSpikes(ServerLevel level) {
        lowerSpikes(level);
        for (Vec3 spot : spikeSpots) {
            for (ServerPlayer player : prey(level)) {
                double dx = player.getX() - spot.x;
                double dz = player.getZ() - spot.z;
                if (dx * dx + dz * dz <= 1.4 * 1.4 && player.getY() < spot.y + 2.5
                        && player.hurt(warden.damageSources().mobAttack(warden), SunWardenConfig.SPIKE_DAMAGE.get().floatValue())) {
                    shove(player, new Vec3(dx, 0.0, dz), 0.2, 0.9);
                }
            }
            raiseSpike(level, spot);
        }
        spikeSpots.clear();
        spikeTicks = SPIKE_STAY;
        play(level, SoundEvents.GENERIC_EXPLODE.value(), 1.4F);
    }

    private void raiseSpike(ServerLevel level, Vec3 spot) {
        BlockState spike = ModBlocks.SCORCHED_SANDSTONE_WALL.get().defaultBlockState();
        for (int y = 0; y < 2; y++) {
            BlockPos pos = BlockPos.containing(spot.x, spot.y + y, spot.z);
            BlockState there = level.getBlockState(pos);
            if (there.isAir() || there.is(SunWardenContent.DUNE_SAND.get())) {
                level.setBlock(pos, spike, Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
                spikeBlocks.add(pos);
            }
        }
        sand(level, spot.add(0.0, 1.0, 0.0), 14, 0.6);
    }

    private void lowerSpikes(ServerLevel level) {
        Block spike = ModBlocks.SCORCHED_SANDSTONE_WALL.get();
        for (BlockPos pos : spikeBlocks) {
            if (level.getBlockState(pos).is(spike)) {
                level.levelEvent(2001, pos, Block.getId(Blocks.SAND.defaultBlockState()));
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
            }
        }
        spikeBlocks.clear();
        spikeTicks = 0;
    }

    // ------------------------------------------------------------------------------------------------ storm call

    private void gust(ServerLevel level) {
        play(level, SoundEvents.ELYTRA_FLYING, 0.6F);
        sand(level, warden.position().add(0.0, 2.0, 0.0), 200, 9.0);
        for (ServerPlayer player : prey(level)) {
            Vec3 to = player.position().subtract(warden.position());
            if (to.x * to.x + to.z * to.z <= GUST_RADIUS * GUST_RADIUS) {
                shove(player, to, 1.2, 0.35);
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, 40, 0), warden);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ shared

    private List<ServerPlayer> prey(ServerLevel level) {
        List<ServerPlayer> result = new ArrayList<>();
        for (ServerPlayer player : level.players()) {
            if (warden.isPrey(player) && player.distanceToSqr(warden) < 48.0 * 48.0) {
                result.add(player);
            }
        }
        return result;
    }

    private static void shove(ServerPlayer player, Vec3 away, double speed, double lift) {
        double flat = Math.max(0.01, Math.sqrt(away.x * away.x + away.z * away.z));
        player.setDeltaMovement(away.x / flat * speed, lift, away.z / flat * speed);
        player.hurtMarked = true;
    }

    private static void sand(ServerLevel level, Vec3 at, int count, double spread) {
        BlockParticleOption dust = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState());
        level.sendParticles(dust, at.x, at.y, at.z, count, spread * 0.5, spread * 0.5, spread * 0.5, 0.0);
    }

    private void play(ServerLevel level, SoundEvent sound, float pitch) {
        level.playSound(null, warden.blockPosition(), sound, SoundSource.HOSTILE, 3.0F, pitch);
    }
}
