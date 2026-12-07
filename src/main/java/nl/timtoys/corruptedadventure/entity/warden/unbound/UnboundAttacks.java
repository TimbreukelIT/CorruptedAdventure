package nl.timtoys.corruptedadventure.entity.warden.unbound;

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
import nl.timtoys.corruptedadventure.temple.unbound.ChainedPitLayout;
import org.jetbrains.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * The Unbound Warden's attacks, one at a time (server). Each starts with its animation, a sound and particles that show
 * where it will strike, and only then does harm: the sword arc, the thrown chain, the mantle's wave of poison mist, the
 * thrown plate (phase 2) and the slam from the pit (phase 3).
 */
final class UnboundAttacks {
    enum Attack {
        SWEEP, CHAIN, MANTLE, PLATE, SLAM
    }

    private static final double SWEEP_HALF_ARC = Math.toRadians(100.0);
    private static final int SWEEP_TOTAL = 48;
    private static final int CHAIN_LOCK_BEFORE = 6;
    private static final double CHAIN_WIDTH = 1.4;
    private static final int PLATE_TOTAL = 40;
    private static final int SLAM_LOCK_BEFORE = 10;
    private static final int SLAM_TOTAL = 56;

    private final UnboundWarden warden;
    @Nullable
    private Attack current;
    @Nullable
    private Attack previous;
    private int ticks;
    private int cooldown;
    @Nullable
    private LivingEntity target;
    private Vec3 aim = Vec3.ZERO;
    private final Set<UUID> struck = new HashSet<>();

    UnboundAttacks(UnboundWarden warden) {
        this.warden = warden;
    }

    /** Whether he is busy: he does not turn or walk then. */
    boolean busy() {
        return current != null;
    }

    @Nullable
    Attack current() {
        return current;
    }

    void cancel() {
        if (current != null) {
            warden.stopTriggeredAnim(UnboundAnimations.ACTION, null);
        }
        current = null;
        target = null;
        struck.clear();
        cooldown = ServerConfig.UNBOUND_WARDEN.attackGapTicks.get();
    }

    void tick(ServerLevel level) {
        if (!warden.mayAttack()) {
            if (current != null) {
                cancel();
            }
            return;
        }
        if (current == null) {
            if (cooldown > 0) {
                cooldown--;
                return;
            }
            LivingEntity prey = warden.getTarget();
            if (prey != null && warden.isPrey(prey)) {
                start(level, choose(prey), prey);
            }
            return;
        }
        ticks++;
        boolean done = switch (current) {
            case SWEEP -> sweep(level);
            case CHAIN -> chain(level);
            case MANTLE -> mantle(level);
            case PLATE -> plate(level);
            case SLAM -> slam(level);
        };
        if (done) {
            previous = current;
            current = null;
            target = null;
            struck.clear();
            cooldown = ServerConfig.UNBOUND_WARDEN.attackGapTicks.get();
        }
    }

    /** What fits the phase and how far the target is, never the same twice in a row. */
    private Attack choose(LivingEntity prey) {
        int phase = warden.phase();
        boolean near = warden.horizontalDistance(prey.position()) <= ServerConfig.UNBOUND_WARDEN.sweepRange.get() - 1.0;
        List<Attack> options = new ArrayList<>();
        if (phase >= 3) {
            options.add(Attack.SLAM);
            options.add(Attack.SLAM);
            options.add(Attack.CHAIN);
            options.add(Attack.PLATE);
            options.add(Attack.MANTLE);
        } else {
            if (near) {
                options.add(Attack.SWEEP);
                options.add(Attack.SWEEP);
            } else {
                options.add(Attack.CHAIN);
                options.add(Attack.CHAIN);
            }
            options.add(Attack.MANTLE);
            if (phase == 2) {
                options.add(Attack.PLATE);
                options.add(Attack.PLATE);
            }
        }
        options.removeIf(attack -> attack == previous && options.stream().anyMatch(other -> other != previous));
        return options.get(warden.getRandom().nextInt(options.size()));
    }

    void start(ServerLevel level, Attack attack, LivingEntity prey) {
        current = attack;
        target = prey;
        ticks = 0;
        struck.clear();
        aim = prey.position();
        warden.faceNow(prey.position());
        switch (attack) {
            case SWEEP -> {
                warden.triggerAnim(UnboundAnimations.ACTION, UnboundAnimations.SWEEP);
                sound(level, SoundEvents.CHAIN_HIT, 3.0F, 0.5F);
            }
            case CHAIN -> {
                warden.triggerAnim(UnboundAnimations.ACTION, UnboundAnimations.CHAIN_THROW);
                sound(level, SoundEvents.CHAIN_PLACE, 3.0F, 0.5F);
            }
            case MANTLE -> {
                warden.triggerAnim(UnboundAnimations.ACTION, UnboundAnimations.MANTLE_SWEEP);
                sound(level, SoundEvents.ELDER_GUARDIAN_CURSE, 1.2F, 0.5F);
            }
            case PLATE -> {
                warden.triggerAnim(UnboundAnimations.ACTION, UnboundAnimations.PLATE_THROW);
                sound(level, SoundEvents.ARMOR_EQUIP_NETHERITE.value(), 3.0F, 0.5F);
            }
            case SLAM -> {
                warden.triggerAnim(UnboundAnimations.ACTION, UnboundAnimations.SLAM);
                sound(level, SoundEvents.WARDEN_SONIC_CHARGE, 2.0F, 0.7F);
            }
        }
    }

    private boolean sweep(ServerLevel level) {
        UnboundWardenConfig config = ServerConfig.UNBOUND_WARDEN;
        int hit = config.sweepHitTicks.get();
        double range = config.sweepRange.get();
        double facing = warden.facingAngle();
        Vec3 centre = warden.position().add(0.0, 1.2, 0.0);
        if (ticks < hit && ticks % 4 == 0) {
            UnboundEffects.arc(level, UnboundEffects.CRACK, centre, range, facing - SWEEP_HALF_ARC, facing + SWEEP_HALF_ARC);
        }
        if (ticks == hit) {
            sound(level, SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F, 0.4F);
            for (double radius = 4.0; radius <= range; radius += 2.5) {
                UnboundEffects.arc(level, UnboundEffects.LIGHT, centre, radius, facing - SWEEP_HALF_ARC, facing + SWEEP_HALF_ARC);
            }
            for (ServerPlayer player : warden.fighters()) {
                double height = player.getY() - warden.getY();
                if (warden.isPrey(player) && warden.horizontalDistance(player.position()) <= range && height > -3.0 && height < 6.0
                        && Math.abs(angleFrom(facing, player.position())) <= SWEEP_HALF_ARC) {
                    strike(player, config.sweepDamageFactor.get(), outward(player.position()).scale(0.9).add(0.0, 0.35, 0.0));
                }
            }
        }
        return ticks >= Math.max(SWEEP_TOTAL, hit + 20);
    }

    /** The chain follows its target, holds still a moment before it flies, and drags in whoever is in its path. */
    private boolean chain(ServerLevel level) {
        UnboundWardenConfig config = ServerConfig.UNBOUND_WARDEN;
        int release = config.chainThrowTicks.get();
        Vec3 hand = warden.handPosition();
        if (ticks < release - CHAIN_LOCK_BEFORE && target != null && target.isAlive()) {
            aim = target.position();
            warden.faceNow(aim);
        }
        Vec3 mid = aim.add(0.0, 1.0, 0.0);
        Vec3 along = mid.subtract(hand);
        double range = config.chainRange.get();
        Vec3 end = along.length() > range ? hand.add(along.normalize().scale(range)) : mid.add(along.normalize().scale(2.0));
        if (ticks < release && ticks % 3 == 0) {
            UnboundEffects.line(level, UnboundEffects.LIGHT, hand, end, 1.6);
        }
        if (ticks == release) {
            sound(level, SoundEvents.CHAIN_BREAK, 3.0F, 0.7F);
            UnboundEffects.line(level, UnboundEffects.IRON, hand, end, 0.4);
            for (ServerPlayer player : warden.fighters()) {
                Vec3 chest = player.position().add(0.0, 1.0, 0.0);
                if (warden.isPrey(player) && distanceToSegment(chest, hand, end) <= CHAIN_WIDTH) {
                    Vec3 to = warden.position().subtract(player.position()).multiply(1.0, 0.0, 1.0);
                    double pull = config.chainPull.get() * Mth.clamp(to.length() / 20.0, 0.35, 1.0);
                    strike(player, config.chainDamageFactor.get(), to.normalize().scale(pull).add(0.0, 0.45, 0.0));
                }
            }
        }
        if (ticks > release && ticks < release + 8) {
            UnboundEffects.line(level, UnboundEffects.IRON, hand, end, 0.8);
        }
        return ticks >= release + 28;
    }

    /** Mist gathers round him, then a ring of poison runs outward and shoves whoever it reaches towards the edge. */
    private boolean mantle(ServerLevel level) {
        UnboundWardenConfig config = ServerConfig.UNBOUND_WARDEN;
        int warn = config.mantleWarnTicks.get();
        Vec3 floor = warden.floorCentre();
        if (ticks < warn) {
            if (ticks % 2 == 0) {
                double gather = ChainedPitLayout.CENTRE_RADIUS * 1.2 * (1.0 - (double) ticks / warn) + 3.0;
                UnboundEffects.arc(level, UnboundEffects.MIST, floor.add(0.0, 0.6, 0.0), gather, 0.0, Math.PI * 2.0);
            }
            return false;
        }
        if (ticks == warn) {
            sound(level, SoundEvents.BREEZE_WIND_CHARGE_BURST.value(), 3.0F, 0.5F);
        }
        double speed = config.mantleSpeed.get();
        double radius = (ticks - warn) * speed + 2.0;
        UnboundEffects.arc(level, UnboundEffects.MIST, floor.add(0.0, 0.5, 0.0), radius, 0.0, Math.PI * 2.0);
        for (ServerPlayer player : warden.fighters()) {
            double distance = Math.hypot(player.getX() - floor.x, player.getZ() - floor.z);
            double height = player.getY() - floor.y;
            // A jump timed well clears the wave.
            if (warden.isPrey(player) && !struck.contains(player.getUUID()) && distance <= radius && distance > radius - speed - 0.6
                    && height > -2.0 && height < 1.0) {
                struck.add(player.getUUID());
                Vec3 push = new Vec3(player.getX() - floor.x, 0.0, player.getZ() - floor.z).normalize()
                        .scale(config.mantlePush.get()).add(0.0, 0.4, 0.0);
                strike(player, config.mantleDamageFactor.get(), push);
                if (config.mantlePoisonTicks.get() > 0) {
                    player.addEffect(new MobEffectInstance(MobEffects.POISON, config.mantlePoisonTicks.get(), 0), warden);
                }
            }
        }
        return radius >= config.mantleReach.get() && ticks >= warn + 20;
    }

    private boolean plate(ServerLevel level) {
        UnboundWardenConfig config = ServerConfig.UNBOUND_WARDEN;
        int release = config.plateWindupTicks.get();
        Vec3 from = warden.position().add(0.0, 9.0, 0.0).add(warden.forward().scale(2.5));
        if (ticks < release) {
            if (target != null && target.isAlive()) {
                aim = target.position();
                warden.faceNow(aim);
            }
            if (ticks % 2 == 0) {
                UnboundEffects.burst(level, UnboundEffects.CRACK, from, 6, 0.8, 0.8, 0.8);
            }
        } else if (ticks == release) {
            UnboundPlate.throwFrom(level, warden, from, aim.add(0.0, 0.9, 0.0));
            sound(level, SoundEvents.TRIDENT_THROW.value(), 3.0F, 0.5F);
        }
        return ticks >= Math.max(PLATE_TOTAL, release + 10);
    }

    /** The sword comes down on a marked circle on the platform; the mark stops moving before it falls. */
    private boolean slam(ServerLevel level) {
        UnboundWardenConfig config = ServerConfig.UNBOUND_WARDEN;
        int hit = config.slamHitTicks.get();
        double radius = config.slamRadius.get();
        if (ticks < hit - SLAM_LOCK_BEFORE && target != null && target.isAlive()) {
            aim = target.position();
        }
        Vec3 mark = new Vec3(aim.x, warden.floorCentre().y + 0.15, aim.z);
        if (ticks < hit && ticks % 3 == 0) {
            UnboundEffects.arc(level, UnboundEffects.CRACK, mark, radius, 0.0, Math.PI * 2.0);
            UnboundEffects.arc(level, UnboundEffects.CRACK, mark, radius * (double) ticks / hit, 0.0, Math.PI * 2.0);
        }
        if (ticks == hit) {
            sound(level, SoundEvents.MACE_SMASH_GROUND_HEAVY, 3.0F, 0.6F);
            UnboundEffects.burst(level, UnboundEffects.LIGHT, mark, 40, radius * 0.5, 0.3, radius * 0.5);
            for (ServerPlayer player : warden.fighters()) {
                if (warden.isPrey(player) && Math.hypot(player.getX() - mark.x, player.getZ() - mark.z) <= radius
                        && Math.abs(player.getY() - mark.y) < 3.0) {
                    Vec3 away = new Vec3(player.getX() - mark.x, 0.0, player.getZ() - mark.z).normalize();
                    strike(player, config.slamDamageFactor.get(), away.scale(0.8).add(0.0, 0.5, 0.0));
                }
            }
        }
        return ticks >= Math.max(SLAM_TOTAL, hit + 20);
    }

    private void strike(ServerPlayer player, double factor, Vec3 velocity) {
        float damage = (float) (warden.attackDamage() * factor);
        if (damage > 0.0F && player.hurt(warden.damageSources().mobAttack(warden), damage) || factor <= 0.0) {
            player.setDeltaMovement(velocity);
            player.hurtMarked = true;
        }
    }

    private Vec3 outward(Vec3 from) {
        return from.subtract(warden.position()).multiply(1.0, 0.0, 1.0).normalize();
    }

    private double angleFrom(double facing, Vec3 point) {
        double angle = Math.atan2(point.z - warden.getZ(), point.x - warden.getX()) - facing;
        return Math.atan2(Math.sin(angle), Math.cos(angle));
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
