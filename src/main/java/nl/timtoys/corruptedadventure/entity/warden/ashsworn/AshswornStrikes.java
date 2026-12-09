package nl.timtoys.corruptedadventure.entity.warden.ashsworn;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.AshswornConfig;
import nl.timtoys.corruptedadventure.config.ServerConfig;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * What the Ashsworn's attacks do, tick by tick, each announced where it will fall: the sweep's arc and the backhand's
 * flare in flames on the floor, the slam's ring, the grip's line of smoke. The attack runner calls in here through
 * {@link AshswornAttack}; the swings hit only where the sword passes in that tick ({@link SwordArc}), the slam's shock
 * runs out from where the blade struck, ring by ring. Server only.
 */
final class AshswornStrikes {
    /** The grip catches those within this of its line. */
    private static final double GRIP_WIDTH = 2.5;
    /** The telegraphs start once he has shifted his weight. */
    private static final int TELL_FROM = 6;

    private final AshswornWarden warden;
    /** Who the running slam's shock already struck. */
    private final Set<UUID> struck = new HashSet<>();

    AshswornStrikes(AshswornWarden warden) {
        this.warden = warden;
    }

    void reset() {
        struck.clear();
    }

    void begin(ServerLevel level, AshswornAttack attack) {
        struck.clear();
        switch (attack) {
            case SWEEP, BACKHAND -> play(level, SoundEvents.BLAZE_AMBIENT, 0.5F);
            case SLAM -> play(level, SoundEvents.WARDEN_SONIC_CHARGE, 0.5F);
            case GRAB, GRAB_STRING -> play(level, SoundEvents.SOUL_ESCAPE.value(), 0.5F);
            case GRAB_TO_SLAM -> play(level, SoundEvents.WARDEN_SONIC_CHARGE, 0.6F);
        }
    }

    /** Every tick of the tell, from tick 0: the telegraph follows the aim until the lock and holds after it. */
    void tell(ServerLevel level, AshswornAttack attack, int t) {
        int blow = attack.spec.activeStart();
        if (attack.swings() && t == blow - 3) {
            play(level, SoundEvents.PLAYER_ATTACK_SWEEP, 0.5F);
        }
        boolean locked = warden.attackRunner().isLocked();
        // The slam out of the grip is already half raised: its ring shows at once.
        if ((t < TELL_FROM && attack != AshswornAttack.GRAB_TO_SLAM) || t % (locked ? 2 : 3) != 0) {
            return;
        }
        switch (attack) {
            case SWEEP -> showArc(level, AshswornMotion.SWEEP_ARCS);
            case BACKHAND -> showArc(level, AshswornMotion.BACKHAND_ARCS);
            case SLAM -> showRing(level, AshswornMotion.SLAM_FORWARD);
            case GRAB_TO_SLAM -> showRing(level, AshswornMotion.GRAB_SLAM_FORWARD);
            case GRAB, GRAB_STRING -> showLine(level);
        }
    }

    /** The aim is final: a short hiss from the blade. */
    void lock(ServerLevel level, AshswornAttack attack) {
        play(level, SoundEvents.FIRE_EXTINGUISH, attack.grips() ? 0.5F : 0.7F);
    }

    /** Damage tick {@code index} of the window (0 on the first). */
    void land(ServerLevel level, AshswornAttack attack, int index) {
        switch (attack) {
            case SWEEP -> swing(level, AshswornMotion.SWEEP_ARCS.get(index), index);
            case BACKHAND -> swing(level, AshswornMotion.BACKHAND_ARCS.get(index), index);
            case SLAM -> shock(level, attack, AshswornMotion.SLAM_FORWARD, index);
            case GRAB_TO_SLAM -> shock(level, attack, AshswornMotion.GRAB_SLAM_FORWARD, index);
            case GRAB, GRAB_STRING -> grip(level);
        }
    }

    // ------------------------------------------------------------------------------------------------ swings

    /** The sword's path of the coming blow, as flames on the floor under its tip. */
    private void showArc(ServerLevel level, List<SwordArc> arcs) {
        for (SwordArc arc : arcs) {
            for (int i = 0; i < 3; i++) {
                float angle = arc.fromDeg() + SwordArc.wrap(arc.toDeg() - arc.fromDeg()) * i / 3.0F;
                Vec3 at = local(angle, arc.tipDist());
                level.sendParticles(ParticleTypes.SMALL_FLAME, at.x, warden.getY() + 0.15, at.z, 1, 0.1, 0.0, 0.1, 0.0);
            }
        }
    }

    /** One tick of a swing: the wedge the sword crosses now. */
    private void swing(ServerLevel level, SwordArc arc, int index) {
        AshswornConfig config = ServerConfig.ASHSWORN;
        if (index == 0) {
            play(level, SoundEvents.FIRECHARGE_USE, 0.5F);
        }
        // The trail of the blade, low and thin: it must not fill the eyes of whoever stands in it.
        Vec3 tip = local(arc.middleDeg(), arc.tipDist() * 0.8);
        level.sendParticles(ParticleTypes.SMALL_FLAME, tip.x, warden.getY() + arc.tipUp() + 0.4, tip.z, 3, 0.3, 0.2, 0.3, 0.01);
        level.sendParticles(ParticleTypes.LAVA, tip.x, warden.getY() + arc.tipUp() + 0.4, tip.z, 1, 0.2, 0.1, 0.2, 0.0);
        float damage = warden.attackDamage();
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
                shove(player, new Vec3(dx, 0.0, dz), config.sweepKnockback.get() * 0.5, 0.4);
                player.igniteForSeconds(2.0F);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ slam

    /** The ring the shock will run out to, round the spot the blade will strike. */
    private void showRing(ServerLevel level, double forward) {
        double radius = ServerConfig.ASHSWORN.slamRadius.get();
        Vec3 middle = local(0.0F, forward);
        for (int a = 0; a < 360; a += 9) {
            double r = a * Mth.DEG_TO_RAD;
            level.sendParticles(ParticleTypes.FLAME, middle.x + Math.cos(r) * radius, warden.getY() + 0.15,
                    middle.z + Math.sin(r) * radius, 1, 0.1, 0.0, 0.1, 0.0);
        }
    }

    /**
     * One tick of the slam's shock (MOTION §5.0 Q2): the ring between last tick's radius and this one's, round the spot
     * the blade struck. Whoever is off the floor as it passes is spared; each fighter is struck once.
     */
    private void shock(ServerLevel level, AshswornAttack attack, double forward, int index) {
        AshswornConfig config = ServerConfig.ASHSWORN;
        int count = attack.spec.activeTicks();
        double reach = config.slamRadius.get();
        double outer = AshswornMotion.waveRadius(index, count, AshswornMotion.WAVE_START, reach);
        // Below 0 on the first tick, so whoever stands on the very spot of the blade is hit too.
        double inner = index == 0 ? -1.0 : AshswornMotion.waveRadius(index - 1, count, AshswornMotion.WAVE_START, reach);
        Vec3 middle = local(0.0F, forward);
        if (index == 0) {
            level.sendParticles(ParticleTypes.EXPLOSION, middle.x, middle.y + 0.5, middle.z, 2, 0.8, 0.2, 0.8, 0.0);
            level.playSound(null, middle.x, middle.y, middle.z, SoundEvents.GENERIC_EXPLODE.value(), warden.getSoundSource(),
                    3.0F, 0.6F);
            warden.openSeal(config.sealOpenTicks.get());
        }
        BlockParticleOption rubble = new BlockParticleOption(ParticleTypes.BLOCK, Blocks.BASALT.defaultBlockState());
        int points = (int) Math.max(8, outer * 4);
        for (int i = 0; i < points; i++) {
            double r = i * Math.PI * 2.0 / points;
            level.sendParticles(rubble, middle.x + Math.cos(r) * outer, middle.y + 0.2, middle.z + Math.sin(r) * outer, 2,
                    0.2, 0.0, 0.2, 0.05);
        }
        float damage = (float) (warden.attackDamage() * config.slamDamageFactor.get());
        for (ServerPlayer player : prey(level)) {
            double dx = player.getX() - middle.x;
            double dz = player.getZ() - middle.z;
            double flat = Math.sqrt(dx * dx + dz * dz);
            if (flat > inner && flat <= outer && player.onGround() && Math.abs(player.getY() - warden.getY()) < 3.0
                    && !struck.contains(player.getUUID())
                    && player.hurt(warden.damageSources().mobAttack(warden), damage)) {
                struck.add(player.getUUID());
                player.push(0.0, 0.6, 0.0);
                player.hurtMarked = true;
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ grip

    /** The grip's line on the floor, along his aim. */
    private void showLine(ServerLevel level) {
        double range = ServerConfig.ASHSWORN.grabRange.get();
        for (double d = 2.0; d < range; d += 1.0) {
            Vec3 p = local(0.0F, d);
            level.sendParticles(ParticleTypes.SMOKE, p.x, warden.getY() + 0.15, p.z, 1, 0.25, 0.0, 0.25, 0.0);
        }
    }

    /** The haul: whoever stands on the line is torn toward his feet. */
    private void grip(ServerLevel level) {
        AshswornConfig config = ServerConfig.ASHSWORN;
        Vec3 way = Vec3.directionFromRotation(0.0F, warden.attackRunner().aimYaw());
        for (ServerPlayer player : prey(level)) {
            Vec3 to = player.position().subtract(warden.position());
            double along = to.x * way.x + to.z * way.z;
            double off = Math.abs(to.x * way.z - to.z * way.x);
            if (along > 0.0 && along <= config.grabRange.get() && off <= GRIP_WIDTH) {
                player.hurt(warden.damageSources().mobAttack(warden), config.grabDamage.get().floatValue());
                double pull = Math.min(2.4, 0.4 + along * 0.1);
                player.setDeltaMovement(-way.x * pull, 0.45, -way.z * pull);
                player.hurtMarked = true;
                level.sendParticles(ParticleTypes.SMOKE, player.getX(), player.getY() + 0.2, player.getZ(), 10,
                        0.4, 0.1, 0.4, 0.02);
            }
        }
        play(level, SoundEvents.FIRECHARGE_USE, 0.4F);
    }

    // ------------------------------------------------------------------------------------------------ shared

    private List<ServerPlayer> prey(ServerLevel level) {
        return level.getEntitiesOfClass(ServerPlayer.class, warden.getBoundingBox().inflate(60.0), warden::isPrey);
    }

    /** A point {@code distance} out at {@code angle} (degrees from the aim, positive to his left), at his feet. */
    private Vec3 local(float angle, double distance) {
        float yaw = (warden.attackRunner().aimYaw() - angle) * Mth.DEG_TO_RAD;
        // Yaw 0 looks south (+z); his left is then east (+x).
        return new Vec3(warden.getX() - Mth.sin(yaw) * distance, warden.getY(), warden.getZ() + Mth.cos(yaw) * distance);
    }

    private static void shove(ServerPlayer player, Vec3 away, double speed, double lift) {
        double flat = Math.max(0.01, Math.sqrt(away.x * away.x + away.z * away.z));
        player.setDeltaMovement(away.x / flat * speed, lift, away.z / flat * speed);
        player.hurtMarked = true;
    }

    private void play(ServerLevel level, SoundEvent sound, float pitch) {
        level.playSound(null, warden.getX(), warden.getY() + 5.0, warden.getZ(), sound, warden.getSoundSource(), 3.0F, pitch);
    }
}
