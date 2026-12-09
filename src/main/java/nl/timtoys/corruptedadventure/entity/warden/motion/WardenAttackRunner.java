package nl.timtoys.corruptedadventure.entity.warden.motion;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import org.jetbrains.annotations.Nullable;

/**
 * Runs one attack at a time on the server (MOTION MB-1): it triggers the clip, follows the target until the lock, calls
 * the warden's {@link WardenMoves} per section and moves it by the root motion. Damage falls on server ticks, never on
 * client keyframes; with the clip's blend at 0, clip time is server time.
 * <p>
 * Tick 0 runs inside {@link #start}, so an attack started from a goal or from {@code fightTick} lands on the same server
 * tick; {@link #tick} (from {@code SealWarden.tickFight}) does the rest and skips the tick it was started in.
 */
public final class WardenAttackRunner {
    /** An attack only starts when it faces its target this closely; else it turns first (MB-2). */
    public static final float START_CONE_DEG = 20.0F;
    /** A step that gets less than this share of its way is blocked, and the attack takes no further steps. */
    private static final double BLOCKED_SHARE = 0.5;

    private final SealWarden warden;
    @Nullable
    private Running<?> running;

    public WardenAttackRunner(SealWarden warden) {
        this.warden = warden;
    }

    /**
     * Starts {@code spec} with {@code moves}; false when one already runs or the warden is dead. {@code self} is the
     * warden this runner belongs to, typed for its moves.
     */
    public <W extends SealWarden> boolean start(W self, WardenAttackSpec spec, WardenMoves<W> moves,
                                                @Nullable LivingEntity target) {
        if (self != warden) {
            throw new IllegalArgumentException("a runner only runs attacks of its own warden");
        }
        if (running != null || !warden.isAlive() || warden.level().isClientSide()) {
            return false;
        }
        Running<W> attack = new Running<>(self, spec, moves, target, warden.tickCount, warden.getYRot());
        running = attack;
        warden.getNavigation().stop();
        if (warden.getMoveControl() instanceof WardenMoveControl move) {
            move.brake();
        } else {
            warden.setSpeed(0.0F);
            warden.setXxa(0.0F);
            Vec3 velocity = warden.getDeltaMovement();
            warden.setDeltaMovement(0.0, velocity.y, 0.0);
        }
        warden.triggerAnim(warden.attackController(), spec.clip());
        moves.begin(self, spec);
        warden.updateControlFlags();
        attack.run(0);
        return true;
    }

    /** One server tick; from {@code SealWarden.tickFight}, before {@code fightTick}. */
    public void tick() {
        Running<?> attack = running;
        if (attack == null || warden.tickCount == attack.startTick) {
            return;
        }
        attack.ticks++;
        if (!warden.isAlive()) {
            cancel(CancelReason.DEATH, null);
            return;
        }
        attack.run(attack.ticks);
    }

    /**
     * Breaks off the running attack (if any) and plays {@code followClip} right away, with its own blend and no stop in
     * front of it (no pop). Without a follow clip, the running clip is stopped.
     */
    public void cancel(CancelReason reason, @Nullable String followClip) {
        Running<?> attack = running;
        running = null;
        if (attack != null) {
            attack.end(false);
        }
        if (followClip != null) {
            warden.triggerAnim(warden.attackController(), followClip);
        } else if (attack != null) {
            warden.stopTriggeredAnim(warden.attackController(), attack.spec.clip());
        }
        if (attack != null) {
            warden.updateControlFlags();
        }
    }

    /** Breaks the attack off if a single hit of {@code amount} is at least its interrupt damage; true if it did. */
    public boolean hurtBy(float amount, @Nullable String followClip) {
        Running<?> attack = running;
        if (attack == null || attack.spec.interruptDamage() <= 0.0F || amount < attack.spec.interruptDamage()) {
            return false;
        }
        cancel(CancelReason.STUN, followClip);
        return true;
    }

    public boolean isRunning() {
        return running != null;
    }

    /** Ticks since the trigger (blend included); -1 when none runs. */
    public int ticks() {
        return running == null ? -1 : running.ticks;
    }

    public AttackSection section() {
        return running == null ? AttackSection.DONE : running.spec.section(running.ticks);
    }

    /** Where it aims: its own yaw while it follows the target, fixed from the lock. */
    public float aimYaw() {
        return running == null ? warden.getYRot() : running.aimYaw;
    }

    /** Whether the aim is frozen (the lock has passed). */
    public boolean isLocked() {
        return running != null && running.locked;
    }

    /**
     * Whether the head is held on the body, from the lock to the end of the active window: clients do not know the lock,
     * so the server's head is what stops the head on every client.
     */
    public boolean holdsHead() {
        return running != null && running.holdsHead();
    }

    /** The pitch it holds while {@link #holdsHead()}: its pitch at the lock. */
    public float heldPitch() {
        return running == null ? warden.getXRot() : running.lockedPitch;
    }

    /**
     * From its head turn, after the look control: holds the head again if the attack already ran this tick (started or
     * locked from a goal). Otherwise the runner's own tick, later in the entity tick, holds it.
     */
    public void holdHead() {
        Running<?> attack = running;
        if (attack != null && attack.lastRun == warden.tickCount) {
            attack.applyHeadHold();
        }
    }

    @Nullable
    public WardenAttackSpec current() {
        return running == null ? null : running.spec;
    }

    @Nullable
    public LivingEntity target() {
        return running == null ? null : running.target;
    }

    /** Whether {@code target} lies within {@link #START_CONE_DEG} of its facing, so an attack may start. */
    public boolean facing(LivingEntity target) {
        return Math.abs(Mth.wrapDegrees(SealWarden.yawTo(warden.position(), target.position()) - warden.getYRot()))
                <= START_CONE_DEG;
    }

    /** One running attack, typed for its moves. */
    private final class Running<W extends SealWarden> {
        private final W self;
        private final WardenAttackSpec spec;
        private final WardenMoves<W> moves;
        @Nullable
        private final LivingEntity target;
        private final int startTick;
        private int ticks;
        private float aimYaw;
        private float lockedPitch;
        private int lastRun = -1;
        private boolean locked;
        private boolean stepsBlocked;

        private Running(W self, WardenAttackSpec spec, WardenMoves<W> moves, @Nullable LivingEntity target, int startTick,
                        float aimYaw) {
            this.self = self;
            this.spec = spec;
            this.moves = moves;
            this.target = target;
            this.startTick = startTick;
            this.aimYaw = aimYaw;
        }

        private void run(int t) {
            AttackSection section = spec.section(t);
            if (section == AttackSection.DONE) {
                running = null;
                end(true);
                warden.updateControlFlags();
                return;
            }
            int clipTick = t - spec.blendIn();
            if (spec.tracking(t)) {
                if (target != null && target.isAlive()) {
                    warden.turnToward(target.getX(), target.getZ(), spec.trackDegPerTick());
                }
                aimYaw = warden.getYRot();
            } else if (!locked) {
                locked = true;
                aimYaw = warden.getYRot();
                lockedPitch = warden.getXRot();
                warden.stopTurning();
                if (clipTick >= 0) {
                    moves.lock(self, aimYaw);
                }
            }
            lastRun = warden.tickCount;
            applyHeadHold();
            if (clipTick < 0) {
                return;
            }
            if (section == AttackSection.STARTUP) {
                moves.tell(self, clipTick);
            } else if (section == AttackSection.ACTIVE) {
                moves.land(self, clipTick, clipTick - spec.activeStart());
            }
            if (!stepsBlocked) {
                Vec3 step = moves.step(self, clipTick);
                if (step.x != 0.0 || step.z != 0.0) {
                    applyStep(step);
                }
            }
        }

        private boolean holdsHead() {
            return locked && spec.section(ticks) != AttackSection.RECOVERY && spec.section(ticks) != AttackSection.DONE;
        }

        private void applyHeadHold() {
            if (holdsHead()) {
                warden.setYHeadRot(warden.yBodyRot);
                warden.setXRot(lockedPitch);
            }
        }

        /** Root motion: local (x left, z forward) to the aim, moved with collisions, kept inside the arena. */
        private void applyStep(Vec3 local) {
            float yaw = aimYaw * Mth.DEG_TO_RAD;
            float sin = Mth.sin(yaw);
            float cos = Mth.cos(yaw);
            Vec3 world = new Vec3(local.x * cos - local.z * sin, 0.0, local.z * cos + local.x * sin);
            Vec3 before = warden.position();
            warden.move(MoverType.SELF, world);
            WardenArena arena = warden.arena();
            if (arena != null && !arena.isInArena(warden.position())) {
                warden.setPos(before);
                stepsBlocked = true;
            } else if (warden.horizontalCollision
                    || warden.position().subtract(before).horizontalDistance() < world.horizontalDistance() * BLOCKED_SHARE) {
                stepsBlocked = true;
            }
            warden.hasImpulse = true;
        }

        private void end(boolean completed) {
            moves.end(self, completed);
        }
    }
}
