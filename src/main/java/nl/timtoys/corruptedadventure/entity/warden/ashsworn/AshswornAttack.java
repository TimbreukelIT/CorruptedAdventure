package nl.timtoys.corruptedadventure.entity.warden.ashsworn;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenAttackSpec;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenMoves;

/**
 * The Ashsworn's attacks, each with its spec; the attack runner times them, {@link AshswornStrikes} does what they do,
 * and the warden picks the next one when one ends ({@link AshswornWarden#attackEnded}).
 */
public enum AshswornAttack implements WardenMoves<AshswornWarden> {
    SWEEP(AshswornMotion.SWEEP),
    SLAM(AshswornMotion.SLAM),
    GRAB(AshswornMotion.GRAB),
    /** The grip of phases 2 and 3: the slam follows on its handover tick. */
    GRAB_STRING(AshswornMotion.GRAB_STRING),
    GRAB_TO_SLAM(AshswornMotion.GRAB_TO_SLAM),
    BACKHAND(AshswornMotion.BACKHAND);

    final WardenAttackSpec spec;

    AshswornAttack(WardenAttackSpec spec) {
        this.spec = spec;
    }

    /** Whether it swings the sword through the air, and so has a {@link SwordArc} per damage tick. */
    boolean swings() {
        return this == SWEEP || this == BACKHAND;
    }

    /** Whether it drives the sword into the floor, and so sends out the shock. */
    boolean slams() {
        return this == SLAM || this == GRAB_TO_SLAM;
    }

    boolean grips() {
        return this == GRAB || this == GRAB_STRING;
    }

    /** Whether only his sword reaches: then he walks up before he strikes. */
    boolean melee() {
        return !grips();
    }

    @Override
    public void begin(AshswornWarden warden, WardenAttackSpec spec) {
        if (warden.level() instanceof ServerLevel level) {
            warden.strikes().begin(level, this);
        }
    }

    @Override
    public void tell(AshswornWarden warden, int t) {
        if (warden.level() instanceof ServerLevel level) {
            warden.strikes().tell(level, this, t);
        }
    }

    @Override
    public void lock(AshswornWarden warden, float aimYaw) {
        if (warden.level() instanceof ServerLevel level) {
            warden.strikes().lock(level, this);
        }
    }

    @Override
    public void land(AshswornWarden warden, int t, int index) {
        if (warden.level() instanceof ServerLevel level) {
            warden.strikes().land(level, this, index);
        }
    }

    /** The sweep and the slams carry him one block forward over the four ticks before the blow; the others stand. */
    @Override
    public Vec3 step(AshswornWarden warden, int t) {
        if (this == BACKHAND || grips()) {
            return Vec3.ZERO;
        }
        int blow = spec.activeStart();
        return t > blow - AshswornMotion.STEP_TICKS && t <= blow ? new Vec3(0.0, 0.0, AshswornMotion.STEP) : Vec3.ZERO;
    }

    @Override
    public void end(AshswornWarden warden, boolean completed) {
        warden.attackEnded(this, completed);
    }
}
