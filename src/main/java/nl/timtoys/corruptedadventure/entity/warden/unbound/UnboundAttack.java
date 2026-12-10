package nl.timtoys.corruptedadventure.entity.warden.unbound;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenAttackSpec;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenMoves;
import org.jetbrains.annotations.Nullable;

/**
 * The Unbound Warden's attacks, each with its spec per stance (standing in phase 1, drifting in phase 2, hanging in the
 * pit in phase 3); the attack runner times them, {@link UnboundAttacks} does what they do, and the warden picks the next
 * one when one ends ({@link UnboundWarden#attackEnded}).
 */
public enum UnboundAttack implements WardenMoves<UnboundWarden> {
    SWEEP(UnboundWardenMotion.SWEEP, UnboundWardenMotion.SWEEP_DRIFT, null),
    CHAIN(UnboundWardenMotion.CHAIN, UnboundWardenMotion.CHAIN_DRIFT, UnboundWardenMotion.CHAIN_SUNK),
    MANTLE(UnboundWardenMotion.MANTLE, UnboundWardenMotion.MANTLE_DRIFT, UnboundWardenMotion.MANTLE_SUNK),
    PLATE(UnboundWardenMotion.PLATE, UnboundWardenMotion.PLATE_DRIFT, UnboundWardenMotion.PLATE_SUNK),
    SLAM(null, null, UnboundWardenMotion.SLAM);

    /** The drifting sweep's step ticks (25-28) ... */
    private static final int SWEEP_STEP_TICKS = 4;
    /** ... and the blocks it carries him forward on each (MOTION §5.0 Q3: about 0.8 in all). */
    private static final double SWEEP_STEP = UnboundWardenMotion.SWEEP_DRIFT_STEP / SWEEP_STEP_TICKS;
    /** He steps no nearer to his prey than this past the blade's inner edge. */
    private static final double SWEEP_STEP_MARGIN = 0.2;

    @Nullable
    private final WardenAttackSpec standing;
    @Nullable
    private final WardenAttackSpec drifting;
    @Nullable
    private final WardenAttackSpec hanging;

    UnboundAttack(@Nullable WardenAttackSpec standing, @Nullable WardenAttackSpec drifting,
                  @Nullable WardenAttackSpec hanging) {
        this.standing = standing;
        this.drifting = drifting;
        this.hanging = hanging;
    }

    /** Its spec in {@code phase} (1 standing, 2 drifting, 3 hanging); null when he has no such attack there. */
    @Nullable
    public WardenAttackSpec spec(int phase) {
        return phase <= 1 ? standing : phase == 2 ? drifting : hanging;
    }

    @Override
    public void begin(UnboundWarden warden, WardenAttackSpec spec) {
        if (warden.level() instanceof ServerLevel level) {
            warden.attacks().begin(level, this, spec);
        }
    }

    @Override
    public void tell(UnboundWarden warden, int t) {
        if (warden.level() instanceof ServerLevel level) {
            warden.attacks().tell(level, this, t);
        }
    }

    @Override
    public void lock(UnboundWarden warden, float aimYaw) {
        if (warden.level() instanceof ServerLevel level) {
            warden.attacks().lock(level, this);
        }
    }

    @Override
    public void land(UnboundWarden warden, int t, int index) {
        if (warden.level() instanceof ServerLevel level) {
            warden.attacks().land(level, this, index);
        }
    }

    /**
     * Drifting, the sweep carries him a little forward into the blow, as far as his reach allows, and only while his
     * prey stays beyond the blade's inner edge (a step closer would swing the blade over their head).
     */
    @Override
    public Vec3 step(UnboundWarden warden, int t) {
        WardenAttackSpec spec = spec(warden.phase());
        if (this != SWEEP || warden.phase() != 2 || spec == null
                || t < spec.activeStart() - (SWEEP_STEP_TICKS - 1) || t > spec.activeStart()) {
            return Vec3.ZERO;
        }
        LivingEntity prey = warden.attacks().prey();
        boolean roomToStep = prey != null
                && warden.distanceTo2d(prey) - SWEEP_STEP >= UnboundWardenMotion.SWEEP_DRIFT_INNER + SWEEP_STEP_MARGIN;
        if (roomToStep && warden.mayDriftTo(warden.position().add(warden.aimForward().scale(SWEEP_STEP)))) {
            return new Vec3(0.0, 0.0, SWEEP_STEP);
        }
        return Vec3.ZERO;
    }

    @Override
    public void end(UnboundWarden warden, boolean completed) {
        warden.attackEnded(this, completed);
    }
}
