package nl.timtoys.corruptedadventure.entity.warden;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.BodyRotationControl;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.goal.WrappedGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.network.PacketDistributor;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.config.WardenConfig;
import nl.timtoys.corruptedadventure.entity.UncappedHealth;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArenas;
import nl.timtoys.corruptedadventure.entity.warden.motion.CancelReason;
import nl.timtoys.corruptedadventure.entity.warden.motion.GaitTracker;
import nl.timtoys.corruptedadventure.entity.warden.motion.TurnRates;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenAttackRunner;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenBodyControl;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenControllers;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenGait;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenMoveControl;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenTurn;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.network.packet.EntityAnimTriggerPacket;
import software.bernie.geckolib.network.packet.StopTriggeredEntityAnimPacket;
import software.bernie.geckolib.util.GeckoLibUtil;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * What every seal warden shares (fase-4-zegelwachters-concept.md). It follows its {@link WardenArena}: asleep (a statue,
 * no AI, nothing hurts it) while the arena is idle, awakening and then fighting once the fourth seal is filled. Server
 * logic; the client renders from the synced state, phase and stun.
 * <p>
 * Shared: health from the {@link WardenConfig} with +50% per extra fighter (the ratio is kept; above vanilla's 1024 cap
 * hits are scaled, see {@link UncappedHealth}), phases at the config's health shares, only the fighters of its arena
 * hurt it, it stays inside its arena, no push, fall damage, despawn or drops. The boss bar and the credit are the
 * arena's.
 * <p>
 * A warden adds its attacks as goals (each checks {@link #mayAttack()}), its GeckoLib controllers and what it overrides
 * of the hooks: {@link #wakeTicks}, {@link #onWakeStart}, {@link #onFightStart}, {@link #fightTick},
 * {@link #onPhaseStart}, {@link #phaseTransitionTicks}, {@link #modifyDamage}, {@link #onPedestalUsed},
 * {@link #onFighterLeft}, {@link #onSleep}. Arena changes go straight into the world inside
 * {@code TempleLayout.restore}; the arena puts them back.
 */
public abstract class SealWarden extends Monster implements GeoEntity {
    private static final net.minecraft.resources.ResourceLocation PLAYERS_MODIFIER = CorruptedAdventure.id("warden_players");
    private static final String ARENA_TAG = "WardenArena";
    private static final int CHECK_TICKS = 20;

    private static final EntityDataAccessor<Integer> DATA_STATE =
            SynchedEntityData.defineId(SealWarden.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Integer> DATA_PHASE =
            SynchedEntityData.defineId(SealWarden.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_STUNNED =
            SynchedEntityData.defineId(SealWarden.class, EntityDataSerializers.BOOLEAN);

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    private final Set<ServerPlayer> watchers = new HashSet<>();
    private final WardenAttackRunner attacks = new WardenAttackRunner(this);
    private final WardenTurn turn = new WardenTurn();
    private final GaitTracker gaitTracker = new GaitTracker();
    private int lastTurnTick = Integer.MIN_VALUE;
    @Nullable
    private String arenaId;
    private int stateTicks;
    private int transitionTicks;
    private int stunTicks;

    protected SealWarden(EntityType<? extends SealWarden> type, Level level) {
        super(type, level);
        xpReward = 0;
        setPersistenceRequired();
    }

    public abstract WardenKind kind();

    protected final WardenConfig config() {
        return kind().config();
    }

    /** Monster attributes of a warden; health, armor, speed and attack follow the config while it fights. */
    public static AttributeSupplier.Builder wardenAttributes() {
        return Monster.createMonsterAttributes()
                .add(Attributes.MAX_HEALTH, 400.0)
                .add(Attributes.ATTACK_DAMAGE, 12.0)
                .add(Attributes.MOVEMENT_SPEED, 0.23)
                .add(Attributes.ARMOR, 6.0)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1.0)
                .add(Attributes.STEP_HEIGHT, 1.5)
                .add(Attributes.FOLLOW_RANGE, 80.0);
    }

    @Override
    protected void registerGoals() {
        targetSelector.addGoal(1, new WardenTargetGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_STATE, WardenState.SLEEPING.ordinal());
        builder.define(DATA_PHASE, 1);
        builder.define(DATA_STUNNED, false);
    }

    // ------------------------------------------------------------------------------------------------ state

    public WardenState state() {
        return WardenState.values()[entityData.get(DATA_STATE)];
    }

    /** 1 at the start, one more at each of the config's health shares. */
    public int phase() {
        return entityData.get(DATA_PHASE);
    }

    public boolean isStunned() {
        return entityData.get(DATA_STUNNED);
    }

    /** Ticks in the current state (server). */
    public int stateTicks() {
        return stateTicks;
    }

    public boolean isChangingPhase() {
        return transitionTicks > 0;
    }

    /** The gate before every attack: fighting, not stunned, not in a phase change. */
    public boolean mayAttack() {
        return state() == WardenState.ACTIVE && !isStunned() && !isChangingPhase() && isAlive();
    }

    /** Stuns it: every running goal stops and none moves or looks until it is over. */
    public void stun(int ticks) {
        if (level().isClientSide() || ticks <= 0 || state() != WardenState.ACTIVE || !isAlive()) {
            return;
        }
        boolean already = isStunned();
        stunTicks = Math.max(stunTicks, ticks);
        if (already) {
            // Only longer: breaking off again would start its stagger clip over from the kneel (a pop).
            return;
        }
        entityData.set(DATA_STUNNED, true);
        breakOffAttacks(CancelReason.STUN);
    }

    /**
     * Stops every running goal and the running attack. The attack's follow clip ({@link #interruptClip}) is triggered
     * last, after any stop a goal sends in the same tick, so it is never stopped and nothing pops in between.
     */
    private void breakOffAttacks(CancelReason reason) {
        getNavigation().stop();
        // Its move control does not tick while it is immobile: without this it walks on at its old pace afterwards.
        if (getMoveControl() instanceof WardenMoveControl move) {
            move.brake();
        }
        for (WrappedGoal goal : goalSelector.getAvailableGoals()) {
            if (goal.isRunning()) {
                goal.stop();
            }
        }
        attacks.cancel(reason, interruptClip(reason));
        updateControlFlags();
    }

    /** Public so the attack runner can refresh the flags at an attack's start and end (vanilla does it every 5 ticks). */
    @Override
    public void updateControlFlags() {
        super.updateControlFlags();
        if (state() != WardenState.ACTIVE || isStunned() || transitionTicks > 0 || attacks.isRunning()) {
            goalSelector.disableControlFlag(Goal.Flag.MOVE);
            goalSelector.disableControlFlag(Goal.Flag.LOOK);
            goalSelector.disableControlFlag(Goal.Flag.JUMP);
        }
    }

    // ------------------------------------------------------------------------------------------------ arena

    /** Ties it to an arena; the arena spawns its warden with this. */
    public void setArena(String id) {
        arenaId = id;
    }

    /** Its arena (server); null for a summoned one, which stays a statue. */
    @Nullable
    public WardenArena arena() {
        return arenaId != null && level() instanceof ServerLevel serverLevel
                ? WardenArenas.of(serverLevel).get(arenaId) : null;
    }

    /** The players fighting it and inside the arena now. */
    public List<ServerPlayer> fighters() {
        WardenArena arena = arena();
        return arena == null ? List.of() : arena.fighters((ServerLevel) level());
    }

    /** Starts the awakening; the arena's wake leads here. */
    public void awaken() {
        if (level().isClientSide() || state() != WardenState.SLEEPING) {
            return;
        }
        setState(WardenState.WAKING);
        applyConfig();
        setHealth(getMaxHealth());
        onWakeStart();
    }

    /** Back to a healed statue. */
    public void sleep() {
        if (level().isClientSide()) {
            return;
        }
        breakOffAttacks(CancelReason.SLEEP);
        // A phase clip or stagger is no attack, so the runner does not stop it: else it plays on on the statue.
        stopTriggeredAnim(attackController(), null);
        setTarget(null);
        setState(WardenState.SLEEPING);
        entityData.set(DATA_PHASE, 1);
        entityData.set(DATA_STUNNED, false);
        stunTicks = 0;
        transitionTicks = 0;
        removeAllEffects();
        clearFire();
        setDeltaMovement(Vec3.ZERO);
        applyConfig();
        setHealth(getMaxHealth());
        onSleep();
        updateControlFlags();
    }

    private void setState(WardenState state) {
        entityData.set(DATA_STATE, state.ordinal());
        stateTicks = 0;
        updateControlFlags();
    }

    @Override
    public void tick() {
        if (!level().isClientSide() && arenaId != null && isAlive() && !followArena()) {
            return;
        }
        super.tick();
        if (level().isClientSide()) {
            gaitTracker.update(this);
        }
        if (level().isClientSide() || !isAlive()) {
            return;
        }
        stateTicks++;
        switch (state()) {
            case SLEEPING -> setDeltaMovement(0.0, Math.min(0.0, getDeltaMovement().y), 0.0);
            case WAKING -> {
                if (stateTicks >= wakeTicks()) {
                    setState(WardenState.ACTIVE);
                    onFightStart();
                }
            }
            case ACTIVE -> tickFight();
        }
    }

    /** A copy its arena no longer knows removes itself; else it wakes or sleeps with the arena. False when removed. */
    private boolean followArena() {
        WardenArena arena = arena();
        if (arena == null || !arena.isCurrent(this)) {
            discard();
            return false;
        }
        if (arena.isFighting() && state() == WardenState.SLEEPING) {
            awaken();
        } else if (arena.isIdle() && state() != WardenState.SLEEPING) {
            sleep();
            arena.returnToStatue(this);
        }
        return true;
    }

    private void tickFight() {
        if (stunTicks > 0 && --stunTicks == 0) {
            entityData.set(DATA_STUNNED, false);
            updateControlFlags();
        }
        if (transitionTicks > 0 && --transitionTicks == 0) {
            updateControlFlags();
        }
        if (tickCount % CHECK_TICKS == 0) {
            applyConfig();
        }
        checkPhase();
        WardenArena arena = arena();
        if (arena != null && !arena.isInArena(position())) {
            leftArena(arena);
        }
        attacks.tick();
        fightTick((ServerLevel) level(), arena);
    }

    /** One phase per step, each after the last one's change has played. */
    private void checkPhase() {
        List<? extends Double> shares = config().phaseShares();
        int phase = phase();
        if (transitionTicks == 0 && phase <= shares.size() && getHealth() <= shares.get(phase - 1) * getMaxHealth()) {
            int next = phase + 1;
            entityData.set(DATA_PHASE, next);
            breakOffAttacks(CancelReason.PHASE);
            transitionTicks = Math.max(0, phaseTransitionTicks(next));
            updateControlFlags();
            onPhaseStart(next);
        }
    }

    /** The config's numbers onto the attributes, the health scaled to the fighters with the ratio kept. */
    private void applyConfig() {
        WardenConfig config = config();
        float oldMax = getMaxHealth();
        float ratio = oldMax > 0.0F ? getHealth() / oldMax : 1.0F;
        AttributeInstance maxHealth = getAttribute(Attributes.MAX_HEALTH);
        maxHealth.setBaseValue(config.baseHealth.get());
        int fighters = level() instanceof ServerLevel ? fighters().size() : 1;
        double extra = config.healthPerExtraPlayer.get() * Math.max(0, fighters - 1);
        AttributeModifier current = maxHealth.getModifier(PLAYERS_MODIFIER);
        if (current == null || current.amount() != extra) {
            maxHealth.addOrReplacePermanentModifier(
                    new AttributeModifier(PLAYERS_MODIFIER, extra, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
        if (getMaxHealth() != oldMax) {
            setHealth(ratio * getMaxHealth());
        }
        getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(config.attackDamage.get());
        getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(config.movementSpeed.get());
        getAttribute(Attributes.ARMOR).setBaseValue(config.armor.get());
    }

    // ------------------------------------------------------------------------------------------------ damage

    /** The full max health, above vanilla's cap too. */
    public float virtualMaxHealth() {
        return (float) Math.max(getMaxHealth(), UncappedHealth.value(getAttribute(Attributes.MAX_HEALTH)));
    }

    private float healthScale() {
        return getMaxHealth() > 0.0F ? Math.max(1.0F, virtualMaxHealth() / getMaxHealth()) : 1.0F;
    }

    @Override
    public boolean isInvulnerableTo(DamageSource source) {
        if (source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            return false;
        }
        if (super.isInvulnerableTo(source) || state() != WardenState.ACTIVE || transitionTicks > 0) {
            return true;
        }
        if (arenaId == null) {
            return false;
        }
        // Only its fighters: no shots over the wall, no lava or suffocation.
        return !(source.getEntity() instanceof Player player && (player.isCreative()
                || player instanceof ServerPlayer serverPlayer && fighters().contains(serverPlayer)));
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (!level().isClientSide() && !isInvulnerableTo(source)
                && !source.is(DamageTypeTags.BYPASSES_INVULNERABILITY)) {
            amount = modifyDamage(source, amount);
        }
        boolean hurt = amount > 0.0F && super.hurt(source, amount);
        if (hurt && !level().isClientSide() && isAlive()) {
            attacks.hurtBy(amount, interruptClip(CancelReason.STUN));
        }
        return hurt;
    }

    /** Scales a hit to the health cap only after armor and effects (see the Nightmares). */
    @Override
    protected float getDamageAfterMagicAbsorb(DamageSource source, float amount) {
        float after = super.getDamageAfterMagicAbsorb(source, amount);
        float scale = healthScale();
        if (scale <= 1.0F) {
            return after;
        }
        if (!damageContainers.isEmpty()) {
            DamageContainer container = damageContainers.peek();
            container.setNewDamage(container.getNewDamage() / scale);
        }
        return after / scale;
    }

    @Override
    public void die(DamageSource source) {
        boolean wasDead = dead;
        super.die(source);
        if (!wasDead && dead && !level().isClientSide()) {
            entityData.set(DATA_STUNNED, false);
            attacks.cancel(CancelReason.DEATH, interruptClip(CancelReason.DEATH));
            WardenArena arena = arena();
            if (arena != null) {
                arena.victory((ServerLevel) level(), this);
            }
        }
    }

    @Override
    protected void tickDeath() {
        deathTime++;
        if (deathTime >= deathTicks() && !level().isClientSide() && !isRemoved()) {
            level().broadcastEntityEvent(this, (byte) 60);
            remove(Entity.RemovalReason.KILLED);
        }
    }

    // ------------------------------------------------------------------------------------------------ hooks

    /** Ticks of the awakening. */
    public int wakeTicks() {
        return 80;
    }

    /** Ticks from 0 HP until the body is gone (the death animation). */
    protected int deathTicks() {
        return 80;
    }

    /** Server: the awakening starts (trigger the animation, sounds). */
    protected void onWakeStart() {
    }

    /** Server: the awakening is over, the fight begins. */
    protected void onFightStart() {
    }

    /**
     * Server, every tick while it fights: attacks that are not goals, arena changes, effects on the fighters.
     *
     * @param arena null for one without an arena (tests)
     */
    protected void fightTick(ServerLevel level, @Nullable WardenArena arena) {
    }

    /** Server: phase {@code phase} (2 or more) starts; running goals are stopped. */
    protected void onPhaseStart(int phase) {
    }

    /** Ticks of the change into {@code phase}: no damage, no attacks. */
    protected int phaseTransitionTicks(int phase) {
        return 40;
    }

    /** A fighter's hit before armor: weak spots, light, phases. 0 or less makes it glance off. */
    protected float modifyDamage(DamageSource source, float amount) {
        return amount;
    }

    /** Server: a fighter touches seal pedestal {@code index} during the fight (empty hand or not). */
    public void onPedestalUsed(ServerPlayer player, int index) {
    }

    /**
     * Server: a fighter no longer takes part (dead, thrown out, gone, logged out, or the fight ended). Take off what you
     * put on them; use transient attribute modifiers, so a crash leaves none behind.
     */
    public void onFighterLeft(ServerPlayer player) {
    }

    /** Server: it became a statue again; reset what the fight changed on it. */
    protected void onSleep() {
    }

    /** Server: it got outside its arena while fighting; default back to the statue's place. */
    protected void leftArena(WardenArena arena) {
        arena.returnToStatue(this);
    }

    /**
     * The clip that replaces a broken-off attack at once, with its own blend and no stop in front (no pop): a stagger,
     * a phase clip, {@code death}. Null: the running clip just stops.
     */
    @Nullable
    protected String interruptClip(CancelReason reason) {
        return null;
    }

    // ------------------------------------------------------------------------------------------------ motion

    /** How it walks now: the config's; a warden may change it per phase (MOTION MB-4). */
    public WardenGait gait() {
        return config().gait();
    }

    /** Client: the gait its legs show (walk, turn on the spot, still), with hysteresis (MOTION MB-5). */
    public final GaitTracker gaitTracker() {
        return gaitTracker;
    }

    /**
     * Server: walks with weight from now on ({@link WardenMoveControl}); a warden calls it in its constructor once its
     * goals steer by wanted positions.
     */
    protected final void useWardenMoveControl() {
        moveControl = new WardenMoveControl(this);
    }

    /** Whether its clips carry the footsteps (sound and dust keyframes); then vanilla's step sound is left out. */
    protected boolean stepsFromClips() {
        return false;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (!stepsFromClips()) {
            super.playStepSound(pos, state);
        }
    }

    /** The body is the yaw on both sides (MOTION MB-3); see {@link #tickHeadTurn}. */
    @Override
    protected BodyRotationControl createBodyControl() {
        return new WardenBodyControl(this);
    }

    /**
     * Replaces vanilla's body turning: the body takes the yaw (on the client the interpolated server yaw), the head keeps
     * the synced look of its {@code LookControl}, limited to {@link #getMaxHeadYRot} beside the body; the client's head
     * tracking starts from it (MOTION MB-9).
     */
    @Override
    protected float tickHeadTurn(float yRot, float animStep) {
        yBodyRot = getYRot();
        float relative = Mth.clamp(Mth.wrapDegrees(yHeadRot - yBodyRot), -getMaxHeadYRot(), getMaxHeadYRot());
        yHeadRot = yBodyRot + relative;
        // After the look control, so a lock started from a goal holds the head in its own tick too.
        attacks.holdHead();
        return animStep;
    }

    @Override
    public int getMaxHeadYRot() {
        return 30;
    }

    /** Its attacks (server): one at a time, timed on server ticks (MOTION MB-1). */
    public final WardenAttackRunner attackRunner() {
        return attacks;
    }

    /** The controller its attack clips are triggered on: {@code body} once a warden has the MB-8 layout. */
    public String attackController() {
        return WardenControllers.BODY;
    }

    /** How fast it turns now: the config's; a warden may change them per phase (MOTION MB-2). */
    public TurnRates turnRates() {
        return config().turnRates();
    }

    /**
     * Turns it toward {@code targetYaw} by at most {@code maxDegPerTick}, speeding up and slowing down by
     * {@link TurnRates#accel()}; body and yaw stay together. The only way a warden turns (server).
     */
    public final void turnToYaw(float targetYaw, float maxDegPerTick) {
        if (lastTurnTick != tickCount - 1 && lastTurnTick != tickCount) {
            turn.stop();
        }
        lastTurnTick = tickCount;
        float yaw = turn.step(getYRot(), targetYaw, maxDegPerTick, turnRates().accel());
        setYRot(yaw);
        yBodyRot = yaw;
    }

    /** {@link #turnToYaw} toward a point. */
    public final void turnToward(double x, double z, float maxDegPerTick) {
        if (Mth.lengthSquared(x - getX(), z - getZ()) < 1.0E-6) {
            return;
        }
        turnToYaw(yawTo(position(), new Vec3(x, getY(), z)), maxDegPerTick);
    }

    /** It stops turning; the next turn starts from rest. */
    public final void stopTurning() {
        turn.stop();
    }

    /** Degrees it turned in its last turning tick (signed; for turn clips and tests). */
    public final float turnSpeed() {
        return lastTurnTick >= tickCount - 1 ? turn.omega() : 0.0F;
    }

    /** The yaw that looks from {@code from} to {@code to}. */
    public static float yawTo(Vec3 from, Vec3 to) {
        return (float) (Mth.atan2(to.z - from.z, to.x - from.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    // ------------------------------------------------------------------------------------------------ vanilla

    @Override
    protected boolean isImmobile() {
        return super.isImmobile() || state() != WardenState.ACTIVE || isStunned() || isChangingPhaseClientSafe();
    }

    private boolean isChangingPhaseClientSafe() {
        return !level().isClientSide() && transitionTicks > 0;
    }

    @Override
    protected boolean shouldDespawnInPeaceful() {
        return false;
    }

    @Override
    public boolean removeWhenFarAway(double distanceToClosestPlayer) {
        return false;
    }

    @Override
    public boolean causeFallDamage(float fallDistance, float multiplier, DamageSource source) {
        return false;
    }

    @Override
    public boolean isPushable() {
        return false;
    }

    @Override
    public void push(Entity entity) {
    }

    @Override
    protected void doPush(Entity entity) {
    }

    @Override
    public boolean isPushedByFluid() {
        return false;
    }

    @Override
    public boolean canUsePortal(boolean allowPassengers) {
        return false;
    }

    @Override
    protected boolean canRide(Entity vehicle) {
        return false;
    }

    @Override
    public boolean canBeLeashed() {
        return false;
    }

    /** Blocks the model reaches beyond the hitbox, for culling. */
    protected double modelOverhang() {
        return 4.0;
    }

    @Override
    public AABB getBoundingBoxForCulling() {
        return getBoundingBox().inflate(modelOverhang());
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (arenaId != null) {
            tag.putString(ARENA_TAG, arenaId);
        }
        tag.putInt("WardenState", state().ordinal());
        tag.putInt("WardenPhase", phase());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        arenaId = tag.contains(ARENA_TAG) ? tag.getString(ARENA_TAG) : null;
        entityData.set(DATA_STATE, Math.floorMod(tag.getInt("WardenState"), WardenState.values().length));
        entityData.set(DATA_PHASE, Math.max(1, tag.getInt("WardenPhase")));
    }

    // ------------------------------------------------------------------------------------------------ GeckoLib

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        watchers.add(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        watchers.remove(player);
    }

    /** As {@code Nightmare.triggerAnim}: only to watchers that have GeckoLib's channel (a GameTest mock has none). */
    @Override
    public void triggerAnim(@Nullable String controllerName, String animName) {
        if (level().isClientSide()) {
            GeoEntity.super.triggerAnim(controllerName, animName);
            return;
        }
        sendToWatchers(new EntityAnimTriggerPacket(getId(), false, controllerName == null ? "" : controllerName, animName));
    }

    @Override
    public void stopTriggeredAnim(@Nullable String controllerName, @Nullable String animName) {
        if (level().isClientSide()) {
            GeoEntity.super.stopTriggeredAnim(controllerName, animName);
            return;
        }
        sendToWatchers(new StopTriggeredEntityAnimPacket(getId(), false, controllerName == null ? "" : controllerName,
                animName == null ? "" : animName));
    }

    private void sendToWatchers(CustomPacketPayload packet) {
        for (ServerPlayer player : watchers) {
            if (player.connection.hasChannel(packet.type())) {
                PacketDistributor.sendToPlayer(player, packet);
            }
        }
    }

    /** Whether {@code entity} may be hit by its attacks: a living fighter (without an arena: any survival player). */
    public boolean isPrey(LivingEntity entity) {
        if (!(entity instanceof Player player) || !player.isAlive() || player.isSpectator() || player.isCreative()) {
            return false;
        }
        return arenaId == null || player instanceof ServerPlayer serverPlayer && fighters().contains(serverPlayer);
    }
}
