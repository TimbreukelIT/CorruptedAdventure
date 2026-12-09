package nl.timtoys.corruptedadventure.entity.warden.unbound;

import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.config.UnboundWardenConfig;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenAttackSpec;
import nl.timtoys.corruptedadventure.temple.unbound.ChainedPitLayout;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * What the Unbound Warden's attacks do, tick by tick, each announced before it lands: the sword's arc glows where it
 * will pass, a line of light runs from his hand to where the chain will fly, mist gathers round him before the wave,
 * his hand glints before the plate leaves it, and the slam's mark follows its prey until it turns white. The attack
 * runner calls in here through {@link UnboundAttack}; the sweep hits only where the sword passes in that tick
 * ({@link SwordArc}), the chain only as far as it has run out. Server only.
 */
final class UnboundAttacks {
    private static final double CHAIN_WIDTH = 1.4;
    /** The chain runs out over this many ticks (the window's first ticks); the last one pulls. */
    private static final int CHAIN_RUN = 3;
    private static final int CHAIN_RETRACT = 8;
    /** The slam's mark grows over its window: its share of the radius per damage tick. */
    private static final double[] SLAM_GROWTH = {0.6, 0.85, 1.0};

    private final UnboundWarden warden;
    @Nullable
    private LivingEntity prey;
    /** Where the chain or plate flies (a chest), or the slam's mark; frozen at the lock. */
    private Vec3 aim = Vec3.ZERO;
    private final Set<UUID> struck = new HashSet<>();
    private final List<ServerPlayer> caught = new ArrayList<>();
    private Vec3 chainFrom = Vec3.ZERO;
    private Vec3 chainTo = Vec3.ZERO;
    private final List<Wave> waves = new ArrayList<>();
    private final List<Trail> trails = new ArrayList<>();

    /** A ring of poison mist running out over the floor from where he flung his mantle. */
    private static final class Wave {
        private final Vec3 centre;
        private final Set<UUID> struck = new HashSet<>();
        private int age;

        private Wave(Vec3 centre) {
            this.centre = centre;
        }
    }

    /** The chain drawn back to his hand. */
    private record Trail(Vec3 from, Vec3 to, int[] age) {
    }

    UnboundAttacks(UnboundWarden warden) {
        this.warden = warden;
    }

    void reset() {
        prey = null;
        struck.clear();
        caught.clear();
        waves.clear();
        trails.clear();
    }

    /** Before an attack starts: whom it is meant for. */
    void prepare(LivingEntity target) {
        prey = target;
    }

    @Nullable
    LivingEntity prey() {
        return prey;
    }

    void begin(ServerLevel level, UnboundAttack attack, WardenAttackSpec spec) {
        struck.clear();
        caught.clear();
        if (prey != null) {
            aim = aimAt(attack, prey);
        }
        switch (attack) {
            case SWEEP -> sound(level, SoundEvents.CHAIN_HIT, 2.0F, 0.5F);
            case CHAIN -> sound(level, SoundEvents.CHAIN_PLACE, 2.0F, 0.5F);
            case MANTLE -> sound(level, SoundEvents.ELDER_GUARDIAN_CURSE, 1.2F, 0.5F);
            case PLATE -> sound(level, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 2.5F, 0.5F);
            case SLAM -> sound(level, SoundEvents.WARDEN_SONIC_CHARGE, 2.0F, 0.7F);
        }
    }

    /** Every tick of the tell, from tick 0: the aim follows its prey until the lock, and the telegraph shows. */
    void tell(ServerLevel level, UnboundAttack attack, int t) {
        WardenAttackSpec spec = warden.attackRunner().current();
        if (spec == null) {
            return;
        }
        boolean locked = warden.attackRunner().isLocked();
        if (!locked && prey != null && prey.isAlive()) {
            aim = aimAt(attack, prey);
            if (warden.phase() >= 3) {
                // Hanging in the pit he turns inside his cone only; the runner has no prey to follow there.
                warden.turnToward(aim.x, aim.z, spec.trackDegPerTick());
            }
        }
        int blow = spec.activeStart();
        switch (attack) {
            case SWEEP -> {
                if (t == blow - 3) {
                    sound(level, SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.4F);
                }
                if (t >= 6 && t % 4 == 0) {
                    showSweep(level, UnboundEffects.CRACK);
                }
            }
            case CHAIN -> {
                if (t >= 6 && t % 3 == 0) {
                    Vec3 hand = hand(attack);
                    UnboundEffects.line(level, locked ? UnboundEffects.LIGHT : UnboundEffects.MIST, hand, chainEnd(hand), 1.6);
                }
            }
            case MANTLE -> {
                if (t % 2 == 0) {
                    double gather = ChainedPitLayout.CENTRE_RADIUS * 1.2 * (1.0 - (double) t / blow) + 3.0;
                    UnboundEffects.arc(level, UnboundEffects.MIST, warden.waveCentre().add(0.0, 0.6, 0.0), gather, 0.0,
                            Math.PI * 2.0);
                }
            }
            case PLATE -> {
                if (t >= 10 && t % 2 == 0) {
                    UnboundEffects.burst(level, UnboundEffects.CRACK, hand(attack), 4, 0.5, 0.5, 0.5);
                }
            }
            case SLAM -> {
                if (t == blow - 3) {
                    sound(level, SoundEvents.PLAYER_ATTACK_SWEEP, 2.0F, 0.3F);
                }
                if (t % 3 == 0) {
                    double radius = ServerConfig.UNBOUND_WARDEN.slamRadius.get();
                    ParticleOptions mark = locked ? UnboundEffects.CRACK : UnboundEffects.IRON;
                    UnboundEffects.arc(level, mark, aim, radius, 0.0, Math.PI * 2.0);
                    UnboundEffects.arc(level, mark, aim, radius * Math.min(1.0, (double) t / blow), 0.0, Math.PI * 2.0);
                }
            }
        }
    }

    /** The aim is final: the chains rattle, the slam's mark turns white. */
    void lock(ServerLevel level, UnboundAttack attack) {
        switch (attack) {
            case SWEEP, CHAIN -> sound(level, SoundEvents.CHAIN_STEP, 2.0F, 0.6F);
            case SLAM -> level.playSound(null, aim.x, aim.y, aim.z, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.HOSTILE,
                    2.0F, 0.5F);
            default -> {
            }
        }
    }

    /** Damage tick {@code index} of the window (0 on the first). */
    void land(ServerLevel level, UnboundAttack attack, int index) {
        switch (attack) {
            case SWEEP -> sweep(level, index);
            case CHAIN -> chain(level, index);
            case MANTLE -> {
                sound(level, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 3.0F, 0.5F);
                waves.add(new Wave(warden.waveCentre()));
            }
            case PLATE -> {
                UnboundPlate.throwFrom(level, warden, hand(attack), aim);
                sound(level, SoundEvents.TRIDENT_THROW.value(), 3.0F, 0.5F);
            }
            case SLAM -> slam(level, index);
        }
    }

    /** The mantle's waves and the chain drawn back, after their attack (they outlive its clip). */
    void tickWorld(ServerLevel level) {
        for (Iterator<Wave> it = waves.iterator(); it.hasNext(); ) {
            if (wave(level, it.next())) {
                it.remove();
            }
        }
        for (Iterator<Trail> it = trails.iterator(); it.hasNext(); ) {
            Trail trail = it.next();
            int age = ++trail.age()[0];
            if (age % 2 == 0) {
                double left = 1.0 - (double) age / CHAIN_RETRACT;
                UnboundEffects.line(level, UnboundEffects.IRON, trail.from(),
                        trail.from().add(trail.to().subtract(trail.from()).scale(left)), 0.8);
            }
            if (age >= CHAIN_RETRACT) {
                it.remove();
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ the attacks

    /** The sector the sword passes in this tick hits whoever the blade crosses. */
    private void sweep(ServerLevel level, int index) {
        SwordArc arc = arc(index);
        if (index == 0) {
            sound(level, SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 0.5F);
        }
        showArc(level, arc, UnboundEffects.LIGHT);
        float yaw = warden.attackRunner().aimYaw() * Mth.DEG_TO_RAD;
        double sin = Mth.sin(yaw);
        double cos = Mth.cos(yaw);
        double damage = ServerConfig.UNBOUND_WARDEN.sweepDamageFactor.get();
        for (ServerPlayer player : warden.fighters()) {
            double dx = player.getX() - warden.getX();
            double dz = player.getZ() - warden.getZ();
            double forward = -dx * sin + dz * cos;
            double left = dx * cos + dz * sin;
            if (warden.isPrey(player) && !struck.contains(player.getUUID())
                    && arc.hits(left, forward, player.getY() - warden.getY(), player.getBbHeight())) {
                struck.add(player.getUUID());
                strike(player, damage, outward(player.position()).scale(0.9).add(0.0, 0.35, 0.0));
            }
        }
    }

    private List<SwordArc> arcs() {
        return warden.phase() == 2 ? UnboundWardenMotion.SWEEP_DRIFT_ARCS : UnboundWardenMotion.SWEEP_ARCS;
    }

    private SwordArc arc(int index) {
        return arcs().get(index);
    }

    /** The chain runs out from his hand over three ticks, catching whoever its length crosses; then it pulls. */
    private void chain(ServerLevel level, int index) {
        if (index == 0) {
            chainFrom = hand(UnboundAttack.CHAIN);
            chainTo = chainEnd(chainFrom);
            sound(level, SoundEvents.CHAIN_BREAK, 3.0F, 0.7F);
        }
        if (index < CHAIN_RUN) {
            Vec3 reach = chainFrom.add(chainTo.subtract(chainFrom).scale((index + 1.0) / CHAIN_RUN));
            UnboundEffects.line(level, UnboundEffects.IRON, chainFrom, reach, 0.5);
            double damage = ServerConfig.UNBOUND_WARDEN.chainDamageFactor.get();
            for (ServerPlayer player : warden.fighters()) {
                Vec3 chest = player.position().add(0.0, 1.0, 0.0);
                if (warden.isPrey(player) && !struck.contains(player.getUUID())
                        && distanceToSegment(chest, chainFrom, reach) <= CHAIN_WIDTH) {
                    struck.add(player.getUUID());
                    caught.add(player);
                    strike(player, damage, Vec3.ZERO);
                }
            }
            return;
        }
        UnboundWardenConfig config = ServerConfig.UNBOUND_WARDEN;
        for (ServerPlayer player : caught) {
            if (player.isAlive()) {
                Vec3 to = warden.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
                double pull = config.chainPull.get() * Mth.clamp(to.length() / 20.0, 0.35, 1.0);
                player.setDeltaMovement(to.normalize().scale(pull).add(0.0, 0.45, 0.0));
                player.hurtMarked = true;
            }
        }
        caught.clear();
        trails.add(new Trail(chainFrom, chainTo, new int[1]));
    }

    /** Where the chain ends: two blocks past its aim, or at its full length. */
    private Vec3 chainEnd(Vec3 hand) {
        Vec3 along = aim.subtract(hand);
        double range = ServerConfig.UNBOUND_WARDEN.chainRange.get();
        double length = Math.min(range, along.length() + 2.0);
        return along.lengthSqr() < 1.0E-6 ? hand : hand.add(along.normalize().scale(length));
    }

    /** One ring of the wave; true when it has run its course. */
    private boolean wave(ServerLevel level, Wave wave) {
        UnboundWardenConfig config = ServerConfig.UNBOUND_WARDEN;
        double speed = config.mantleSpeed.get();
        double radius = wave.age++ * speed + 2.0;
        UnboundEffects.arc(level, UnboundEffects.MIST, wave.centre.add(0.0, 0.5, 0.0), radius, 0.0, Math.PI * 2.0);
        for (ServerPlayer player : warden.fighters()) {
            double distance = Math.hypot(player.getX() - wave.centre.x, player.getZ() - wave.centre.z);
            double height = player.getY() - wave.centre.y;
            // A jump timed well clears the wave.
            if (warden.isPrey(player) && !wave.struck.contains(player.getUUID()) && distance <= radius
                    && distance > radius - speed - 0.6 && height > -2.0 && height < 1.0) {
                wave.struck.add(player.getUUID());
                Vec3 push = new Vec3(player.getX() - wave.centre.x, 0.0, player.getZ() - wave.centre.z).normalize()
                        .scale(config.mantlePush.get()).add(0.0, 0.4, 0.0);
                strike(player, config.mantleDamageFactor.get(), push);
                if (config.mantlePoisonTicks.get() > 0) {
                    player.addEffect(new MobEffectInstance(MobEffects.POISON, config.mantlePoisonTicks.get(), 0), warden);
                }
            }
        }
        return radius >= config.mantleReach.get();
    }

    /** The sword comes down on its mark, which grows over the window. */
    private void slam(ServerLevel level, int index) {
        UnboundWardenConfig config = ServerConfig.UNBOUND_WARDEN;
        double radius = config.slamRadius.get() * SLAM_GROWTH[Math.min(index, SLAM_GROWTH.length - 1)];
        if (index == 0) {
            level.playSound(null, aim.x, aim.y, aim.z, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.HOSTILE, 3.0F, 0.6F);
            UnboundEffects.burst(level, UnboundEffects.LIGHT, aim, 40, radius * 0.5, 0.3, radius * 0.5);
        }
        UnboundEffects.arc(level, UnboundEffects.CRACK, aim, radius, 0.0, Math.PI * 2.0);
        for (ServerPlayer player : warden.fighters()) {
            if (warden.isPrey(player) && !struck.contains(player.getUUID())
                    && Math.hypot(player.getX() - aim.x, player.getZ() - aim.z) <= radius && Math.abs(player.getY() - aim.y) < 3.0) {
                struck.add(player.getUUID());
                Vec3 away = new Vec3(player.getX() - aim.x, 0.0, player.getZ() - aim.z).normalize();
                strike(player, config.slamDamageFactor.get(), away.scale(0.8).add(0.0, 0.5, 0.0));
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ aiming

    /** What {@code attack} aims at on {@code target}: a chest for the thrown ones, the mark for the slam. */
    private Vec3 aimAt(UnboundAttack attack, LivingEntity target) {
        return switch (attack) {
            case SLAM -> warden.slamMark(target.position());
            case CHAIN -> warden.intoCone(target.position().add(0.0, 1.0, 0.0));
            case PLATE -> warden.intoCone(target.position().add(0.0, 0.9, 0.0));
            default -> target.position();
        };
    }

    /** His left hand on the release frame of {@code attack} (chain or plate), from the clip, turned to his aim. */
    private Vec3 hand(UnboundAttack attack) {
        List<Vec3> hands = attack == UnboundAttack.PLATE ? UnboundWardenMotion.PLATE_HANDS : UnboundWardenMotion.CHAIN_HANDS;
        Vec3 hand = hands.get(Mth.clamp(warden.phase(), 1, hands.size()) - 1);
        return local(hand.x, hand.y, hand.z);
    }

    /** A point {@code left}/{@code up}/{@code forward} of his feet, turned to his aim. */
    private Vec3 local(double left, double up, double forward) {
        float yaw = warden.attackRunner().aimYaw() * Mth.DEG_TO_RAD;
        double sin = Mth.sin(yaw);
        double cos = Mth.cos(yaw);
        return warden.position().add(left * cos - forward * sin, up, left * sin + forward * cos);
    }

    // ------------------------------------------------------------------------------------------------ telegraphs

    /** The whole sweep's path on the floor of his reach (the tell). */
    private void showSweep(ServerLevel level, ParticleOptions particle) {
        for (int i = 0; i < UnboundWardenMotion.SWEEP_ARCS.size(); i++) {
            showArc(level, arc(i), particle);
        }
    }

    /** One sector of the sword's path, at the blade's height out at its point. */
    private void showArc(ServerLevel level, SwordArc arc, ParticleOptions particle) {
        Vec3 forward = warden.aimForward();
        double facingAngle = Math.atan2(forward.z, forward.x);
        // His left lies 90 degrees below his facing in these angles (0 = +x, turning toward +z).
        double from = facingAngle - Math.toRadians(arc.toDeg());
        double to = facingAngle - Math.toRadians(arc.fromDeg());
        Vec3 centre = warden.position().add(0.0, arc.tipUp(), 0.0);
        UnboundEffects.arc(level, particle, centre, arc.tipDist() - 0.5, from, to);
    }

    // ------------------------------------------------------------------------------------------------ helpers

    private void strike(ServerPlayer player, double factor, Vec3 velocity) {
        float damage = (float) (warden.attackDamage() * factor);
        if (damage > 0.0F && player.hurt(warden.damageSources().mobAttack(warden), damage) || factor <= 0.0) {
            if (velocity.lengthSqr() > 0.0) {
                player.setDeltaMovement(velocity);
                player.hurtMarked = true;
            }
        }
    }

    private Vec3 outward(Vec3 from) {
        return from.subtract(warden.position()).multiply(1.0, 0.0, 1.0).normalize();
    }

    private static double distanceToSegment(Vec3 point, Vec3 from, Vec3 to) {
        Vec3 along = to.subtract(from);
        double t = Mth.clamp(point.subtract(from).dot(along) / Math.max(1.0E-6, along.lengthSqr()), 0.0, 1.0);
        return point.distanceTo(from.add(along.scale(t)));
    }

    private void sound(ServerLevel level, SoundEvent event, float volume, float pitch) {
        level.playSound(null, warden.getX(), warden.getY() + 5.0, warden.getZ(), event, SoundSource.HOSTILE, volume, pitch);
    }
}
