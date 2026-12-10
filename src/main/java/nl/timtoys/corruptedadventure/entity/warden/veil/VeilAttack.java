package nl.timtoys.corruptedadventure.entity.warden.veil;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenAttackSpec;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenMoves;

/**
 * The Veil Warden's attacks, each with its spec; the attack runner times them, {@link VeilAttacks} does what they do,
 * and the warden picks what follows when one ends ({@link TheVeilWarden#attackEnded}).
 */
public enum VeilAttack implements WardenMoves<TheVeilWarden> {
    SWEEP(VeilWardenMotion.SWEEP, VeilAction.ATTACK),
    /** Phase 3: the opening of a string; the slam follows on its handover tick. */
    SWEEP_RAGE(VeilWardenMotion.SWEEP_RAGE_STRING, VeilAction.ATTACK),
    THRUST(VeilWardenMotion.THRUST, VeilAction.ATTACK),
    FLASH(VeilWardenMotion.FLASH, VeilAction.ATTACK),
    /** Phase 2: out of the mist, the opening of a string. */
    STRIKE(VeilWardenMotion.STRIKE_STRING, VeilAction.STRIKE),
    SLAM(VeilWardenMotion.SLAM, VeilAction.SLAM),
    REAR_SWEEP(VeilWardenMotion.REAR_SWEEP, VeilAction.ATTACK);

    /** Blocks it steps forward on each of the sweeps' four step ticks (MOTION §5.0 Q3: 0.8 in all). */
    private static final double SWEEP_STEP = 0.2;

    final WardenAttackSpec spec;
    /** What the client is told it does. */
    final VeilAction shown;

    VeilAttack(WardenAttackSpec spec, VeilAction shown) {
        this.spec = spec;
        this.shown = shown;
    }

    @Override
    public void begin(TheVeilWarden warden, WardenAttackSpec spec) {
        warden.setAction(shown);
        if (warden.level() instanceof ServerLevel level) {
            warden.attacks().begin(level, this);
        }
    }

    @Override
    public void tell(TheVeilWarden warden, int t) {
        if (warden.level() instanceof ServerLevel level) {
            warden.attacks().tell(level, this, t);
        }
    }

    @Override
    public void lock(TheVeilWarden warden, float aimYaw) {
        if (warden.level() instanceof ServerLevel level) {
            warden.attacks().lock(level, this);
        }
    }

    @Override
    public void land(TheVeilWarden warden, int t, int index) {
        if (warden.level() instanceof ServerLevel level) {
            warden.attacks().land(level, this, index);
        }
    }

    /** The lunges of the thrust, the strike and the slam, and a short step into the sweeps; never over the fallen strip. */
    @Override
    public Vec3 step(TheVeilWarden warden, int t) {
        int blow = spec.activeStart();
        double forward = switch (this) {
            case SWEEP, SWEEP_RAGE -> t > blow - 4 && t <= blow ? SWEEP_STEP : 0.0;
            case THRUST -> t > blow - 4 && t <= blow ? VeilWardenMotion.THRUST_LUNGE / 4.0 : 0.0;
            case STRIKE -> t > blow - 4 && t <= blow ? VeilWardenMotion.STRIKE_LUNGE / 4.0 : 0.0;
            case SLAM -> t > blow - 4 && t <= blow ? VeilWardenMotion.SLAM_STEP / 4.0 : 0.0;
            case FLASH, REAR_SWEEP -> 0.0;
        };
        if (forward == 0.0 || !warden.mayStepForward(forward)) {
            return Vec3.ZERO;
        }
        return new Vec3(0.0, 0.0, forward);
    }

    @Override
    public void end(TheVeilWarden warden, boolean completed) {
        warden.attackEnded(this, completed);
    }
}
