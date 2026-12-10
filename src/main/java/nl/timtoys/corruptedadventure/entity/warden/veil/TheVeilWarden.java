package nl.timtoys.corruptedadventure.entity.warden.veil;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.config.VeilWardenConfig;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.entity.warden.motion.CancelReason;
import nl.timtoys.corruptedadventure.entity.warden.motion.GaitTracker;
import nl.timtoys.corruptedadventure.entity.warden.motion.TurnRates;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenBodyController;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenControllers;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenGait;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenMoveControl;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.HashMap;
import java.util.Map;

/**
 * The Veil Warden, keeper of the first seal: a fallen mist knight in the Veil Cloister.
 * <ul>
 * <li>Phase 1: it walks up with weight and fights with sword, staff and lantern, one blow at a time.</li>
 * <li>Phase 2: it glides as mist ({@link VeilMist}): dissolves, comes out beside its prey and strikes, a string of two;
 * only solid in a pedestal's light.</li>
 * <li>Phase 3: the torn veil; the middle strip falls ({@link VeilCollapse}) and it walks round it; the rage sweep opens
 * a string into the slam, which leaves its core low and open.</li>
 * </ul>
 * Its blows run on the shared attack runner ({@link VeilWardenMotion}'s specs, {@link VeilAttacks}), chosen by
 * {@link VeilRhythm} from {@link VeilFightGoal}; it turns only through the turning API (MOTION §3 M1). A phase change
 * plays its clip; the tear and the seal's burst, the textures and the collapse start on the clip's break frame, counted
 * on both sides from the synced phase.
 * <p>
 * Synced for the client: what it shows it does ({@link VeilAction}), whether it is gone into the mist, and the middle of
 * its courtyard (the clear circles of phase 2 lie at fixed offsets round it).
 */
public class TheVeilWarden extends SealWarden {
    /** Ticks into the awakening at which the stone bursts off and the true colours show. */
    public static final int STONE_BURSTS = 44;
    private static final int DEATH_TICKS = 90;
    /** The core's place (forward, up) standing and bent over after a slam. */
    private static final double CORE_FORWARD = 1.0;
    private static final double CORE_UP = 5.7;
    private static final double CORE_LOW_FORWARD = 1.7;
    private static final double CORE_LOW_UP = 3.3;
    /** Ticks the core takes to go down into the slam and up again. */
    private static final int CORE_BEND = 4;
    private static final int CORE_RISE = 10;
    /** How far from the middle of the courtyard it goes: its own width short of the arches. */
    static final double ROAM = VeilCloisterLayout.COURT - 2.5;
    /** Blocks a tick the walk clips' feet cover at speed 1 (stride over loop length). */
    private static final double WALK_STRIDE = 0.10;
    private static final double WALK_RAGE_STRIDE = 0.16;
    /** A fighter more than this far off its facing is behind it; back within {@link #FRONT_DEG} it starts over. */
    private static final float BEHIND_DEG = 120.0F;
    private static final float FRONT_DEG = 90.0F;
    /** Rest before its first blow, after waking and after a phase change. */
    private static final int FIRST_REST = 20;
    /** A ghost turns at once: its turning speed may change this much in a tick while it is gone. */
    private static final float GHOST_ACCEL = 90.0F;
    private static final float MIST_ALPHA = 0.45F;
    /** How fast the drawn solidity follows its target (a share of full a tick). */
    private static final float SOLIDITY_EASE = 0.08F;
    /** Over the pit it is put back on its floor's height from at most this far below (the tick before it held). */
    private static final double FLOOR_CATCH = 0.5;
    /**
     * Client: how fast the drawn height follows a step down (off the plinth), blocks a tick. Up a step the shared
     * {@code StepSmoother} of its pose already climbs; easing it here too would smooth it twice (INT-M).
     */
    private static final double STEP_EASE = 0.25;
    /** It dissolves into mist over the last ticks of its death. */
    public static final int DEATH_FADE_FROM = 60;

    private static final EntityDataAccessor<Integer> DATA_ACTION =
            SynchedEntityData.defineId(TheVeilWarden.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_VEILED =
            SynchedEntityData.defineId(TheVeilWarden.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<BlockPos> DATA_CENTRE =
            SynchedEntityData.defineId(TheVeilWarden.class, EntityDataSerializers.BLOCK_POS);

    private static final RawAnimation STATUE = loop("statue");
    private static final RawAnimation AWAKEN = hold("awaken");
    private static final RawAnimation IDLE = loop("idle");
    private static final RawAnimation WALK = loop("walk");
    private static final RawAnimation IDLE_MIST = loop("idle_mist");
    private static final RawAnimation IDLE_RAGE = loop("idle_rage");
    private static final RawAnimation WALK_RAGE = loop("walk_rage");
    private static final RawAnimation SLUMP = hold(VeilWardenMotion.SLUMP_CLIP);

    private final VeilCorePart core;
    private final PartEntity<?>[] parts;
    private final VeilAttacks attacks = new VeilAttacks(this);
    private final VeilMist mist = new VeilMist(this);
    private final VeilCollapse collapse = new VeilCollapse();
    @Nullable
    private WardenSite looseSite;
    /** {@link #tickCount} at which the synced action, state last changed, on either side. */
    private int actionSince;
    private int stateSince;
    private WardenState seenState = WardenState.SLEEPING;
    /** Both sides: the phase it last saw and the ticks since it changed (the break frame shows the new phase). */
    private int seenPhase = -1;
    private int phaseAge = Integer.MAX_VALUE / 2;
    /** Client: how solid it is drawn, easing toward the mist's or the light's (1 = solid). */
    private float solidity = 1.0F;
    private float solidityO = 1.0F;
    /** Client: the height it is drawn at, easing after a step (MOTION M1 #6). */
    private double drawnY = Double.NaN;
    private double drawnYO = Double.NaN;
    /** Server: game time from which it may choose its next blow, and when the lantern may flash again. */
    private long nextAttackTime;
    private long nextFlashTime;
    private long lastAttackEnd;
    /** Server: what follows the blow that just ended, on the same tick (a string). */
    @Nullable
    private VeilAttack followUp;
    /** Server: no blow and no walking before this tick count (a string's opener plays out). */
    private int stillUntil;
    /** Server: ticks its prey has kept behind it. */
    private int behindTicks;

    public TheVeilWarden(EntityType<? extends TheVeilWarden> type, Level level) {
        super(type, level);
        core = new VeilCorePart(this);
        parts = new PartEntity<?>[]{core};
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
        useWardenMoveControl();
    }

    @Override
    public WardenKind kind() {
        return WardenKind.VEIL;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new VeilFightGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_ACTION, VeilAction.NONE.ordinal());
        builder.define(DATA_VEILED, false);
        builder.define(DATA_CENTRE, BlockPos.ZERO);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (DATA_ACTION.equals(key)) {
            actionSince = tickCount;
        }
    }

    public VeilAction action() {
        return VeilAction.values()[entityData.get(DATA_ACTION)];
    }

    void setAction(VeilAction action) {
        entityData.set(DATA_ACTION, action.ordinal());
        actionSince = tickCount;
    }

    /** Gone into the mist: not to be seen or hit. */
    public boolean isVeiled() {
        return entityData.get(DATA_VEILED);
    }

    public void setVeiled(boolean veiled) {
        entityData.set(DATA_VEILED, veiled);
    }

    /** The middle of the courtyard floor, once awake (zero before). */
    public BlockPos courtCentre() {
        return entityData.get(DATA_CENTRE);
    }

    public int actionTicks() {
        return tickCount - actionSince;
    }

    /** Ticks since this side saw the state change. */
    public int ticksInState() {
        return tickCount - stateSince;
    }

    /**
     * The phase the client shows: the new one from the break frame of its phase clip on (the veil tears, the breast
     * seal bursts), before that the last one.
     */
    public int shownPhase() {
        int phase = phase();
        if (seenPhase != -1 && phase > seenPhase) {
            // Client: the new phase came in with a packet, its age starts on the next tick.
            return seenPhase;
        }
        return phase <= 1 || phaseAge >= phaseBreakTick() ? phase : phase - 1;
    }

    /** Ticks since the phase changed (both sides; large when it has not changed since it was seen). */
    public int phaseAge() {
        return phaseAge;
    }

    /** The tick after the phase change at which its clip breaks: the clip's break frame behind its blend. */
    public static int phaseBreakTick() {
        return VeilWardenMotion.PHASE_BREAK + WardenControllers.INTERRUPT_BLEND;
    }

    /** Client: how far the drawn model lies above its real height, easing after a step down. */
    public double stepLag(float partialTick) {
        if (Double.isNaN(drawnY)) {
            return 0.0;
        }
        return Mth.lerp(partialTick, drawnYO, drawnY) - Mth.lerp(partialTick, yo, getY());
    }

    /** Client: how solid it is drawn now, 0..1 (the mist, a pedestal's light). */
    public float solidity(float partialTick) {
        return Mth.lerp(partialTick, solidityO, solidity);
    }

    VeilAttacks attacks() {
        return attacks;
    }

    /** Where its temple stands; for one without an arena (summoned in a test) the spot it was woken on. */
    WardenSite site() {
        WardenArena arena = arena();
        if (arena != null) {
            return arena.site();
        }
        if (looseSite == null) {
            looseSite = new WardenSite(blockPosition(), getDirection());
        }
        return looseSite;
    }

    // ------------------------------------------------------------------------------------------------ life

    @Override
    public void tick() {
        super.tick();
        if (state() != seenState) {
            seenState = state();
            stateSince = tickCount;
        }
        tickPhaseAge();
        placeCore();
        if (level().isClientSide()) {
            solidityO = solidity;
            solidity += Mth.clamp(solidTarget() - solidity, -SOLIDITY_EASE, SOLIDITY_EASE);
            drawnYO = drawnY;
            // A big change is a teleport (out of the mist, back to the statue): no easing. Up: see STEP_EASE.
            drawnY = Double.isNaN(drawnY) || Math.abs(getY() - drawnY) > 1.5 || getY() >= drawnY ? getY()
                    : drawnY + Math.max(getY() - drawnY, -STEP_EASE);
            if (Double.isNaN(drawnYO)) {
                drawnYO = drawnY;
            }
            VeilAmbience.clientTick(this);
        } else if (state() == WardenState.WAKING && level() instanceof ServerLevel serverLevel) {
            VeilEffects.waking(serverLevel, this, stateTicks());
        }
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

    /** In phase 2 only half there, outside a pedestal's light; solid otherwise. */
    private float solidTarget() {
        return state() == WardenState.ACTIVE && shownPhase() == 2 && !isDeadOrDying() && !inPedestalLight(this)
                ? MIST_ALPHA : 1.0F;
    }

    /** Whether it stands in the clear light round one of the seal pedestals (from the synced court centre). */
    public static boolean inPedestalLight(TheVeilWarden warden) {
        Vec3 centre = Vec3.atBottomCenterOf(warden.courtCentre());
        double dx = Math.abs(warden.getX() - centre.x) - VeilCloisterLayout.PEDESTAL;
        double dz = Math.abs(warden.getZ() - centre.z) - VeilCloisterLayout.PEDESTAL;
        double reach = ServerConfig.VEIL_WARDEN.sightCircleRadius.get() + warden.getBbWidth() / 2.0;
        return dx * dx + dz * dz <= reach * reach;
    }

    @Override
    public int wakeTicks() {
        return 80;
    }

    @Override
    protected int deathTicks() {
        return DEATH_TICKS;
    }

    /** It dissolves into mist (the renderer fades it): gone at the end without vanilla's puff of smoke. */
    @Override
    protected void tickDeath() {
        deathTime++;
        if (level() instanceof ServerLevel serverLevel && deathTime >= DEATH_FADE_FROM && deathTime % 2 == 0) {
            VeilEffects.fading(serverLevel, this, (deathTime - DEATH_FADE_FROM) / (double) (DEATH_TICKS - DEATH_FADE_FROM));
        }
        if (deathTime >= DEATH_TICKS && !level().isClientSide() && !isRemoved()) {
            remove(Entity.RemovalReason.KILLED);
        }
    }

    @Override
    protected void onWakeStart() {
        // A reset in the middle of something (the mist, a string, over the pit) leaves nothing for this fight.
        clearFight();
        entityData.set(DATA_CENTRE, site().origin());
        VeilEffects.wakeStart((ServerLevel) level(), this);
    }

    @Override
    protected void onFightStart() {
        mist.reset();
        followUp = null;
        rest(FIRST_REST);
        nextFlashTime = level().getGameTime() + flashCooldown() / 2;
    }

    @Override
    protected void fightTick(ServerLevel level, @Nullable WardenArena arena) {
        // Not saved: after a restart mid-fight the client learns it again here.
        entityData.set(DATA_CENTRE, site().origin());
        tickPhaseBreak(level);
        // The collapse's progress is not saved: a reload in phase 3 runs it again.
        if (phase() >= 3 && !isChangingPhase() && !collapse.started()) {
            collapse.start();
        }
        collapse.tick(level, site());
        holdOverThePit();
        LivingEntity target = getTarget();
        if (mayAttack()) {
            mist.tick(level, target);
        } else if (mist.busy() || isVeiled()) {
            mist.reset();
        }
        tickBehind(target);
        startFollowUp(target);
    }

    @Override
    protected int phaseTransitionTicks(int phase) {
        return VeilWardenMotion.PHASE_TICKS;
    }

    /** The phase clip (the base triggers it as the interrupt clip) plays; the break waits for its frame. */
    @Override
    protected void onPhaseStart(int phase) {
        // Counted from this tick, so the break lands on the clip's break frame (the client counts from the packet).
        seenPhase = phase;
        phaseAge = 0;
        mist.reset();
        followUp = null;
        stillUntil = 0;
        rest(VeilWardenMotion.PHASE_TICKS + FIRST_REST);
        VeilEffects.phaseStart((ServerLevel) level(), this, phase);
    }

    /** The phase clip's break frame on the server's clock: the veil tears, or the seal bursts and the floor starts to go. */
    private void tickPhaseBreak(ServerLevel level) {
        if (phase() >= 2 && phaseAge == phaseBreakTick()) {
            VeilEffects.phaseBreak(level, this, phase());
            if (phase() >= 3) {
                collapse.start();
            }
        }
    }

    /**
     * In phase 3 it never falls into the pit: over the fallen strip (or on the plinth, an island in it) it holds its
     * height and glides off (the fight goal leads it out).
     */
    private void holdOverThePit() {
        boolean hold = overThePit();
        if (hold != isNoGravity()) {
            setNoGravity(hold);
            if (hold) {
                Vec3 velocity = getDeltaMovement();
                setDeltaMovement(velocity.x, 0.0, velocity.z);
            }
        }
        double floor = site().origin().getY();
        if (hold && getY() < floor && getY() > floor - FLOOR_CATCH) {
            // Put there (a teleport) it fell a tick before it held: hovering it takes no step up, so the pit's edge
            // would stop it.
            setPos(getX(), floor, getZ());
        }
    }

    /** Whether {@code world} lies over the strip that falls in phase 3 (the plinth included). */
    boolean overStrip(Vec3 world) {
        Vec3 local = site().local(world);
        return Math.abs(local.x) <= VeilCloisterLayout.COLLAPSE_HALF_X + 0.5
                && Math.abs(local.z) <= VeilCloisterLayout.COLLAPSE_HALF_Z + 0.5;
    }

    /** Whether the strip has fallen or is falling: from then on it walks round it. */
    boolean pitOpen() {
        return phase() >= 3 && collapse.started();
    }

    /** Over the open pit (or the plinth in it): it holds its height there, glides, and gets off before it strikes. */
    boolean overThePit() {
        return pitOpen() && overStrip(position());
    }

    /** Whether a step {@code forward} blocks along its aim keeps it off the fallen strip. */
    boolean mayStepForward(double forward) {
        if (!pitOpen()) {
            return true;
        }
        float yaw = attackRunner().aimYaw() * Mth.DEG_TO_RAD;
        Vec3 to = position().add(-Mth.sin(yaw) * forward, 0.0, Mth.cos(yaw) * forward);
        return !overStrip(to) || overStrip(position());
    }

    @Override
    protected void onSleep() {
        clearFight();
    }

    /** Back to standing still and solid, with no blow, string, mist or fallen strip of a fight before. */
    private void clearFight() {
        mist.reset();
        collapse.reset();
        followUp = null;
        stillUntil = 0;
        behindTicks = 0;
        nextAttackTime = 0L;
        setAction(VeilAction.NONE);
        setNoGravity(false);
    }

    @Override
    public void die(DamageSource source) {
        boolean wasDead = dead;
        super.die(source);
        if (!wasDead && dead && !level().isClientSide()) {
            setVeiled(false);
            setAction(VeilAction.NONE);
        }
    }

    @Override
    @Nullable
    protected String interruptClip(CancelReason reason) {
        return switch (reason) {
            case PHASE -> phase() >= 3 ? VeilWardenMotion.PHASE_3_CLIP : VeilWardenMotion.PHASE_2_CLIP;
            case DEATH -> WardenControllers.DEATH;
            case STUN, SLEEP -> null;
        };
    }

    // ------------------------------------------------------------------------------------------------ attacks

    /** The gate before it walks or strikes: fighting, not stunned, not changing phase, not in the mist's cycle. */
    public boolean mayStrike() {
        return mayAttack() && tickCount >= stillUntil && !mist.busy();
    }

    /** Whether its pause is over. */
    boolean restedEnough() {
        return level().getGameTime() >= nextAttackTime;
    }

    private void rest(int ticks) {
        nextAttackTime = level().getGameTime() + ticks;
    }

    int behindTicks() {
        return behindTicks;
    }

    long ticksSinceAttack() {
        return level().getGameTime() - lastAttackEnd;
    }

    VeilMist mist() {
        return mist;
    }

    private static VeilWardenConfig veilConfig() {
        return ServerConfig.VEIL_WARDEN;
    }

    private int flashCooldown() {
        return veilConfig().flashCooldownTicks.get();
    }

    /** Starts {@code attack} at {@code target} on the runner; false when one already runs. Public for the GameTests. */
    public boolean strike(VeilAttack attack, LivingEntity target) {
        boolean started = attackRunner().start(this, attack.spec, attack, target);
        if (started && attack == VeilAttack.FLASH) {
            // From its start, not its plan: a plan can still be dropped (stun, re-plan).
            nextFlashTime = level().getGameTime() + flashCooldown();
        }
        return started;
    }

    /** The blow after the pause, by its rhythm; null when its prey is out of reach. */
    @Nullable
    VeilAttack plan(LivingEntity target) {
        boolean flashDue = phase() == 1 && level().getGameTime() >= nextFlashTime;
        return VeilRhythm.pick(phase(), distanceTo2d(target), flashDue, veilConfig().flashRadius.get(),
                veilConfig().slamRadius.get(), random);
    }

    boolean reaches(VeilAttack attack, LivingEntity target) {
        return VeilRhythm.reaches(attack, distanceTo2d(target), veilConfig().flashRadius.get(), veilConfig().slamRadius.get());
    }

    /** The runner ended {@code attack}: the string goes on, or it rests. */
    void attackEnded(VeilAttack attack, boolean completed) {
        if (attack == VeilAttack.REAR_SWEEP) {
            behindTicks = 0;
        }
        lastAttackEnd = level().getGameTime();
        setAction(VeilAction.NONE);
        LivingEntity target = getTarget();
        VeilAttack next = completed && target != null
                ? VeilRhythm.followUp(phase(), attack, distanceTo2d(target), veilConfig().slamRadius.get()) : null;
        if (completed && attack.spec.recoveryEnd() < attack.spec.length()) {
            // A string's opener: its clip plays out where it stands unless the second blow takes over. Also set before
            // a follow-up, which can still fail to start (prey gone, a stun); a started one does not look at it.
            stillUntil = Math.max(stillUntil, tickCount + attack.spec.length() - attack.spec.recoveryEnd());
        }
        if (next != null) {
            followUp = next;
            return;
        }
        rest(pause());
    }

    /** Ticks of rest after a blow or a string: the phase's range; in phase 2 it lingers and then goes into the mist. */
    private int pause() {
        return switch (phase()) {
            case 1 -> VeilRhythm.pause(veilConfig().pausePhase1Min.get(), veilConfig().pausePhase1Max.get(), random);
            case 2 -> veilConfig().lingerTicks.get();
            default -> VeilRhythm.pause(veilConfig().pausePhase3Min.get(), veilConfig().pausePhase3Max.get(), random);
        };
    }

    private void startFollowUp(@Nullable LivingEntity target) {
        VeilAttack next = followUp;
        followUp = null;
        if (next != null && !(mayAttack() && target != null && strike(next, target))) {
            rest(pause());
        }
    }

    /** Counts the ticks its prey keeps behind it; back in front it starts over. */
    private void tickBehind(@Nullable LivingEntity target) {
        if (target == null) {
            behindTicks = 0;
            return;
        }
        float off = Math.abs(Mth.wrapDegrees(yawTo(position(), target.position()) - getYRot()));
        if (off > BEHIND_DEG) {
            behindTicks++;
        } else if (off < FRONT_DEG) {
            behindTicks = 0;
        }
    }

    double distanceTo2d(LivingEntity target) {
        return Math.sqrt(Mth.lengthSquared(target.getX() - getX(), target.getZ() - getZ()));
    }

    /** Its legs' speed share now (0 standing, 1 full stride). */
    double walkShare() {
        return getMoveControl() instanceof WardenMoveControl move ? move.currentSpeed() : 0.0;
    }

    /**
     * Walks in phases 1 and 3 (faster off the mark in 3), glides as mist in phase 2 (MOTION §5.0 Q5), and over the open
     * pit, where it has no floor to walk on (it would crawl at its air speed).
     */
    @Override
    public WardenGait gait() {
        WardenGait gait = super.gait();
        double stop = veilConfig().approachStop.get();
        int accel = phase() >= 3 ? veilConfig().rageAccelTicks.get() : gait.accelTicks();
        return new WardenGait(gait.walkTurnDeg(), accel, gait.decelTicks(), gait.turnFirstDeg(), stop,
                Math.max(stop, veilConfig().approachGo.get()), phase() == 2 || overThePit());
    }

    /** While it is gone into the mist it turns at once (nobody sees it). */
    @Override
    public TurnRates turnRates() {
        TurnRates rates = super.turnRates();
        return isVeiled() ? new TurnRates(rates.approach(), rates.track(), rates.recovery(), GHOST_ACCEL) : rates;
    }

    /**
     * A local spot within its reach of the courtyard, at floor height; on the plinth as soon as its box would reach over
     * it (3 x 3, its box 2.5 wide), so it never stands in it.
     */
    static Vec3 onFloor(double x, double z) {
        double cx = Math.clamp(x, -ROAM, ROAM);
        double cz = Math.clamp(z, -ROAM, ROAM);
        double plinth = 1.5 + 1.25;
        return new Vec3(cx, Math.abs(cx) < plinth && Math.abs(cz) < plinth ? 1.0 : 0.0, cz);
    }

    // ------------------------------------------------------------------------------------------------ damage

    @Override
    public boolean isPickable() {
        return !isVeiled() && super.isPickable();
    }

    /** Whether a fighter's hit can land at all where it stands now. */
    boolean isSolid() {
        if (isVeiled()) {
            return false;
        }
        if (phase() != 2) {
            return true;
        }
        // In the mist it is only solid in the light of a seal pedestal.
        Vec3 local = site().local(position());
        double reach = ServerConfig.VEIL_WARDEN.sightCircleRadius.get() + getBbWidth() / 2.0;
        int p = VeilCloisterLayout.PEDESTAL;
        return VeilStrikes.near(new Vec3(Math.abs(local.x), 0.0, Math.abs(local.z)), new Vec3(p, 0.0, p), reach);
    }

    @Override
    protected float modifyDamage(DamageSource source, float amount) {
        if (isSolid()) {
            return amount;
        }
        VeilEffects.glance((ServerLevel) level(), this);
        return 0.0F;
    }

    /** The core behind the broken seal: open in phase 3. */
    public boolean coreOpen() {
        return phase() >= 3 && state() == WardenState.ACTIVE && isAlive();
    }

    boolean hurtCore(DamageSource source, float amount) {
        if (!coreOpen()) {
            return false;
        }
        boolean hurt = hurt(source, (float) (amount * ServerConfig.VEIL_WARDEN.coreDamageMultiplier.get()));
        if (hurt && level() instanceof ServerLevel serverLevel) {
            VeilEffects.coreHit(serverLevel, core.position().add(0.0, core.getBbHeight() / 2.0, 0.0));
        }
        return hurt;
    }

    /** 0 standing, 1 bent over after a slam: it goes down with the blow and up as it pushes off. */
    private float bend() {
        if (action() != VeilAction.SLAM) {
            return 0.0F;
        }
        int blend = VeilWardenMotion.SLAM.blendIn();
        int t = actionTicks() - blend;
        int down = VeilWardenMotion.SLAM.activeStart();
        if (t < down - CORE_BEND) {
            return 0.0F;
        }
        if (t < down) {
            return (t - down + CORE_BEND) / (float) CORE_BEND;
        }
        if (t < VeilWardenMotion.SLAM_UP_AGAIN) {
            return 1.0F;
        }
        return Math.max(0.0F, 1.0F - (t - VeilWardenMotion.SLAM_UP_AGAIN) / (float) CORE_RISE);
    }

    private void placeCore() {
        float bend = bend();
        double forward = Mth.lerp(bend, CORE_FORWARD, CORE_LOW_FORWARD);
        double up = Mth.lerp(bend, CORE_UP, CORE_LOW_UP);
        Vec3 ahead = Vec3.directionFromRotation(0.0F, yBodyRot).scale(forward);
        core.xo = core.getX();
        core.yo = core.getY();
        core.zo = core.getZ();
        core.xOld = core.xo;
        core.yOld = core.yo;
        core.zOld = core.zo;
        core.setPos(getX() + ahead.x, getY() + up, getZ() + ahead.z);
    }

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

    @Override
    protected double modelOverhang() {
        return 5.0;
    }

    // ------------------------------------------------------------------------------------------------ GeckoLib

    /**
     * MOTION MB-8: one body controller with the state's clips and every triggered one. The blows that may come out of
     * another blow and the interrupters blend in; the rest start at once, so the server's ticks are the clips' ticks.
     * The walks play at the pace of its feet over the ground.
     */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        Map<String, RawAnimation> clips = new HashMap<>();
        for (String name : VeilWardenMotion.TRIGGERED) {
            clips.put(name, RawAnimation.begin().thenPlay(clip(name)));
        }
        clips.put(VeilWardenMotion.DISSOLVE_CLIP, hold(VeilWardenMotion.DISSOLVE_CLIP));
        clips.put(WardenControllers.DEATH, SLUMP);
        int blend = WardenControllers.INTERRUPT_BLEND;
        int string = VeilWardenMotion.STRING_BLEND;
        WardenBodyController<TheVeilWarden> body = WardenControllers.body(this, 6, TheVeilWarden::stateClip, clips, Map.of(
                VeilWardenMotion.SWEEP_CLIP, string, VeilWardenMotion.THRUST_CLIP, string, VeilWardenMotion.SLAM_CLIP, string,
                VeilWardenMotion.DISSOLVE_CLIP, blend, VeilWardenMotion.PHASE_2_CLIP, blend,
                VeilWardenMotion.PHASE_3_CLIP, blend, WardenControllers.DEATH, blend));
        body.setAnimationSpeedHandler(warden -> {
            RawAnimation current = body.getCurrentRawAnimation();
            if (body.getTriggeredAnimation() != null || current != WALK && current != WALK_RAGE) {
                return 1.0;
            }
            return warden.strideSpeed(current == WALK_RAGE ? WALK_RAGE_STRIDE : WALK_STRIDE);
        });
        controllers.add(body);
    }

    private RawAnimation stateClip() {
        if (isDeadOrDying()) {
            return SLUMP;
        }
        return switch (state()) {
            case SLEEPING -> STATUE;
            case WAKING -> AWAKEN;
            case ACTIVE -> {
                boolean walking = gaitTracker().gait() == GaitTracker.Gait.WALK;
                int shown = shownPhase();
                if (shown == 2) {
                    yield IDLE_MIST;
                }
                yield shown >= 3 ? walking ? WALK_RAGE : IDLE_RAGE : walking ? WALK : IDLE;
            }
        };
    }

    /** Client: a walk clip's speed, from how fast its feet really go (MOTION MB-5). */
    private double strideSpeed(double stride) {
        double ground = walkAnimation.speed() / 4.0;
        return Mth.clamp(ground / stride, 0.6, 1.5);
    }

    private static String clip(String name) {
        return "animation.the_veil_warden." + name;
    }

    private static RawAnimation loop(String name) {
        return RawAnimation.begin().thenLoop(clip(name));
    }

    private static RawAnimation hold(String name) {
        return RawAnimation.begin().thenPlayAndHold(clip(name));
    }
}
