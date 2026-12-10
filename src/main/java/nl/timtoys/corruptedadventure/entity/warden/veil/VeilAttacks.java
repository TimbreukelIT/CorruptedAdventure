package nl.timtoys.corruptedadventure.entity.warden.veil;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.config.VeilWardenConfig;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * What The Veil Warden's attacks do, tick by tick, each announced before it lands: the blade's path glows on the floor
 * and follows its aim until the lock, the thrust's lane, the lantern drawing in light, the slam's circle. The blades hit
 * only where they pass in that tick ({@link VeilBlade}). The attack runner calls in here through {@link VeilAttack}.
 * Server only.
 */
final class VeilAttacks {
    /** A blow reaches up to this high over its feet (a fighter on a pillar top is out of reach). */
    private static final double HEIGHT = 6.0;

    private final TheVeilWarden warden;
    /** The fighters the slam's shock already hit (it runs out over three ticks, each is hit once). */
    private final Set<UUID> shaken = new HashSet<>();

    VeilAttacks(TheVeilWarden warden) {
        this.warden = warden;
    }

    private static VeilWardenConfig config() {
        return ServerConfig.VEIL_WARDEN;
    }

    void begin(ServerLevel level, VeilAttack attack) {
        shaken.clear();
        Vec3 chest = warden.position().add(0.0, 5.0, 0.0);
        switch (attack) {
            case SWEEP, SWEEP_RAGE -> VeilEffects.sound(level, chest, VeilEffects.Cue.SWORD_RAISED);
            case THRUST -> VeilEffects.sound(level, chest, VeilEffects.Cue.STAFF_DRAWN);
            case FLASH -> VeilEffects.sound(level, chest, VeilEffects.Cue.LANTERN_CHARGE);
            case STRIKE -> VeilEffects.sound(level, chest, VeilEffects.Cue.OUT_OF_THE_MIST);
            case SLAM -> VeilEffects.sound(level, chest, VeilEffects.Cue.SLAM_ROAR);
            case REAR_SWEEP -> VeilEffects.rearWarning(level, warden, local(180.0F, 2.5));
        }
    }

    /** Every tick before the blow: the telegraph, from its aim now (so it follows until the lock). */
    void tell(ServerLevel level, VeilAttack attack, int t) {
        int blow = attack.spec.activeStart();
        if (t == blow - 3 && attack != VeilAttack.FLASH && attack != VeilAttack.SLAM) {
            VeilEffects.sound(level, warden.position(), VeilEffects.Cue.SWING);
        }
        if (t % 3 != 0) {
            return;
        }
        switch (attack) {
            case SWEEP, SWEEP_RAGE, REAR_SWEEP -> {
                if (t >= 3) {
                    VeilEffects.markPath(level, this::local, blades(attack));
                }
            }
            case THRUST -> VeilEffects.markLane(level, this::local, VeilWardenMotion.reach(VeilWardenMotion.THRUST_STAFF),
                    VeilWardenMotion.THRUST_HALF_WIDTH);
            case FLASH -> VeilEffects.gather(level, lantern(), t / (double) blow);
            case STRIKE -> {
                VeilEffects.gather(level, lantern(), t / (double) blow);
                VeilEffects.markPath(level, this::local, blades(attack));
            }
            case SLAM -> VeilEffects.markCircle(level, slamPoint(), config().slamRadius.get());
        }
    }

    /** The aim is final: a glint on the blade and a short ring say so. */
    void lock(ServerLevel level, VeilAttack attack) {
        if (attack == VeilAttack.FLASH) {
            return;
        }
        if (attack == VeilAttack.SLAM) {
            VeilEffects.glint(level, slamPoint().add(0.0, 1.0, 0.0));
            return;
        }
        VeilBlade first = blades(attack).getFirst();
        VeilEffects.glint(level, local(first.fromDeg(), first.tipDist()).add(0.0, first.tipUp(), 0.0));
    }

    /** Damage tick {@code index} of the window (0 on the first). */
    void land(ServerLevel level, VeilAttack attack, int index) {
        switch (attack) {
            case SWEEP, SWEEP_RAGE -> cut(level, blades(attack).get(index), index, config().sweepDamage.get(), 1.1);
            case STRIKE -> cut(level, blades(attack).get(index), index, config().strikeDamage.get(), 0.9);
            case REAR_SWEEP -> cut(level, blades(attack).get(index), index, config().rearDamage.get(), 1.3);
            case THRUST -> thrust(level, VeilWardenMotion.THRUST_STAFF.get(index), index);
            case FLASH -> flash(level);
            case SLAM -> slam(level, index);
        }
    }

    private static List<VeilBlade> blades(VeilAttack attack) {
        return switch (attack) {
            case SWEEP -> VeilWardenMotion.SWEEP_BLADE;
            case SWEEP_RAGE -> VeilWardenMotion.SWEEP_RAGE_BLADE;
            case STRIKE -> VeilWardenMotion.STRIKE_BLADE;
            case REAR_SWEEP -> VeilWardenMotion.REAR_BLADE;
            case THRUST -> VeilWardenMotion.THRUST_STAFF;
            case FLASH, SLAM -> List.of();
        };
    }

    // ------------------------------------------------------------------------------------------------ blows

    /**
     * One tick of a sword cut: the wedge the blade crosses now. Close in, under the blade, the arm and the hilt catch a
     * fighter for a share of it and throw them out to where the blade reaches (no safe spot against its legs).
     */
    private void cut(ServerLevel level, VeilBlade blade, int index, double factor, double knockback) {
        if (index == 0) {
            VeilEffects.sound(level, warden.position(), VeilEffects.Cue.CUT);
        }
        float middle = (blade.fromDeg() + blade.toDeg()) / 2.0F;
        VeilEffects.swept(level, local(middle, blade.tipDist() * 0.8).add(0.0, blade.tipUp() + 0.5, 0.0));
        double under = config().underBladeShare.get();
        for (ServerPlayer player : prey(level)) {
            Vec3 local = toLocal(player.position());
            double feetUp = player.getY() - warden.getY();
            Vec3 push = player.position().subtract(warden.position());
            if (blade.hits(local.x, local.z, feetUp, player.getBbHeight())) {
                hit(player, factor, push, knockback);
            } else if (under > 0.0 && blade.hitsUnder(local.x, local.z, feetUp, player.getBbHeight())) {
                hit(player, factor * under, push, knockback);
            }
        }
    }

    private void thrust(ServerLevel level, VeilBlade staff, int index) {
        if (index == 0) {
            VeilEffects.thrusted(level, this::local, staff.tipDist());
        }
        Vec3 aim = local(0.0F, 1.0).subtract(warden.position());
        for (ServerPlayer player : prey(level)) {
            Vec3 local = toLocal(player.position());
            if (staff.hitsLane(local.x, local.z, player.getY() - warden.getY(), player.getBbHeight(),
                    VeilWardenMotion.THRUST_HALF_WIDTH)) {
                hit(player, config().thrustDamage.get(), aim, 1.7);
            }
        }
    }

    /** Behind a pillar the light does not reach you. */
    private void flash(ServerLevel level) {
        Vec3 lantern = lantern();
        for (ServerPlayer player : prey(level)) {
            if (VeilStrikes.near(warden.position(), player.position(), config().flashRadius.get())
                    && warden.hasLineOfSight(player)) {
                player.addEffect(new MobEffectInstance(MobEffects.BLINDNESS, config().flashBlindTicks.get()), warden);
                hit(player, config().flashDamage.get(), player.position().subtract(warden.position()), 1.8);
            }
        }
        VeilEffects.flashed(level, lantern);
    }

    /** The shock runs out from where the sword lands: a third of the radius more each tick, each fighter hit once. */
    private void slam(ServerLevel level, int index) {
        Vec3 at = slamPoint();
        double radius = config().slamRadius.get() * (index + 1) / VeilWardenMotion.SLAM.activeTicks();
        if (index == 0) {
            VeilEffects.slammed(level, at, config().slamRadius.get());
        }
        VeilEffects.shockRing(level, at, radius);
        for (ServerPlayer player : prey(level)) {
            if (VeilStrikes.near(at, player.position(), radius) && shaken.add(player.getUUID())) {
                hit(player, config().slamDamage.get(), player.position().subtract(at), 1.0);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ helpers

    /** The fighters it may hit: down to the bottom of the collapsed pit (no place to hide), up to {@link #HEIGHT}. */
    private List<ServerPlayer> prey(ServerLevel level) {
        double floor = warden.getY();
        return level.getPlayers(player -> warden.isPrey(player)
                && player.getY() > floor + VeilCloisterLayout.BED && player.getY() < floor + HEIGHT);
    }

    private void hit(ServerPlayer prey, double factor, Vec3 push, double knockback) {
        float damage = (float) (warden.getAttributeValue(Attributes.ATTACK_DAMAGE) * factor);
        if (prey.hurt(warden.damageSources().mobAttack(warden), damage) && push.horizontalDistanceSqr() > 1.0E-4) {
            Vec3 away = new Vec3(push.x, 0.0, push.z).normalize();
            prey.knockback(knockback, -away.x, -away.z);
            prey.hurtMarked = true;
        }
    }

    /** The world point {@code distance} out at {@code angle} degrees from its aim (positive: its left), on its floor. */
    Vec3 local(float angle, double distance) {
        double left = distance * Mth.sin(angle * Mth.DEG_TO_RAD);
        double forward = distance * Mth.cos(angle * Mth.DEG_TO_RAD);
        return warden.position().add(fromLocal(left, forward));
    }

    private Vec3 fromLocal(double left, double forward) {
        float yaw = warden.attackRunner().aimYaw() * Mth.DEG_TO_RAD;
        double sin = Mth.sin(yaw);
        double cos = Mth.cos(yaw);
        return new Vec3(left * cos - forward * sin, 0.0, forward * cos + left * sin);
    }

    /** {@code world} as (left, up, forward) of its feet and aim. */
    private Vec3 toLocal(Vec3 world) {
        float yaw = warden.attackRunner().aimYaw() * Mth.DEG_TO_RAD;
        double sin = Mth.sin(yaw);
        double cos = Mth.cos(yaw);
        double dx = world.x - warden.getX();
        double dz = world.z - warden.getZ();
        return new Vec3(dx * cos + dz * sin, world.y - warden.getY(), -dx * sin + dz * cos);
    }

    private Vec3 slamPoint() {
        return local(0.0F, VeilWardenMotion.SLAM_AHEAD);
    }

    /** Where the lantern hangs at the height of a flash (its right hand, the staff raised). */
    Vec3 lantern() {
        return warden.position().add(fromLocal(-VeilWardenMotion.LANTERN_RIGHT, VeilWardenMotion.LANTERN_FORWARD))
                .add(0.0, VeilWardenMotion.LANTERN_UP, 0.0);
    }
}
