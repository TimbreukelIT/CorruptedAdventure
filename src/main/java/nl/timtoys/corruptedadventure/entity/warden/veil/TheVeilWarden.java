package nl.timtoys.corruptedadventure.entity.warden.veil;

import net.minecraft.core.BlockPos;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.entity.PartEntity;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import java.util.LinkedHashMap;
import java.util.Map;
import nl.timtoys.corruptedadventure.entity.warden.motion.CancelReason;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenControllers;

/**
 * The Veil Warden, keeper of the first seal: a fallen mist knight in the Veil Cloister. The fight itself is
 * {@link VeilFight} (attacks per phase) and {@link VeilCollapse} (what phase 3 breaks). It does not path: it glides over
 * the courtyard floor, so the fallen strip of phase 3 never swallows it.
 * <p>
 * Synced for the client: the running {@link VeilAction}, whether it is gone into the mist, and the middle of its
 * courtyard (the clear circles of phase 2 lie at fixed offsets round it).
 */
public class TheVeilWarden extends SealWarden {
    /** Ticks into the awakening at which the stone bursts off and the true colours show. */
    public static final int STONE_BURSTS = 44;
    private static final int DEATH_TICKS = 90;
    private static final int PHASE_TICKS = 60;
    /** The core's place (forward, up) standing and bent over after a slam. */
    private static final double CORE_FORWARD = 1.0;
    private static final double CORE_UP = 5.7;
    private static final double CORE_LOW_FORWARD = 1.7;
    private static final double CORE_LOW_UP = 2.6;
    private static final int SLAM_UP_AGAIN = 68;

    private static final EntityDataAccessor<Integer> DATA_ACTION =
            SynchedEntityData.defineId(TheVeilWarden.class, EntityDataSerializers.INT);
    private static final EntityDataAccessor<Boolean> DATA_VEILED =
            SynchedEntityData.defineId(TheVeilWarden.class, EntityDataSerializers.BOOLEAN);
    private static final EntityDataAccessor<BlockPos> DATA_CENTRE =
            SynchedEntityData.defineId(TheVeilWarden.class, EntityDataSerializers.BLOCK_POS);

    private static final String MAIN = "main";
    static final String ATTACK = "attack";
    private static final String SLUMP = "slump";

    private final VeilCorePart core;
    private final PartEntity<?>[] parts;
    private final VeilFight fight = new VeilFight(this);
    private final VeilCollapse collapse = new VeilCollapse();
    @Nullable
    private WardenSite looseSite;
    /** {@link #tickCount} at which the synced action, state last changed, on either side. */
    private int actionSince;
    private int stateSince;
    private WardenState seenState = WardenState.SLEEPING;

    public TheVeilWarden(EntityType<? extends TheVeilWarden> type, Level level) {
        super(type, level);
        core = new VeilCorePart(this);
        parts = new PartEntity<?>[]{core};
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
        setNoGravity(true);
    }

    @Override
    public WardenKind kind() {
        return WardenKind.VEIL;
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
        placeCore();
        if (level().isClientSide()) {
            VeilAmbience.clientTick(this);
        } else if (state() == WardenState.WAKING && level() instanceof ServerLevel serverLevel) {
            VeilEffects.waking(serverLevel, this, stateTicks());
        }
    }

    /** No walking physics: {@link VeilFight} places it. */
    @Override
    public void travel(Vec3 input) {
        setDeltaMovement(Vec3.ZERO);
        calculateEntityAnimation(false);
    }

    @Override
    public int wakeTicks() {
        return 80;
    }

    @Override
    protected int deathTicks() {
        return DEATH_TICKS;
    }

    @Override
    protected void onWakeStart() {
        entityData.set(DATA_CENTRE, site().origin());
        VeilEffects.wakeStart((ServerLevel) level(), this);
    }

    @Override
    protected void onFightStart() {
        fight.reset();
    }

    @Override
    protected void fightTick(ServerLevel level, @Nullable WardenArena arena) {
        // Not saved: after a restart mid-fight the client learns it again here.
        entityData.set(DATA_CENTRE, site().origin());
        // The collapse's progress is not saved: a reload in phase 3 runs it again.
        if (phase() >= 3 && !collapse.started()) {
            collapse.start();
        }
        collapse.tick(level, site());
        fight.tick(level);
    }

    @Override
    protected int phaseTransitionTicks(int phase) {
        return PHASE_TICKS;
    }

    @Override
    protected void onPhaseStart(int phase) {
        fight.reset();
        triggerAnim(ATTACK, "phase_shift");
        VeilEffects.phaseStart((ServerLevel) level(), this, phase);
        if (phase == 3) {
            collapse.start();
        }
    }

    @Override
    protected void onSleep() {
        fight.reset();
        collapse.reset();
        stopTriggeredAnim(ATTACK, null);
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

    /** Its death plays the slump on the attack controller at once, over any attack (SealWarden.die). */
    @Override
    @Nullable
    protected String interruptClip(CancelReason reason) {
        return reason == CancelReason.DEATH ? SLUMP : null;
    }

    @Override
    public String attackController() {
        return ATTACK;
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

    private void placeCore() {
        boolean bent = action() == VeilAction.SLAM && actionTicks() >= VeilAction.SLAM.impact() && actionTicks() < SLAM_UP_AGAIN;
        double forward = bent ? CORE_LOW_FORWARD : CORE_FORWARD;
        double up = bent ? CORE_LOW_UP : CORE_UP;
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

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        RawAnimation statue = loop("statue");
        RawAnimation awaken = hold("awaken");
        RawAnimation idle = loop("idle");
        RawAnimation walk = loop("walk");
        controllers.add(new AnimationController<>(this, MAIN, 8, state -> state.setAndContinue(switch (state()) {
            case SLEEPING -> statue;
            case WAKING -> awaken;
            case ACTIVE -> state.isMoving() ? walk : idle;
        })));
        Map<String, RawAnimation> clips = new LinkedHashMap<>();
        for (String name : new String[]{"sweep", "thrust", "flash", "strike", "slam", "phase_shift"}) {
            clips.put(name, RawAnimation.begin().thenPlay(clip(name)));
        }
        clips.put("dissolve", hold("dissolve"));
        clips.put(SLUMP, hold(SLUMP));
        // Attacks start without a blend, so the damage tick is the clip's tick; the phase shift and the slump blend in
        // (MOTION MB-8). A death stops any attack; the slump is the clip of dying.
        controllers.add(WardenControllers.action(this, ATTACK, clips,
                Map.of("phase_shift", WardenControllers.INTERRUPT_BLEND, SLUMP, WardenControllers.INTERRUPT_BLEND), SLUMP));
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
