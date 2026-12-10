package nl.timtoys.corruptedadventure.entity.warden.sun;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.temple.sun.SunTempleShape;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import nl.timtoys.corruptedadventure.entity.warden.motion.CancelReason;
import nl.timtoys.corruptedadventure.entity.warden.motion.GaitTracker;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenAttackRunner;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenBodyController;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenControllers;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenGait;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenMoveControl;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.HashMap;
import java.util.Map;

/**
 * The Sun Warden, seal warden of boundary 2 to 3 (plate zegelwachter-grens2-3): a four-armed sandstone sentinel.
 * <ul>
 * <li>Phase 1: glaive sweep, a thrown sand fist that flings you back, sand spikes out of the floor.</li>
 * <li>Phase 2: dunes slide over the floor and four pillars collapse; it calls the storm (its seal heart lies bare then).
 * A touched seal pedestal sends out a dew wave that sweeps the sand away and stuns it, once per pedestal.</li>
 * <li>Phase 3: the storm wall closes to about half the floor, blind and hurt outside it; the heart stays bare.</li>
 * </ul>
 * The attacks are in {@link SunAttacks}, timed by the shared attack runner ({@link SunWardenMotion}'s specs) and chosen
 * by {@link SunRhythm}; the arena is in {@link SunArenaChanges}. It walks with weight and turns only through the turning
 * API (MOTION §3 M2). A stun plays {@code stagger_in}, then kneels, then {@code rise}; a phase change plays its break,
 * and the new skin, dunes or storm start on the break's frame. The client reads the synced runes, heart, storm radius
 * and arena middle and draws the storm wall's particles itself.
 */
public final class SunWarden extends SealWarden {
    private static final EntityDataAccessor<Integer> DATA_RUNES =
            SynchedEntityData.defineId(SunWarden.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_CALLING =
            SynchedEntityData.defineId(SunWarden.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<Float> DATA_STORM =
            SynchedEntityData.defineId(SunWarden.class, EntityDataSerializers.FLOAT);
    private static final EntityDataAccessor<BlockPos> DATA_CENTER =
            SynchedEntityData.defineId(SunWarden.class, EntityDataSerializers.BLOCK_POS);
    /** Height of the sun disc's middle above its feet, blocks. */
    private static final double DISC_HEIGHT = 9.5;
    /** Blocks a tick the walk clip's feet cover at speed 1 (the clip's stride over its length). */
    private static final double WALK_STRIDE = 0.16;
    private static final DustParticleOptions STORM_DUST = new DustParticleOptions(new Vector3f(0.82F, 0.66F, 0.42F), 4.0F);

    private final SunWardenPart heart;
    private final SunWardenPart[] parts;
    private final SunAttacks attacks;
    private final SunArenaChanges changes;
    /** Server: set while a hit on the heart goes through. */
    private boolean heartHit;
    /** Client: ticks since the awakening began. */
    private int wakeAge;
    /** Both sides: the phase it last saw and the ticks since it changed (the break frame shows the new phase). */
    private int seenPhase = -1;
    private int phaseAge = Integer.MAX_VALUE / 2;
    /** Server: game time from which it may choose its next attack, and when the last one ended. */
    private long nextAttackTime;
    private long lastAttackEnd;
    private long nextStormCallTime;
    /** Server: what follows the attack that just ended, on the same tick (a string). */
    @Nullable
    private SunAttack followUp;
    /** Server: no attack and no walking before this tick count (it rises from a stun, or a sweep plays out). */
    private int stillUntil;
    private boolean wasStunned;
    /** Server: ticks its prey has kept behind it. */
    private int behindTicks;

    public SunWarden(EntityType<? extends SunWarden> type, Level level) {
        super(type, level);
        heart = new SunWardenPart(this);
        parts = new SunWardenPart[] {heart};
        attacks = new SunAttacks(this);
        changes = new SunArenaChanges(this);
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
        useWardenMoveControl();
    }

    @Override
    public WardenKind kind() {
        return WardenKind.SUN;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new SunWardenFightGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_RUNES, 0);
        builder.define(DATA_CALLING, false);
        builder.define(DATA_STORM, 0.0F);
        builder.define(DATA_CENTER, BlockPos.ZERO);
    }

    /** Bit i: rune i on the loin plate is lit (pedestal i holds its crystal). */
    public int runes() {
        return entityData.get(DATA_RUNES);
    }

    /** The seal heart lies bare: during the storm call, stunned, and all of phase 3. */
    public boolean isHeartExposed() {
        return state() == WardenState.ACTIVE && (entityData.get(DATA_CALLING) || isStunned() || phase() >= 3);
    }

    /** Radius of the closing storm wall; 0 while it stands still on the rim. */
    public float stormRadius() {
        return entityData.get(DATA_STORM);
    }

    void setStormRadius(float radius) {
        entityData.set(DATA_STORM, radius);
    }

    /** The storm call bares the heart (arms up) and covers it again when it ends. */
    void setCalling(boolean calling) {
        entityData.set(DATA_CALLING, calling);
    }

    /**
     * The phase the client shows: the new one from the break frame of its phase clip on (the glaive hits the floor, the
     * disc breaks), before that the last one.
     */
    public int shownPhase() {
        int phase = phase();
        if (seenPhase != -1 && phase > seenPhase) {
            // Client: the new phase came in with a packet, its age starts on the next tick.
            return seenPhase;
        }
        if (phase <= 1) {
            return phase;
        }
        return phaseAge >= (phase == 2 ? SunWardenTimings.DUNE_BREAK : SunWardenTimings.SUN_BREAK) ? phase : phase - 1;
    }

    /** Whether the client still draws the statue's crust. */
    public boolean looksAsleep() {
        return state() == WardenState.SLEEPING
                || state() == WardenState.WAKING && wakeAge < SunWardenTimings.WAKE_CRUMBLE;
    }

    SunAttacks attacks() {
        return attacks;
    }

    // ------------------------------------------------------------------------------------------------ arena frame

    /** The temple's frame; without an arena (summoned, tests) the spot it first stood on, front to the south. */
    private WardenSite frame() {
        WardenArena arena = arena();
        if (arena != null) {
            return arena.site();
        }
        BlockPos center = entityData.get(DATA_CENTER);
        if (center.equals(BlockPos.ZERO)) {
            center = blockPosition();
            entityData.set(DATA_CENTER, center);
        }
        return new WardenSite(center, Direction.SOUTH);
    }

    /** The block at a column of the temple shape's frame, which is the temple's turned half round. */
    BlockPos arenaBlock(int x, int y, int z) {
        return frame().world(-x, y, -z);
    }

    /** The middle of the arena floor. */
    Vec3 arenaCenter() {
        return Vec3.atBottomCenterOf(frame().origin());
    }

    // ------------------------------------------------------------------------------------------------ fight

    @Override
    public int wakeTicks() {
        return SunWardenTimings.WAKE;
    }

    @Override
    protected int deathTicks() {
        return SunWardenTimings.DEATH;
    }

    // A fight can resume after a reload: without these the dew waves would all be back and the storm call ready at once.
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putInt("DewSpent", changes.spent());
        tag.putLong("NextStormCall", nextStormCallTime);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        changes.restoreSpent(tag.getInt("DewSpent"));
        nextStormCallTime = tag.getLong("NextStormCall");
    }

    @Override
    protected int phaseTransitionTicks(int phase) {
        return SunWardenTimings.PHASE_CHANGE;
    }

    @Override
    protected void onWakeStart() {
        changes.reset();
        wasStunned = false;
        entityData.set(DATA_RUNES, 15);
        entityData.set(DATA_CENTER, frame().origin());
        playSound(SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, 4.0F, 0.5F);
    }

    @Override
    protected void onFightStart() {
        playSound(SoundEvents.RAVAGER_ROAR, 4.0F, 0.5F);
    }

    /** The phase clip (triggered by the base as the interrupt clip) plays; the arena changes wait for its break frame. */
    @Override
    protected void onPhaseStart(int phase) {
        entityData.set(DATA_CALLING, false);
        followUp = null;
        // Counted from this tick, so the break lands on the clip's break frame (the client counts from the packet).
        seenPhase = phase;
        phaseAge = 0;
        playSound(SoundEvents.RAVAGER_STUNNED, 4.0F, 0.5F);
    }

    @Override
    protected void fightTick(ServerLevel level, @Nullable WardenArena arena) {
        attacks.tickWorld(level);
        tickPhaseBreak(level);
        changes.tick(level);
        tickRise();
        tickBehind();
        startFollowUp();
    }

    /** The phase clip's break frame and roar, on the server's clock (clip time = server time, blend included). */
    private void tickPhaseBreak(ServerLevel level) {
        int phase = phase();
        if (phase < 2) {
            return;
        }
        int breakTick = phase == 2 ? SunWardenTimings.DUNE_BREAK : SunWardenTimings.SUN_BREAK;
        if (phaseAge == breakTick) {
            changes.startPhase(level, phase);
            if (phase == 2) {
                // The glaive hits the floor in front of it.
                playSound(SoundEvents.GENERIC_EXPLODE.value(), 4.0F, 0.5F);
                level.sendParticles(new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState()),
                        getX(), getY() + 0.5, getZ(), 160, 4.0, 0.4, 4.0, 0.0);
            } else {
                // The sun disc behind its head breaks.
                playSound(SoundEvents.GLASS_BREAK, 4.0F, 0.5F);
                level.sendParticles(ParticleTypes.FLAME, getX(), getY() + DISC_HEIGHT, getZ(), 80, 1.5, 1.5, 1.5, 0.08);
            }
        } else if (phaseAge == (phase == 2 ? SunWardenTimings.DUNE_ROAR : SunWardenTimings.SUN_ROAR)) {
            playSound(SoundEvents.WARDEN_ROAR, 4.0F, 0.7F);
        }
    }

    /** After a stun it stands up on its glaive ({@code rise}) before it walks or strikes again. */
    private void tickRise() {
        boolean stunned = isStunned();
        if (wasStunned && !stunned && isAlive()) {
            if (!isChangingPhase()) {
                // A phase clip that took over the stagger plays on; it ends standing.
                triggerAnim(WardenControllers.BODY, SunWardenAnimations.RISE);
            }
            stillUntil = tickCount + SunWardenTimings.RISE;
        }
        wasStunned = stunned;
    }

    /** Counts the ticks its prey keeps behind it (more than 120 degrees off its facing); back in front it starts over. */
    private void tickBehind() {
        LivingEntity target = getTarget();
        if (target == null) {
            behindTicks = 0;
            return;
        }
        float off = Math.abs(Mth.wrapDegrees(yawTo(position(), target.position()) - getYRot()));
        if (off > 120.0F) {
            behindTicks++;
        } else if (off < 90.0F) {
            behindTicks = 0;
        }
    }

    private void startFollowUp() {
        SunAttack next = followUp;
        followUp = null;
        if (next == null) {
            return;
        }
        LivingEntity target = getTarget();
        if (!mayStrike() || target == null || !strike(next, target)) {
            rest(next == SunAttack.SWEEP_RETURN ? SunAttack.SWEEP_STRING : null);
        }
    }

    /** The pause after {@code ended} (null: no clip still running). */
    private void rest(@Nullable SunAttack ended) {
        nextAttackTime = level().getGameTime() + SunRhythm.pause(phase(), random);
        if (ended == SunAttack.SWEEP_STRING) {
            // Its clip runs on to its end without the backhand: it stands until then instead of sliding off planted.
            stillUntil = Math.max(stillUntil,
                    tickCount + SunWardenMotion.SWEEP_RAGE.length() - SunWardenMotion.STRING_HANDOVER);
        }
    }

    // ------------------------------------------------------------------------------------------------ attacks

    /** The gate before it walks or strikes: fighting, not stunned, not changing phase, not rising or standing still. */
    public boolean mayStrike() {
        return mayAttack() && tickCount >= stillUntil;
    }

    /** Whether its pause is over. */
    boolean restedEnough() {
        return level().getGameTime() >= nextAttackTime;
    }

    /** Ticks its prey has kept behind it. */
    int behindTicks() {
        return behindTicks;
    }

    /** Ticks since its last attack ended. */
    long ticksSinceAttack() {
        return level().getGameTime() - lastAttackEnd;
    }

    /** Starts {@code attack} at {@code target} on the runner; false when one already runs. Public for the GameTests. */
    public boolean strike(SunAttack attack, LivingEntity target) {
        WardenAttackRunner runner = attackRunner();
        boolean started = runner.start(this, attack.spec, attack, target);
        if (started && attack == SunAttack.STORM_CALL) {
            // From its start, not its plan: a plan can still be dropped (stun, re-plan).
            nextStormCallTime = level().getGameTime() + SunWardenConfig.STORM_CALL_COOLDOWN.get();
        }
        return started;
    }

    /** The attack after the pause, by its rhythm. */
    SunAttack plan(LivingEntity target) {
        long now = level().getGameTime();
        boolean stormDue = phase() >= 2 && now >= nextStormCallTime;
        boolean behind = behindTicks >= SunWardenConfig.REAR_TICKS.get();
        return SunRhythm.pick(phase(), distanceTo2d(target), stormDue, behind, lungeFits(target), random);
    }

    /** The runner ended {@code attack}: the string goes on, or it rests. */
    void attackEnded(SunAttack attack, boolean completed) {
        if (attack == SunAttack.STORM_CALL) {
            entityData.set(DATA_CALLING, false);
        }
        if (attack == SunAttack.REAR_STRIKE) {
            behindTicks = 0;
        }
        lastAttackEnd = level().getGameTime();
        LivingEntity target = getTarget();
        SunAttack next = completed && target != null
                ? SunRhythm.followUp(phase(), attack, distanceTo2d(target), lungeFits(target)) : null;
        if (next != null) {
            followUp = next;
        } else {
            rest(completed ? attack : null);
        }
    }

    /** Whether a lunge toward {@code target} ends inside its leash (and so inside the arena). */
    boolean lungeFits(LivingEntity target) {
        Vec3 to = target.position().subtract(position());
        double flat = Math.sqrt(to.x * to.x + to.z * to.z);
        if (flat < 1.0E-3) {
            return false;
        }
        double reach = SunWardenMotion.LUNGE_DISTANCE / flat;
        Vec3 end = position().add(to.x * reach, 0.0, to.z * reach);
        Vec3 center = arenaCenter();
        return Mth.lengthSquared(end.x - center.x, end.z - center.z) <= SunWardenFightGoal.LEASH * SunWardenFightGoal.LEASH;
    }

    double distanceTo2d(LivingEntity target) {
        return Math.sqrt(Mth.lengthSquared(target.getX() - getX(), target.getZ() - getZ()));
    }

    /** Its legs' speed share now (0 standing, 1 full stride). */
    double walkShare() {
        return getMoveControl() instanceof WardenMoveControl move ? move.currentSpeed() : 0.0;
    }

    @Override
    public WardenGait gait() {
        WardenGait gait = super.gait();
        double stop = SunWardenConfig.APPROACH_STOP.get();
        return new WardenGait(gait.walkTurnDeg(), gait.accelTicks(), gait.decelTicks(), gait.turnFirstDeg(), stop,
                Math.max(stop, SunWardenConfig.APPROACH_GO.get()), false);
    }

    @Override
    @Nullable
    protected String interruptClip(CancelReason reason) {
        return switch (reason) {
            case STUN -> SunWardenAnimations.STAGGER_IN;
            case PHASE -> phase() >= 3 ? SunWardenAnimations.PHASE_3 : SunWardenAnimations.PHASE_2;
            case DEATH -> WardenControllers.DEATH;
            case SLEEP -> null;
        };
    }

    @Override
    public void onPedestalUsed(ServerPlayer player, int index) {
        WardenArena arena = arena();
        if (arena != null) {
            sendDewWave(arena.pedestal(index), index);
        }
    }

    /** The dew wave of seal pedestal {@code index} at {@code pedestal}; false when it is spent or the fight too young. */
    public boolean sendDewWave(BlockPos pedestal, int index) {
        return level() instanceof ServerLevel level && changes.useDew(level, pedestal, index);
    }

    @Override
    protected float modifyDamage(DamageSource source, float amount) {
        return heartHit && isHeartExposed() ? amount * SunWardenConfig.HEART_MULTIPLIER.get().floatValue() : amount;
    }

    /** A hit on the seal heart: worth more while it lies bare. */
    public boolean hurtHeart(DamageSource source, float amount) {
        heartHit = true;
        try {
            boolean hurt = hurt(source, amount);
            if (hurt && isHeartExposed()) {
                playSound(SoundEvents.AMETHYST_CLUSTER_BREAK, 2.0F, 0.8F);
            }
            return hurt;
        } finally {
            heartHit = false;
        }
    }

    @Override
    protected void onSleep() {
        attacks.reset();
        changes.reset();
        followUp = null;
        nextAttackTime = 0L;
        nextStormCallTime = 0L;
        stillUntil = 0;
        behindTicks = 0;
        wasStunned = false;
        entityData.set(DATA_RUNES, 0);
        entityData.set(DATA_CALLING, false);
        entityData.set(DATA_STORM, 0.0F);
    }

    @Override
    public void die(DamageSource source) {
        super.die(source);
        if (!level().isClientSide()) {
            attacks.reset();
            entityData.set(DATA_STORM, 0.0F);
            entityData.set(DATA_CALLING, false);
            playSound(SoundEvents.WARDEN_DEATH, 4.0F, 0.6F);
        }
    }

    // ------------------------------------------------------------------------------------------------ tick

    @Override
    public void tick() {
        super.tick();
        if (isRemoved()) {
            return;
        }
        tickPhaseAge();
        if (level().isClientSide()) {
            clientTick();
        } else if (tickCount % 5 == 0) {
            WardenArena arena = arena();
            if (arena != null) {
                entityData.set(DATA_CENTER, arena.site().origin());
                // Awake all four burn (as onWakeStart sets them); also after a reload in the middle of a fight.
                entityData.set(DATA_RUNES, state() == WardenState.SLEEPING ? arena.filledPedestals() : 15);
            }
        }
    }

    @Override
    public void aiStep() {
        super.aiStep();
        // The heart rides in front of the chest; low enough that a jumping player's blade reaches it.
        Vec3 ahead = Vec3.directionFromRotation(0.0F, yBodyRot).scale(isStunned() ? 2.2 : 1.4);
        double height = isStunned() ? 2.4 : 4.4;
        double ox = heart.getX();
        double oy = heart.getY();
        double oz = heart.getZ();
        heart.setPos(getX() + ahead.x, getY() + height, getZ() + ahead.z);
        heart.xo = ox;
        heart.xOld = ox;
        heart.yo = oy;
        heart.yOld = oy;
        heart.zo = oz;
        heart.zOld = oz;
    }

    private void tickPhaseAge() {
        int phase = phase();
        if (seenPhase == -1) {
            // Seen for the first time (loaded, or a client starts to watch it): its phase is not new.
            seenPhase = phase;
        } else if (phase != seenPhase) {
            seenPhase = phase;
            phaseAge = 0;
        } else if (phaseAge < Integer.MAX_VALUE / 2) {
            phaseAge++;
        }
    }

    /** Sand off the waking statue and the dying one, and the storm wall. Particles only. */
    private void clientTick() {
        wakeAge = state() == WardenState.WAKING ? wakeAge + 1 : 0;
        BlockParticleOption sand = new BlockParticleOption(ParticleTypes.FALLING_DUST, Blocks.SAND.defaultBlockState());
        boolean crumbling = state() == WardenState.WAKING || deathTime > 0;
        for (int i = 0; crumbling && i < 25; i++) {
            level().addParticle(sand, getRandomX(1.6), getY() + random.nextDouble() * 11.0, getRandomZ(1.6), 0.0, 0.0, 0.0);
        }
        BlockPos center = entityData.get(DATA_CENTER);
        if (state() == WardenState.ACTIVE && !center.equals(BlockPos.ZERO) && deathTime == 0) {
            stormWall(center, sand);
        }
    }

    /** On the rim in phases 1 and 2; closing in and thick in phase 3. */
    private void stormWall(BlockPos center, BlockParticleOption sand) {
        float radius = stormRadius();
        boolean closing = radius > 0.0F;
        double wall = closing ? radius : SunTempleShape.ARENA_RADIUS - 0.8;
        double depth = closing ? Math.max(0.5, SunTempleShape.ARENA_RADIUS - 1.4 - radius) : 0.8;
        int count = closing ? 70 : 14;
        for (int i = 0; i < count; i++) {
            double angle = random.nextDouble() * Math.PI * 2;
            // Densest at the inner face, so the edge of safety reads.
            double out = wall + depth * random.nextDouble() * random.nextDouble();
            double x = center.getX() + 0.5 + Math.cos(angle) * out;
            double z = center.getZ() + 0.5 + Math.sin(angle) * out;
            double y = center.getY() + random.nextDouble() * (closing ? 8.0 : 5.0);
            level().addParticle(i % 3 == 0 ? sand : STORM_DUST, x, y, z, -Math.sin(angle) * 0.3, 0.0, Math.cos(angle) * 0.3);
        }
    }

    // ------------------------------------------------------------------------------------------------ parts

    @Override
    public void setId(int id) {
        super.setId(id);
        // Vanilla's constructor calls this before the parts exist.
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

    @Override
    protected double modelOverhang() {
        return 7.0;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(modelOverhang(), 3.0, modelOverhang());
    }

    // ------------------------------------------------------------------------------------------------ GeckoLib

    /**
     * MOTION MB-8: the ambient and guard overlays first, the body last (it wins on its bones). The walk plays at the pace
     * of its feet over the ground, everything else at 1, so the server's ticks stay the clips' ticks.
     */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(WardenControllers.overlay(this, SunWardenAnimations.AMBIENT, 0, this::ambientAnimation));
        controllers.add(WardenControllers.overlay(this, SunWardenAnimations.GUARD, 8, this::guardAnimation));
        Map<String, RawAnimation> clips = new HashMap<>();
        for (String clip : SunWardenMotion.TRIGGERED) {
            clips.put(clip, once(clip));
        }
        clips.put(WardenControllers.DEATH, SunWardenAnimations.DEATH);
        int blend = WardenControllers.INTERRUPT_BLEND;
        WardenBodyController<SunWarden> body = WardenControllers.body(this, 6, SunWarden::stateClip, clips, Map.of(
                SunWardenAnimations.STAGGER_IN, blend, SunWardenAnimations.RISE, blend, SunWardenAnimations.PHASE_2, blend,
                SunWardenAnimations.PHASE_3, blend, WardenControllers.DEATH, blend));
        body.setAnimationSpeedHandler(warden -> body.getTriggeredAnimation() == null
                && body.getCurrentRawAnimation() == SunWardenAnimations.WALK ? warden.strideSpeed() : 1.0);
        controllers.add(body);
    }

    private static RawAnimation once(String name) {
        return RawAnimation.begin().thenPlay(name);
    }

    /** Client: the walk clip's speed, from how fast its feet really go (MOTION MB-5). */
    private double strideSpeed() {
        double ground = walkAnimation.speed() / 4.0;
        return Mth.clamp(ground / WALK_STRIDE, 0.6, 1.5);
    }

    private PlayState ambientAnimation(AnimationState<SunWarden> animation) {
        if (looksAsleep() || isDeadOrDying()) {
            return PlayState.STOP;
        }
        return animation.setAndContinue(SunWardenAnimations.AMBIENT_LOOP);
    }

    private RawAnimation stateClip() {
        if (isDeadOrDying()) {
            return SunWardenAnimations.DEATH;
        }
        return switch (state()) {
            case SLEEPING -> SunWardenAnimations.STATUE;
            case WAKING -> SunWardenAnimations.WAKE;
            case ACTIVE -> isStunned() ? SunWardenAnimations.STUNNED
                    : gaitTracker().gait() == GaitTracker.Gait.WALK ? SunWardenAnimations.WALK : SunWardenAnimations.IDLE;
        };
    }

    private PlayState guardAnimation(AnimationState<SunWarden> animation) {
        return isHeartExposed() && !isDeadOrDying() ? animation.setAndContinue(SunWardenAnimations.HEART_OPEN)
                : PlayState.STOP;
    }
}
