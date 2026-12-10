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
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.registry.ModBlocks;
import nl.timtoys.corruptedadventure.temple.sun.SunTempleShape;

import java.util.ArrayList;
import java.util.List;

/**
 * What the Sun Warden's attacks do, tick by tick, each announced before it lands: the glaive's arc glows on the floor,
 * the sand fist is drawn far back, the ground boils where spikes come up, and the storm call swells before its gust.
 * The attack runner calls in here through {@link SunAttack}; the sweeps hit only where the glaive passes in that tick
 * ({@link GlaiveArc}). Server only.
 */
final class SunAttacks {
    private static final double ORB_SPEED = 1.15;
    private static final int SPIKE_STAY = 30;
    private static final double GUST_RADIUS = SunTempleShape.FLOOR_RADIUS * 0.9;
    /** The storm call bares its heart this many ticks into the tell (arms up). */
    private static final int STORM_HEART_OPENS = 4;

    private final SunWarden warden;
    private final List<Orb> orbs = new ArrayList<>();
    private final List<Vec3> spikeSpots = new ArrayList<>();
    private final List<BlockPos> spikeBlocks = new ArrayList<>();
    /** The first this many spike spots are under the fighters (they follow until the lock); the rest are random. */
    private int preySpots;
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
        preySpots = 0;
        if (warden.level() instanceof ServerLevel level) {
            lowerSpikes(level);
        }
    }

    void begin(ServerLevel level, SunAttack attack) {
        switch (attack) {
            // A stone creak as it plants its feet; the blade's own sounds come on the frames of the blow.
            case SWEEP, SWEEP_STRING, LUNGE_SWEEP -> play(level, SoundEvents.BASALT_BREAK, 0.5F);
            case SWEEP_RETURN, REAR_STRIKE -> play(level, SoundEvents.BASALT_BREAK, 0.6F);
            case THROW -> play(level, SoundEvents.SAND_BREAK, 0.5F);
            case SPIKES -> {
                markSpikes(level);
                play(level, SoundEvents.SAND_HIT, 0.4F);
            }
            case STORM_CALL -> play(level, SoundEvents.RAVAGER_ROAR, 0.6F);
        }
    }

    /** Every tick of the tell, from tick 0: the telegraph (the sweep's arc on the floor, boiling sand, the swelling storm). */
    void tell(ServerLevel level, SunAttack attack, int t) {
        int blow = attack.spec.activeStart();
        if (attack.sweeps() && t == blow - 3) {
            play(level, SoundEvents.PLAYER_ATTACK_SWEEP, 0.5F);
        }
        switch (attack) {
            case SWEEP, SWEEP_STRING, LUNGE_SWEEP -> {
                if (t >= 4 && t % 4 == 0) {
                    // The lunge lands each next arc a step further on (SunAttack.step): the flames show where.
                    showArc(level, arcsOf(attack),
                            attack == SunAttack.LUNGE_SWEEP ? SunWardenMotion.LUNGE_DISTANCE / 4.0 : 0.0);
                }
            }
            case SPIKES -> {
                if (!warden.attackRunner().isLocked()) {
                    followPrey(level);
                }
                if (t % 3 == 0) {
                    boil(level);
                }
            }
            case STORM_CALL -> {
                if (t == STORM_HEART_OPENS) {
                    warden.setCalling(true);
                }
                if (t % 3 == 0) {
                    sand(level, warden.position().add(0.0, 1.0, 0.0), 30, 4.0);
                }
            }
            case REAR_STRIKE -> {
                if (t == 0) {
                    play(level, SoundEvents.RAVAGER_STEP, 0.5F);
                }
            }
            default -> {
            }
        }
    }

    /** The aim is final: the spikes' spots stay where they are now, and a short sound says so. */
    void lock(ServerLevel level, SunAttack attack, float aimYaw) {
        if (attack == SunAttack.SPIKES) {
            play(level, SoundEvents.SAND_HIT, 0.6F);
        }
    }

    /** Damage tick {@code index} of the window (0 on the first). */
    void land(ServerLevel level, SunAttack attack, int index) {
        switch (attack) {
            case SWEEP, SWEEP_STRING, SWEEP_RETURN, LUNGE_SWEEP -> sweep(level, arcsOf(attack).get(index), index);
            case THROW -> throwOrb(level);
            case SPIKES -> raiseSpikes(level);
            case STORM_CALL -> gust(level);
            case REAR_STRIKE -> rearStrike(level);
        }
    }

    private static List<GlaiveArc> arcsOf(SunAttack attack) {
        return switch (attack) {
            case SWEEP -> SunWardenMotion.SWEEP_ARCS;
            case SWEEP_STRING -> SunWardenMotion.SWEEP_RAGE_ARCS;
            case SWEEP_RETURN -> SunWardenMotion.SWEEP_RETURN_ARCS;
            case LUNGE_SWEEP -> SunWardenMotion.LUNGE_ARCS;
            default -> List.of();
        };
    }

    /** Every fight tick, whatever the warden does: orbs in flight and spikes standing. */
    void tickWorld(ServerLevel level) {
        orbs.removeIf(orb -> fly(level, orb));
        if (spikeTicks > 0 && --spikeTicks == 0) {
            lowerSpikes(level);
        }
    }

    // ------------------------------------------------------------------------------------------------ sweep

    /**
     * The blade's path of the coming blow, as flames on the floor under the tips (MB: follows the aim until the lock).
     * {@code stepPerArc}: blocks it has moved forward by the time each next arc lands (the lunge), at most its distance.
     */
    private void showArc(ServerLevel level, List<GlaiveArc> arcs, double stepPerArc) {
        float from = arcs.getFirst().fromDeg();
        float to = arcs.getLast().toDeg();
        for (int i = 0; i <= 12; i++) {
            float angle = from + (to - from) * i / 12.0F;
            int arc = Math.min(arcs.size() - 1, i * arcs.size() / 13);
            double ahead = Math.min(arc * stepPerArc, SunWardenMotion.LUNGE_DISTANCE);
            Vec3 at = local(angle, arcs.get(arc).tipDist()).add(local(0.0F, ahead)).subtract(warden.position());
            level.sendParticles(ParticleTypes.SMALL_FLAME, at.x, warden.getY() + 0.2, at.z, 1, 0.1, 0.05, 0.1, 0.0);
        }
    }

    /** One tick of a sweep: the wedge the glaive crosses now. */
    private void sweep(ServerLevel level, GlaiveArc arc, int index) {
        if (index == 0) {
            play(level, SoundEvents.IRON_GOLEM_ATTACK, 0.5F);
        }
        float middle = (arc.fromDeg() + arc.toDeg()) / 2.0F;
        Vec3 tip = local(middle, arc.tipDist() * 0.85);
        level.sendParticles(ParticleTypes.SWEEP_ATTACK, tip.x, warden.getY() + arc.tipUp() + 0.4, tip.z, 1, 0.0, 0.0, 0.0, 0.0);
        sand(level, local(arc.toDeg(), arc.tipDist()).add(0.0, 0.3, 0.0), 12, 0.8);
        float damage = (float) warden.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float aim = warden.attackRunner().aimYaw() * Mth.DEG_TO_RAD;
        double sin = Mth.sin(aim);
        double cos = Mth.cos(aim);
        for (ServerPlayer player : prey(level)) {
            double dx = player.getX() - warden.getX();
            double dz = player.getZ() - warden.getZ();
            double left = dx * cos + dz * sin;
            double forward = -dx * sin + dz * cos;
            if (arc.hits(left, forward, player.getY() - warden.getY(), player.getBbHeight())
                    && player.hurt(warden.damageSources().mobAttack(warden), damage)) {
                shove(player, new Vec3(dx, 0.0, dz), 1.4, 0.45);
            }
        }
    }

    /** The glaive's foot rams down behind it. */
    private void rearStrike(ServerLevel level) {
        play(level, SoundEvents.IRON_GOLEM_ATTACK, 0.45F);
        Vec3 behind = local(180.0F, 4.0);
        sand(level, behind.add(0.0, 0.5, 0.0), 60, 2.5);
        float damage = (float) warden.getAttributeValue(Attributes.ATTACK_DAMAGE);
        float back = Mth.wrapDegrees(warden.attackRunner().aimYaw() + 180.0F);
        for (ServerPlayer player : prey(level)) {
            Vec3 to = player.position().subtract(warden.position());
            double flat = Math.sqrt(to.x * to.x + to.z * to.z);
            float off = Math.abs(Mth.wrapDegrees(SealWarden.yawTo(warden.position(), player.position()) - back));
            if (flat <= SunWardenMotion.REAR_REACH && off <= SunWardenMotion.REAR_CONE_DEG && Math.abs(to.y) < 3.0
                    && player.hurt(warden.damageSources().mobAttack(warden), damage)) {
                shove(player, to, 1.6, 0.5);
            }
        }
    }

    /** A point {@code distance} out at {@code angle} (degrees from the aim, positive to its left), on its feet's level. */
    private Vec3 local(float angle, double distance) {
        float yaw = (warden.attackRunner().aimYaw() - angle) * Mth.DEG_TO_RAD;
        // Yaw 0 looks south (+z); its left is then east (+x).
        return new Vec3(warden.getX() - Mth.sin(yaw) * distance, warden.getY(), warden.getZ() + Mth.cos(yaw) * distance);
    }

    // ------------------------------------------------------------------------------------------------ sand fist

    /** The sand fist leaves the hand on its release frame, toward where its prey stands now. */
    private void throwOrb(ServerLevel level) {
        LivingEntity target = warden.attackRunner().target();
        if (target == null) {
            return;
        }
        float aim = warden.attackRunner().aimYaw();
        Vec3 right = Vec3.directionFromRotation(0.0F, aim + 90.0F);
        Vec3 forward = Vec3.directionFromRotation(0.0F, aim);
        Vec3 from = warden.position().add(right.scale(SunWardenMotion.ORB_RIGHT)).add(forward.scale(SunWardenMotion.ORB_FORWARD))
                .add(0.0, SunWardenMotion.ORB_UP, 0.0);
        Vec3 to = target.position().add(0.0, 0.9, 0.0);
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

    /** Spots under each fighter and twelve at random; the fighters' spots follow them until the lock. */
    private void markSpikes(ServerLevel level) {
        spikeSpots.clear();
        preySpots = 0;
        followPrey(level);
        Vec3 center = warden.arenaCenter();
        for (int i = 0; i < 12; i++) {
            double angle = warden.getRandom().nextDouble() * Math.PI * 2;
            double radius = 4.0 + warden.getRandom().nextDouble() * (SunTempleShape.FLOOR_RADIUS - 6.0);
            spikeSpots.add(new Vec3(Math.floor(center.x + Math.cos(angle) * radius) + 0.5, center.y,
                    Math.floor(center.z + Math.sin(angle) * radius) + 0.5));
        }
    }

    private void followPrey(ServerLevel level) {
        spikeSpots.subList(0, preySpots).clear();
        Vec3 center = warden.arenaCenter();
        List<Vec3> spots = new ArrayList<>();
        for (ServerPlayer player : prey(level)) {
            spots.add(new Vec3(player.getBlockX() + 0.5, center.y, player.getBlockZ() + 0.5));
        }
        spikeSpots.addAll(0, spots);
        preySpots = spots.size();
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
        preySpots = 0;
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
