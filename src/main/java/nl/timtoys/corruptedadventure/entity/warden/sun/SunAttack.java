package nl.timtoys.corruptedadventure.entity.warden.sun;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenAttackSpec;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenMoves;

/**
 * The Sun Warden's attacks, each with its spec; the attack runner times them, {@link SunAttacks} does what they do, and
 * the warden picks the next one when one ends ({@link SunWarden#attackEnded}).
 */
public enum SunAttack implements WardenMoves<SunWarden> {
    SWEEP(SunWardenMotion.SWEEP),
    /** The first blow of a string in phases 2 and 3; the backhand follows on its handover tick. */
    SWEEP_STRING(SunWardenMotion.SWEEP_STRING),
    SWEEP_RETURN(SunWardenMotion.SWEEP_RETURN),
    THROW(SunWardenMotion.THROW),
    SPIKES(SunWardenMotion.SPIKES),
    STORM_CALL(SunWardenMotion.STORM_CALL),
    REAR_STRIKE(SunWardenMotion.REAR_STRIKE),
    LUNGE_SWEEP(SunWardenMotion.LUNGE_SWEEP);

    /** Blocks it steps forward on each of the sweep's step ticks (MOTION §5.0 Q3: the sweep carries it 0.8). */
    private static final double SWEEP_STEP = 0.2;

    final WardenAttackSpec spec;

    SunAttack(WardenAttackSpec spec) {
        this.spec = spec;
    }

    /** Whether it swings the glaive's blade, and so has a {@link GlaiveArc} per damage tick. */
    boolean sweeps() {
        return this == SWEEP || this == SWEEP_STRING || this == SWEEP_RETURN || this == LUNGE_SWEEP;
    }

    @Override
    public void begin(SunWarden warden, WardenAttackSpec spec) {
        if (warden.level() instanceof ServerLevel level) {
            warden.attacks().begin(level, this);
        }
    }

    @Override
    public void tell(SunWarden warden, int t) {
        if (warden.level() instanceof ServerLevel level) {
            warden.attacks().tell(level, this, t);
        }
    }

    @Override
    public void lock(SunWarden warden, float aimYaw) {
        if (warden.level() instanceof ServerLevel level) {
            warden.attacks().lock(level, this, aimYaw);
        }
    }

    @Override
    public void land(SunWarden warden, int t, int index) {
        if (warden.level() instanceof ServerLevel level) {
            warden.attacks().land(level, this, index);
        }
    }

    @Override
    public Vec3 step(SunWarden warden, int t) {
        int first = spec.activeStart() - 3;
        return switch (this) {
            case SWEEP, SWEEP_STRING -> t >= first && t <= spec.activeStart()
                    ? new Vec3(0.0, 0.0, SWEEP_STEP) : Vec3.ZERO;
            case LUNGE_SWEEP -> t >= spec.activeStart() && t < spec.activeStart() + 4
                    ? new Vec3(0.0, 0.0, SunWardenMotion.LUNGE_DISTANCE / 4.0) : Vec3.ZERO;
            default -> Vec3.ZERO;
        };
    }

    @Override
    public void end(SunWarden warden, boolean completed) {
        warden.attackEnded(this, completed);
    }
}
