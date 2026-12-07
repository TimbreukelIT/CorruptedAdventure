package nl.timtoys.corruptedadventure.entity.warden.unbound;

import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** The server's particles of The Unbound Warden's attacks and arena: seen across the whole pit. */
final class UnboundEffects {
    static final ParticleOptions MIST = new DustParticleOptions(new Vector3f(0.38F, 0.52F, 0.14F), 3.0F);
    static final ParticleOptions CRACK = new DustParticleOptions(new Vector3f(1.0F, 1.0F, 1.0F), 1.4F);
    static final ParticleOptions LIGHT = new DustParticleOptions(new Vector3f(0.56F, 0.80F, 0.92F), 2.0F);
    static final ParticleOptions IRON = new DustParticleOptions(new Vector3f(0.27F, 0.28F, 0.31F), 1.8F);
    private static final double RANGE = 96.0;

    private UnboundEffects() {
    }

    static void burst(ServerLevel level, ParticleOptions particle, Vec3 at, int count, double spreadX, double spreadY,
                      double spreadZ) {
        for (ServerPlayer player : level.players()) {
            if (player.position().distanceToSqr(at) <= RANGE * RANGE) {
                level.sendParticles(player, particle, true, at.x, at.y, at.z, count, spreadX, spreadY, spreadZ, 0.0);
            }
        }
    }

    static void line(ServerLevel level, ParticleOptions particle, Vec3 from, Vec3 to, double step) {
        Vec3 along = to.subtract(from);
        int points = Math.max(1, (int) (along.length() / step));
        for (int i = 0; i <= points; i++) {
            burst(level, particle, from.add(along.scale((double) i / points)), 1, 0.0, 0.0, 0.0);
        }
    }

    /** A flat arc or circle round a point, from angle {@code from} to {@code to} (radians, 0 = +x). */
    static void arc(ServerLevel level, ParticleOptions particle, Vec3 centre, double radius, double from, double to) {
        int points = Math.max(1, (int) (radius * Math.abs(to - from) / 1.2));
        for (int i = 0; i <= points; i++) {
            double angle = from + (to - from) * i / points;
            burst(level, particle, centre.add(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius), 1, 0.05, 0.05, 0.05);
        }
    }
}
