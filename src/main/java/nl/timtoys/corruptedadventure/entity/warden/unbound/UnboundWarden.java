package nl.timtoys.corruptedadventure.entity.warden.unbound;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.config.UnboundWardenConfig;
import nl.timtoys.corruptedadventure.entity.warden.SealPedestalBlock;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.entity.warden.motion.CancelReason;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenAttackRunner;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenAttackSpec;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenControllers;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenGait;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenMoveControl;
import nl.timtoys.corruptedadventure.temple.unbound.ChainedPitLayout;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.HashMap;
import java.util.Map;

/**
 * The Unbound Warden, the last seal warden (boundary 4-5), fase-4-zegelwachters-concept.md. A half-unravelled knight
 * held together by chains, in {@code The Chained Pit}.
 * <ul>
 * <li>Phase 1, the warden: chained to the middle he turns after his target; sword arc, thrown chain, mantle wave. One
 * pedestal's light rests on him at a time: hits from within it count double.</li>
 * <li>Phase 2, unbound: the chains spring and he drifts over the centre; his plates circle and are thrown, the small
 * platforms break, the fighters weigh less and the mist rises.</li>
 * <li>Phase 3, the shrinking middle: he falls to the north edge and hangs half in the pit, helm broken open and the seal
 * lock bared (double); the socket platforms fall one by one and the centre crumbles from 15 across to 7.</li>
 * </ul>
 * He has no gravity. His attacks run on the shared attack runner ({@link UnboundWardenMotion}'s specs, chosen by
 * {@link UnboundRhythm}, done by {@link UnboundAttacks}); he turns only through the turning API and drifts through the
 * warden move control (MOTION §3 M4). The fall into the pit follows the {@code sink} clip on the server's clock. The
 * arena is in {@link UnboundArenaScript}, falling into the pit in {@link UnboundPitRules}.
 */
public class UnboundWarden extends SealWarden {
    /** Slots of the arena's synced numbers. */
    public static final int VALUE_BEAM = 0;
    public static final int VALUE_MIST_DEPTH = 1;
    public static final int VALUE_CENTRE_RADIUS = 2;

    public static final int WAKE_TICKS = 100;
    /** The phase clips (60) and {@code death} (100), each behind its blend. */
    private static final int PHASE_CHANGE_TICKS = UnboundTimings.PHASE_BLEND + 60;
    private static final int DEATH_TICKS = UnboundTimings.PHASE_BLEND + 100;
    /** Phase 2: he drifts no farther than this from the middle. */
    static final double WALK_REACH = ChainedPitLayout.CENTRE_RADIUS * 0.47;
    private static final double SUNK_DEPTH = 5.5;
    private static final double SUNK_BEYOND_EDGE = 2.2;
    private static final double BEAM_SOCKET_REACH = ChainedPitLayout.SOCKET_RADIUS + 0.6;
    /** Phase 3: he turns at most this far off the arena's facing, and the slam's mark stays in that cone. */
    public static final float SUNK_CONE_DEG = 50.0F;
    /** The slam's mark keeps this near where his sword lands (blocks, either way). */
    public static final double SLAM_SPREAD = 2.0;
    /** Following the crumbling edge in phase 3, blocks a tick. */
    private static final double EDGE_FOLLOW = 0.08;
    /** No more than one flinch on a doubled hit per this many ticks. */
    private static final int FLINCH_TICKS = 10;
    private static final net.minecraft.resources.ResourceLocation LOW_GRAVITY = CorruptedAdventure.id("unbound_low_gravity");
    private static final net.minecraft.resources.ResourceLocation SOFT_FALL = CorruptedAdventure.id("unbound_soft_fall");

    private static final EntityDataAccessor<Integer> DATA_BEAM =
            SynchedEntityData.defineId(UnboundWarden.class, EntityDataSerializers.INT);

    private final UnboundLockPart lock;
    private final UnboundLockPart[] parts;
    private final UnboundAttacks attacks = new UnboundAttacks(this);
    private final UnboundArenaScript script = new UnboundArenaScript();
    private int beamTicks;
    private boolean lockHit;
    /** Both sides: the phase it last saw and the ticks since it changed (the chains snap and the fall on these). */
    private int seenPhase = -1;
    private int phaseAge = Integer.MAX_VALUE / 2;
    /** Server: where the fall into the pit started. */
    private Vec3 sinkFrom = Vec3.ZERO;
    /** Server: game time from which he may choose his next attack, and when the last one ended. */
    private long nextAttackTime;
    private long lastAttackEnd;
    @Nullable
    private UnboundAttack previous;
    /** Server: what follows the attack that just ended, on the same tick (a string), and the string's length so far. */
    @Nullable
    private UnboundAttack followUp;
    private int stringLength;
    /** Server: ticks his prey has kept behind him. */
    private int behindTicks;
    private int nextFlinch;
    /** Client: the plates' circle, accumulated in world space so his turning does not drag it along. */
    private float orbitAngle;
    private float orbitAngleO;
    private float orbitSpeed = UnboundTimings.ORBIT_BOUND;
    /** Client: his lean into the drift (degrees forward and to his left). */
    private float leanForward;
    private float leanForwardO;
    private float leanLeft;
    private float leanLeftO;

    public UnboundWarden(EntityType<? extends UnboundWarden> type, Level level) {
        super(type, level);
        lock = new UnboundLockPart(this);
        parts = new UnboundLockPart[]{lock};
        // The part ids follow the parent's (NeoForge, like the ender dragon: MC-158205).
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
        setNoGravity(true);
        useWardenMoveControl();
    }

    @Override
    public WardenKind kind() {
        return WardenKind.UNBOUND;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new UnboundFightGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_BEAM, -1);
    }

    /** The pedestal whose light rests on him, 0-3, or -1. */
    public int beam() {
        return entityData.get(DATA_BEAM);
    }

    UnboundAttacks attacks() {
        return attacks;
    }

    /** Ticks since the phase changed (both sides); large when it was never seen changing. */
    public int phaseAge() {
        return phaseAge;
    }

    /** Whether the chains that bind him are still there: until they snap in the unbinding. */
    public boolean chained() {
        return phase() <= 1 || phase() == 2 && UnboundTimings.clipTick(phaseAge) < UnboundTimings.CHAINS_GONE;
    }

    // ------------------------------------------------------------------------------------------------ parts

    @Override
    public void setId(int id) {
        super.setId(id);
        if (parts != null) {
            for (int i = 0; i < parts.length; i++) {
                parts[i].setId(id + i + 1);
            }
        }
    }

    @Override
    public boolean isMultipartEntity() {
        return true;
    }

    @Override
    public PartEntity<?>[] getParts() {
        return parts;
    }

    public UnboundLockPart lockPart() {
        return lock;
    }

    /** On the chest of the pose he is in: upright, or bent over the rim in phase 3. */
    private void placeLock() {
        boolean sunk = phase() >= 3 && state() == WardenState.ACTIVE;
        boolean kneeling = state() == WardenState.SLEEPING;
        double up = sunk ? 6.4 : kneeling ? 4.9 : 6.7;
        double forward = sunk ? 2.6 : kneeling ? 1.5 : 1.4;
        Vec3 at = position().add(forward().scale(forward)).add(0.0, up, 0.0);
        Vec3 old = lock.position();
        lock.setPos(at);
        lock.xo = old.x;
        lock.yo = old.y;
        lock.zo = old.z;
        lock.xOld = old.x;
        lock.yOld = old.y;
        lock.zOld = old.z;
    }

    boolean hurtLock(DamageSource source, float amount) {
        lockHit = true;
        try {
            return hurt(source, amount);
        } finally {
            lockHit = false;
        }
    }

    @Override
    protected float modifyDamage(DamageSource source, float amount) {
        UnboundWardenConfig config = ServerConfig.UNBOUND_WARDEN;
        double factor = 1.0;
        Entity attacker = source.getEntity();
        if (attacker != null && inBeam(attacker.position())) {
            factor = config.beamDamageFactor.get();
        }
        if (lockHit && phase() >= 3) {
            factor = Math.max(factor, config.lockDamageFactor.get());
        }
        if (factor > 1.0 && isAlive() && level() instanceof ServerLevel level) {
            UnboundEffects.burst(level, UnboundEffects.CRACK, lock.position().add(0.0, 1.0, 0.0), 12, 0.7, 0.7, 0.7);
            level.playSound(null, getX(), getY() + 6.0, getZ(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 2.0F, 0.6F);
            if (tickCount >= nextFlinch && amount > 0.0F) {
                // A doubled hit makes him flinch: the plates, the crown, the lock; never his attack (MOTION 5b).
                nextFlinch = tickCount + FLINCH_TICKS;
                triggerAnim(UnboundAnimations.REACT, UnboundAnimations.FLINCH);
            }
        }
        return (float) (amount * factor);
    }

    /** Whether someone there stands in the light: by the lit pedestal, or between it and him. */
    public boolean inBeam(Vec3 from) {
        WardenArena arena = arena();
        int beam = beam();
        if (arena == null || beam < 0) {
            return false;
        }
        Vec3 pedestal = Vec3.atBottomCenterOf(arena.pedestal(beam));
        if (from.distanceTo(pedestal) <= BEAM_SOCKET_REACH) {
            return true;
        }
        double toPedestal = Math.atan2(pedestal.z - getZ(), pedestal.x - getX());
        double toAttacker = Math.atan2(from.z - getZ(), from.x - getX());
        double between = Math.atan2(Math.sin(toAttacker - toPedestal), Math.cos(toAttacker - toPedestal));
        return Math.abs(between) <= Math.toRadians(ServerConfig.UNBOUND_WARDEN.beamHalfAngle.get());
    }

    // ------------------------------------------------------------------------------------------------ fight

    @Override
    public int wakeTicks() {
        return WAKE_TICKS;
    }

    @Override
    protected int deathTicks() {
        return DEATH_TICKS;
    }

    @Override
    protected int phaseTransitionTicks(int phase) {
        return PHASE_CHANGE_TICKS;
    }

    @Override
    protected void onWakeStart() {
        resetFight();
        script.reset();
        beamTicks = 0;
        if (level() instanceof ServerLevel level) {
            level.playSound(null, getX(), getY() + 6.0, getZ(), SoundEvents.CHAIN_PLACE, SoundSource.HOSTILE, 4.0F, 0.3F);
        }
    }

    @Override
    protected void onFightStart() {
        if (level() instanceof ServerLevel level) {
            level.playSound(null, getX(), getY() + 8.0, getZ(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 3.0F, 0.6F);
        }
    }

    /** The phase clip (triggered by the base as the interrupt clip) plays; the snap and the fall follow its frames. */
    @Override
    protected void onPhaseStart(int phase) {
        // The phase clip starts on this tick: count from here, not from the tick after (the fall follows this count).
        seenPhase = phase;
        phaseAge = 0;
        followUp = null;
        stringLength = 0;
        sinkFrom = position();
        if (level() instanceof ServerLevel level) {
            level.playSound(null, getX(), getY() + 8.0, getZ(), SoundEvents.WARDEN_ANGRY, SoundSource.HOSTILE, 3.0F, 0.5F);
        }
    }

    @Override
    protected void fightTick(ServerLevel level, @Nullable WardenArena arena) {
        if (arena != null) {
            script.tick(level, arena, phase());
            tickBeam(level, arena);
            UnboundWardenConfig config = ServerConfig.UNBOUND_WARDEN;
            arena.setValue(VALUE_MIST_DEPTH, phase() >= 2 ? config.mistDepthRisen.get() : config.mistDepth.get());
            if (phase() >= 2) {
                fighters().forEach(this::weighLess);
            }
        }
        tickPhaseFrames(level);
        move(arena);
        attacks.tickWorld(level);
        tickBehind();
        startFollowUp();
    }

    /** The phase clips' frames on the server's clock: the chains snap, he roars; he grabs the edge. */
    private void tickPhaseFrames(ServerLevel level) {
        int clip = UnboundTimings.clipTick(phaseAge);
        if (phase() == 2 && clip == UnboundTimings.CHAINS_SNAP) {
            level.playSound(null, getX(), getY() + 6.0, getZ(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 4.0F, 0.3F);
            UnboundEffects.burst(level, UnboundEffects.IRON, position().add(0.0, 6.0, 0.0), 80, 2.5, 3.0, 2.5);
        } else if (phase() == 2 && clip == UnboundTimings.UNBIND_ROAR) {
            level.playSound(null, getX(), getY() + 8.0, getZ(), SoundEvents.WARDEN_ROAR, SoundSource.HOSTILE, 3.0F, 0.5F);
        } else if (phase() >= 3 && clip == UnboundTimings.SINK_GRAB) {
            Vec3 edge = position().add(forward().scale(SUNK_BEYOND_EDGE + 1.0)).add(0.0, SUNK_DEPTH, 0.0);
            level.playSound(null, edge.x, edge.y, edge.z, SoundEvents.MACE_SMASH_GROUND_HEAVY, SoundSource.HOSTILE, 3.0F, 0.5F);
            UnboundEffects.burst(level, UnboundEffects.CRACK, edge, 60, 3.0, 0.4, 1.0);
        }
    }

    @Override
    public void onFighterLeft(ServerPlayer player) {
        removeModifier(player, Attributes.GRAVITY, LOW_GRAVITY);
        removeModifier(player, Attributes.SAFE_FALL_DISTANCE, SOFT_FALL);
    }

    private void weighLess(ServerPlayer player) {
        double amount = ServerConfig.UNBOUND_WARDEN.lowGravityFactor.get() - 1.0;
        AttributeInstance gravity = player.getAttribute(Attributes.GRAVITY);
        AttributeInstance fall = player.getAttribute(Attributes.SAFE_FALL_DISTANCE);
        if (gravity != null && !gravity.hasModifier(LOW_GRAVITY)) {
            gravity.addTransientModifier(new AttributeModifier(LOW_GRAVITY, amount, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
        if (fall != null && !fall.hasModifier(SOFT_FALL)) {
            fall.addTransientModifier(new AttributeModifier(SOFT_FALL, 4.0, AttributeModifier.Operation.ADD_VALUE));
        }
    }

    private static void removeModifier(ServerPlayer player, net.minecraft.core.Holder<net.minecraft.world.entity.ai.attributes.Attribute> attribute,
                                       net.minecraft.resources.ResourceLocation id) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance != null) {
            instance.removeModifier(id);
        }
    }

    /** One pedestal at a time throws its light on him, round in turn; a fallen platform's pedestal is skipped. */
    private void tickBeam(ServerLevel level, WardenArena arena) {
        int beam = beam();
        boolean gone = beam >= 0 && !(level.getBlockState(arena.pedestal(beam)).getBlock() instanceof SealPedestalBlock);
        if (beam < 0 || gone || ++beamTicks >= ServerConfig.UNBOUND_WARDEN.beamSwitchTicks.get()) {
            beamTicks = 0;
            beam = nextLitPedestal(level, arena, beam);
            entityData.set(DATA_BEAM, beam);
            arena.setValue(VALUE_BEAM, beam + 1);
            if (beam >= 0) {
                level.playSound(null, arena.pedestal(beam), SoundEvents.BEACON_ACTIVATE, SoundSource.BLOCKS, 2.0F, 1.2F);
            }
        }
        if (beam >= 0 && tickCount % 4 == 0) {
            BlockPos pedestal = arena.pedestal(beam);
            UnboundEffects.line(level, UnboundEffects.LIGHT, Vec3.atCenterOf(pedestal).add(0.0, 0.7, 0.0),
                    lock.position().add(0.0, 1.0, 0.0), 1.2);
        }
    }

    private int nextLitPedestal(ServerLevel level, WardenArena arena, int after) {
        for (int step = 1; step <= 4; step++) {
            int index = Math.floorMod(after + step, 4);
            if (level.getBlockState(arena.pedestal(index)).getBlock() instanceof SealPedestalBlock) {
                return index;
            }
        }
        return -1;
    }

    // ------------------------------------------------------------------------------------------------ attacks

    /**
     * The gate before he drifts or strikes: fighting, not stunned, not changing phase (in phase 3 he hangs on before
     * the sink clip ends).
     */
    public boolean mayStrike() {
        return mayAttack();
    }

    /** Starts {@code attack} at {@code target} on the runner, in his stance's clip; false when he cannot. Public for tests. */
    public boolean strike(UnboundAttack attack, LivingEntity target) {
        WardenAttackSpec spec = attack.spec(phase());
        WardenAttackRunner runner = attackRunner();
        if (spec == null || runner.isRunning()) {
            return false;
        }
        attacks.prepare(target);
        // Hanging in the pit he follows his prey inside his cone only, which the attacks do themselves.
        if (!runner.start(this, spec, attack, phase() >= 3 ? null : target)) {
            return false;
        }
        stringLength = Math.max(1, stringLength);
        return true;
    }

    /** The attack after the pause, by his rhythm. */
    UnboundAttack plan(LivingEntity target) {
        boolean behind = behindTicks >= rearTicks();
        return UnboundRhythm.pick(phase(), distanceTo2d(target), behind, slamFits(target), previous, random);
    }

    /** The runner ended {@code attack}: the string goes on, or he rests. */
    void attackEnded(UnboundAttack attack, boolean completed) {
        previous = attack;
        lastAttackEnd = level().getGameTime();
        if (attack == UnboundAttack.MANTLE) {
            behindTicks = 0;
        }
        LivingEntity target = attacks.prey();
        UnboundAttack next = completed && target != null && isPrey(target)
                ? UnboundRhythm.followUp(phase(), attack, stringLength, slamFits(target)) : null;
        if (next != null) {
            followUp = next;
            stringLength++;
        } else {
            stringLength = 0;
            nextAttackTime = level().getGameTime() + UnboundRhythm.pause(phase(), random);
        }
    }

    private void startFollowUp() {
        UnboundAttack next = followUp;
        followUp = null;
        if (next == null) {
            return;
        }
        LivingEntity target = attacks.prey();
        if (!mayStrike() || target == null || !isPrey(target) || !strike(next, target)) {
            stringLength = 0;
            nextAttackTime = level().getGameTime() + UnboundRhythm.pause(phase(), random);
        }
    }

    /**
     * Counts the ticks his prey keeps behind him (more than 120 degrees off his facing); in front it starts over. While
     * he may not strike (unbinding, stunned) the count holds, so the wave never comes the moment he is free.
     */
    private void tickBehind() {
        LivingEntity target = getTarget();
        if (target == null || phase() != 2) {
            behindTicks = 0;
            return;
        }
        if (!mayStrike()) {
            return;
        }
        float off = Math.abs(Mth.wrapDegrees(yawTo(position(), target.position()) - getYRot()));
        if (off > 120.0F) {
            behindTicks++;
        } else if (off < 90.0F) {
            behindTicks = 0;
        }
    }

    boolean restedEnough() {
        return level().getGameTime() >= nextAttackTime;
    }

    int behindTicks() {
        return behindTicks;
    }

    int rearTicks() {
        return ServerConfig.UNBOUND_WARDEN.rearTicks.get();
    }

    long ticksSinceAttack() {
        return level().getGameTime() - lastAttackEnd;
    }

    /** Whether the slam can reach {@code target}: its mark, kept in his cone and near his sword, covers them. */
    boolean slamFits(LivingEntity target) {
        if (phase() < 3) {
            return false;
        }
        Vec3 mark = slamMark(target.position());
        return Math.hypot(mark.x - target.getX(), mark.z - target.getZ()) <= ServerConfig.UNBOUND_WARDEN.slamRadius.get();
    }

    // ------------------------------------------------------------------------------------------------ aiming

    /** The yaw he turns to for {@code point}; hanging in the pit, kept inside his cone. */
    float facingYaw(Vec3 point) {
        float yaw = yawTo(position(), point);
        WardenArena arena = arena();
        if (phase() < 3 || arena == null) {
            return yaw;
        }
        float facing = arena.site().facing().toYRot();
        return facing + Mth.clamp(Mth.wrapDegrees(yaw - facing), -SUNK_CONE_DEG, SUNK_CONE_DEG);
    }

    /** {@code point}, turned round him into his cone when he hangs in the pit (same distance and height). */
    Vec3 intoCone(Vec3 point) {
        float yaw = facingYaw(point);
        double distance = Math.hypot(point.x - getX(), point.z - getZ());
        return at(yaw, distance, point.y);
    }

    /** The slam's mark for {@code point}: in his cone, on the platform, near where his sword lands. Public for tests. */
    public Vec3 slamMark(Vec3 point) {
        double distance = Mth.clamp(Math.hypot(point.x - getX(), point.z - getZ()),
                UnboundWardenMotion.SLAM_REACH - SLAM_SPREAD, UnboundWardenMotion.SLAM_REACH + SLAM_SPREAD);
        return at(facingYaw(point), distance, floorY() + 0.15);
    }

    private Vec3 at(float yaw, double distance, double y) {
        float radians = yaw * Mth.DEG_TO_RAD;
        return new Vec3(getX() - Mth.sin(radians) * distance, y, getZ() + Mth.cos(radians) * distance);
    }

    /** The forward of his aim (the running attack's, else his facing). */
    Vec3 aimForward() {
        float yaw = attackRunner().aimYaw() * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
    }

    /** Where the mantle's wave starts: under him, on the platforms' floor. */
    Vec3 waveCentre() {
        return new Vec3(getX(), floorY(), getZ());
    }

    /** The platforms' floor, wherever he hangs. */
    double floorY() {
        WardenArena arena = arena();
        return arena != null ? arena.statuePosition().y : getY();
    }

    double distanceTo2d(LivingEntity target) {
        return Math.hypot(target.getX() - getX(), target.getZ() - getZ());
    }

    double attackDamage() {
        return getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    // ------------------------------------------------------------------------------------------------ movement

    /** Phase 2: he drifts; elsewhere he stands (chained) or hangs. */
    @Override
    public WardenGait gait() {
        WardenGait gait = super.gait();
        if (phase() != 2) {
            return gait;
        }
        UnboundWardenConfig config = ServerConfig.UNBOUND_WARDEN;
        double stop = config.driftStop.get();
        return new WardenGait(gait.walkTurnDeg(), gait.accelTicks(), gait.decelTicks(), gait.turnFirstDeg(), stop,
                Math.max(stop, config.driftGo.get()), true);
    }

    /** Whether a drift to {@code point} stays within his reach of the middle. */
    boolean mayDriftTo(Vec3 point) {
        WardenArena arena = arena();
        if (arena == null) {
            return true;
        }
        Vec3 home = arena.statuePosition();
        return Math.hypot(point.x - home.x, point.z - home.z) <= WALK_REACH;
    }

    /** Blocks he still drifts after he stops wanting to (his slowing down), plus a margin. */
    double brakingDistance() {
        double top = UnboundFightGoal.DRIFT_SPEED * getAttributeValue(Attributes.MOVEMENT_SPEED);
        return top * gait().decelTicks() * 0.5 + 0.3;
    }

    /** His drift now, as a share of its full speed (0 hanging still). */
    double driftShare() {
        return getMoveControl() instanceof WardenMoveControl move ? move.currentSpeed() : 0.0;
    }

    /**
     * Phase 3: the fall follows the {@code sink} clip (pulled back to the edge, then straight down, grabbing it), after
     * that he follows the crumbling edge. Phase 2: never past his reach (the drift stops short of it; this only catches
     * a push).
     */
    private void move(@Nullable WardenArena arena) {
        if (arena == null) {
            return;
        }
        if (phase() >= 3) {
            Vec3 spot = sunkSpot(arena);
            if (seenPhase == -1) {
                // Loaded hanging in the pit (his fall's count is not saved): he holds the edge at once.
                setPos(spot);
            } else if (UnboundTimings.clipTick(phaseAge) < UnboundTimings.SINK_GRAB) {
                // Where the clip has him at the end of this tick, a little ahead for the client's lag behind it.
                setPos(UnboundTimings.sinkPath(sinkFrom, spot, SUNK_DEPTH,
                        UnboundTimings.clipTick(phaseAge) + 1 + UnboundTimings.SINK_LEAD));
                turnToYaw(arena.site().facing().toYRot(), turnRates().recovery());
            } else {
                Vec3 step = spot.subtract(position());
                setPos(step.length() <= EDGE_FOLLOW ? spot : position().add(step.normalize().scale(EDGE_FOLLOW)));
            }
            setDeltaMovement(Vec3.ZERO);
            return;
        }
        // Chained he stands, unbound he glides level: no blast or push lifts him or (chained) carries him off. A blast
        // between two ticks already moved him once in this tick's travel; chained, he is put back where the tick began.
        Vec3 motion = getDeltaMovement();
        boolean chainedDown = phase() <= 1;
        setDeltaMovement(chainedDown ? Vec3.ZERO : new Vec3(motion.x, 0.0, motion.z));
        double floor = floorY();
        double x = chainedDown ? xo : getX();
        double z = chainedDown ? zo : getZ();
        if (Math.abs(getY() - floor) > 1.0E-3 || x != getX() || z != getZ()) {
            setPos(x, floor, z);
        }
        if (phase() == 2) {
            Vec3 home = arena.statuePosition();
            Vec3 from = new Vec3(getX() - home.x, 0.0, getZ() - home.z);
            if (from.length() > WALK_REACH + 0.5) {
                from = from.normalize().scale(WALK_REACH + 0.5);
                setPos(home.x + from.x, getY(), home.z + from.z);
            }
        }
    }

    private Vec3 sunkSpot(WardenArena arena) {
        double radius = arena.value(VALUE_CENTRE_RADIUS) > 0 ? arena.value(VALUE_CENTRE_RADIUS) : ChainedPitLayout.CENTRE_RADIUS;
        return arena.site().world(new Vec3(0.0, -SUNK_DEPTH, -(radius + SUNK_BEYOND_EDGE)));
    }

    Vec3 forward() {
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
    }

    // ------------------------------------------------------------------------------------------------ vanilla

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) {
            return;
        }
        tickPhaseAge();
        if (level().isClientSide()) {
            clientTick();
        } else if (state() == WardenState.WAKING && level() instanceof ServerLevel level) {
            WardenArena arena = arena();
            if (arena != null) {
                script.pullUpDrawbridge(level, arena, stateTicks());
            }
        }
        placeLock();
    }

    private void tickPhaseAge() {
        int phase = phase();
        if (seenPhase == -1) {
            // Seen for the first time (loaded, or a client starts to watch him): his phase is not new.
            seenPhase = phase;
        } else if (phase != seenPhase) {
            seenPhase = phase;
            phaseAge = 0;
        } else if (phaseAge < Integer.MAX_VALUE / 2) {
            phaseAge++;
        }
    }

    /** The plates' circle and his lean into the drift; numbers only, the renderer draws them. */
    private void clientTick() {
        boolean unbound = state() == WardenState.ACTIVE
                && (phase() >= 3 || phase() == 2 && UnboundTimings.clipTick(phaseAge) >= UnboundTimings.CHAINS_SNAP);
        float wanted = unbound ? UnboundTimings.ORBIT_UNBOUND : UnboundTimings.ORBIT_BOUND;
        orbitSpeed = Mth.approach(orbitSpeed, wanted,
                (UnboundTimings.ORBIT_UNBOUND - UnboundTimings.ORBIT_BOUND) / UnboundTimings.ORBIT_EASE);
        orbitAngleO = orbitAngle;
        orbitAngle += orbitSpeed;
        if (orbitAngle > Mth.TWO_PI) {
            orbitAngle -= Mth.TWO_PI;
            orbitAngleO -= Mth.TWO_PI;
        }
        leanForwardO = leanForward;
        leanLeftO = leanLeft;
        float forwardWanted = 0.0F;
        float leftWanted = 0.0F;
        if (state() == WardenState.ACTIVE && phase() == 2 && !isDeadOrDying()) {
            double dx = getX() - xo;
            double dz = getZ() - zo;
            float yaw = yBodyRot * Mth.DEG_TO_RAD;
            double ahead = -dx * Mth.sin(yaw) + dz * Mth.cos(yaw);
            double aside = dx * Mth.cos(yaw) + dz * Mth.sin(yaw);
            double full = UnboundFightGoal.DRIFT_SPEED * getAttributeValue(Attributes.MOVEMENT_SPEED);
            forwardWanted = (float) Mth.clamp(ahead / full, -1.0, 1.0) * UnboundTimings.LEAN_FORWARD;
            leftWanted = (float) Mth.clamp(aside / full, -1.0, 1.0) * UnboundTimings.LEAN_SIDE;
        }
        leanForward += (forwardWanted - leanForward) * UnboundTimings.LEAN_EASE;
        leanLeft += (leftWanted - leanLeft) * UnboundTimings.LEAN_EASE;
    }

    /** Client: the plates' circle in world space, radians. */
    public float orbitAngle(float partialTick) {
        return Mth.lerp(partialTick, orbitAngleO, orbitAngle);
    }

    /** Client: how far the plates circle out (1 bound; a burst when the chains snap; wider unbound). */
    public float orbitSpread() {
        if (state() != WardenState.ACTIVE || phase() < 2) {
            return 1.0F;
        }
        return phase() == 2 ? UnboundTimings.spread(UnboundTimings.clipTick(phaseAge)) : UnboundTimings.SPREAD_UNBOUND;
    }

    /** Client: his lean into the drift, degrees forward. */
    public float leanForward(float partialTick) {
        return Mth.lerp(partialTick, leanForwardO, leanForward);
    }

    /** Client: his lean into the drift, degrees toward his left. */
    public float leanLeft(float partialTick) {
        return Mth.lerp(partialTick, leanLeftO, leanLeft);
    }

    @Override
    protected void onSleep() {
        resetFight();
        script.reset();
        beamTicks = 0;
        entityData.set(DATA_BEAM, -1);
    }

    private void resetFight() {
        attacks.reset();
        followUp = null;
        previous = null;
        stringLength = 0;
        behindTicks = 0;
        nextAttackTime = 0L;
        if (getMoveControl() instanceof WardenMoveControl move) {
            move.brake();
        }
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide()) {
            attacks.reset();
            followUp = null;
        }
    }

    @Override
    protected double modelOverhang() {
        return 5.0;
    }

    @Override
    @Nullable
    protected String interruptClip(CancelReason reason) {
        return switch (reason) {
            case PHASE -> phase() >= 3 ? UnboundAnimations.SINK : UnboundAnimations.UNBIND;
            case DEATH -> WardenControllers.DEATH;
            case STUN, SLEEP -> null;
        };
    }

    // ------------------------------------------------------------------------------------------------ GeckoLib

    /**
     * MOTION MB-8: the react overlay first (only its own channels), the body last with every state and triggered clip.
     * The attacks start without a blend, so the damage tick is the clip's tick; the phase clips and death blend in.
     */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(WardenControllers.action(this, UnboundAnimations.REACT,
                Map.of(UnboundAnimations.FLINCH, UnboundAnimations.once(UnboundAnimations.FLINCH)), Map.of(), null));
        Map<String, RawAnimation> clips = new HashMap<>();
        for (String clip : UnboundWardenMotion.TRIGGERED) {
            clips.put(clip, UnboundAnimations.once(clip));
        }
        clips.put(WardenControllers.DEATH, UnboundAnimations.DEATH);
        int blend = WardenControllers.INTERRUPT_BLEND;
        controllers.add(WardenControllers.body(this, UnboundTimings.RETURN_BLEND, UnboundWarden::stateClip, clips, Map.of(
                UnboundAnimations.UNBIND, blend, UnboundAnimations.SINK, blend, WardenControllers.DEATH, blend)));
    }

    private RawAnimation stateClip() {
        if (isDeadOrDying()) {
            return UnboundAnimations.DEATH;
        }
        return switch (state()) {
            case SLEEPING -> UnboundAnimations.DORMANT;
            case WAKING -> UnboundAnimations.WAKE;
            case ACTIVE -> phase() >= 3 ? UnboundAnimations.IDLE_SUNK
                    : phase() == 2 ? UnboundAnimations.DRIFT : UnboundAnimations.IDLE;
        };
    }
}
