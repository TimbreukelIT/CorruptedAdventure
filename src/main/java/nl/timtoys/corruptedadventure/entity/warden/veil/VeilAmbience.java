package nl.timtoys.corruptedadventure.entity.warden.veil;

import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout;

/**
 * The mist its client copy puts in the world (no packets): while it sleeps, a river of mist pouring out of both gates and
 * a thin layer at ankle height in the courtyard; the same layer while it fights.
 */
final class VeilAmbience {
    private VeilAmbience() {
    }

    /** Phase 2: the rim of the clear light round each pedestal, where the warden is solid. */
    private static void sightCircles(Level level, RandomSource random, Vec3 centre) {
        double radius = ServerConfig.VEIL_WARDEN.sightCircleRadius.get();
        int p = VeilCloisterLayout.PEDESTAL;
        for (int x = -p; x <= p; x += 2 * p) {
            for (int z = -p; z <= p; z += 2 * p) {
                for (int i = 0; i < 3; i++) {
                    double angle = random.nextDouble() * Math.PI * 2.0;
                    level.addParticle(ParticleTypes.SOUL_FIRE_FLAME, centre.x + x + Math.cos(angle) * radius,
                            centre.y + 0.1, centre.z + z + Math.sin(angle) * radius, 0.0, 0.01, 0.0);
                }
            }
        }
    }

    static void clientTick(TheVeilWarden warden) {
        Level level = warden.level();
        RandomSource random = warden.getRandom();
        boolean sleeping = warden.state() == WardenState.SLEEPING;
        Vec3 centre;
        if (sleeping) {
            centre = warden.position().add(0.0, -1.0, 0.0);
        } else {
            if (warden.courtCentre().getY() == 0) {
                return;
            }
            centre = Vec3.atBottomCenterOf(warden.courtCentre());
        }
        for (int i = 0; i < 2; i++) {
            double x = centre.x + (random.nextDouble() - 0.5) * 2.0 * VeilCloisterLayout.COURT;
            double z = centre.z + (random.nextDouble() - 0.5) * 2.0 * VeilCloisterLayout.COURT;
            level.addParticle(ParticleTypes.CLOUD, x, centre.y + 0.1 + random.nextDouble() * 0.3, z,
                    (random.nextDouble() - 0.5) * 0.02, 0.0, (random.nextDouble() - 0.5) * 0.02);
        }
        if (warden.state() == WardenState.ACTIVE && warden.phase() == 2) {
            sightCircles(level, random, centre);
        }
        if (!sleeping) {
            return;
        }
        // The statue faces the front gate: the mist rolls out of both gates, along the old river bed.
        Direction front = warden.getDirection();
        Direction side = front.getClockWise();
        for (int sign = -1; sign <= 1; sign += 2) {
            for (int i = 0; i < 2; i++) {
                double along = sign * (VeilCloisterLayout.WALL + 1.0 + random.nextDouble() * 6.0);
                double across = (random.nextDouble() - 0.5) * 2.0 * VeilCloisterLayout.GATE_HALF;
                level.addParticle(ParticleTypes.CLOUD,
                        centre.x + front.getStepX() * along + side.getStepX() * across,
                        centre.y + 0.2 + random.nextDouble() * 0.6,
                        centre.z + front.getStepZ() * along + side.getStepZ() * across,
                        front.getStepX() * sign * 0.08, 0.0, front.getStepZ() * sign * 0.08);
            }
        }
    }
}
