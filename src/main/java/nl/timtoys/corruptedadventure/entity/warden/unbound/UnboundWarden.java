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
import nl.timtoys.corruptedadventure.temple.unbound.ChainedPitLayout;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import java.util.LinkedHashMap;
import java.util.Map;
import software.bernie.geckolib.animation.RawAnimation;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenControllers;

/**
 * The Unbound Warden, the last seal warden (boundary 4-5), fase-4-zegelwachters-concept.md. A half-unravelled knight
 * held together by chains, in {@code The Chained Pit}.
 * <ul>
 * <li>Phase 1, the warden: chained to the middle he turns after his target; sword arc, thrown chain, mantle wave. One
 * pedestal's light rests on him at a time: hits from within it count double.</li>
 * <li>Phase 2, unbound: the chains spring and he walks the centre; his plates circle and are thrown, the small platforms
 * break, the fighters weigh less and the mist rises.</li>
 * <li>Phase 3, the shrinking middle: he hangs half in the pit at the north edge, helm broken open and the seal lock
 * bared (double); the socket platforms fall one by one and the centre crumbles from 15 across to 7.</li>
 * </ul>
 * He has no gravity and is placed by this class. Attacks in {@link UnboundAttacks}, the arena in
 * {@link UnboundArenaScript}, falling into the pit in {@link UnboundPitRules}.
 */
public class UnboundWarden extends SealWarden {
    /** Slots of the arena's synced numbers. */
    public static final int VALUE_BEAM = 0;
    public static final int VALUE_MIST_DEPTH = 1;
    public static final int VALUE_CENTRE_RADIUS = 2;

    public static final int WAKE_TICKS = 100;
    private static final int PHASE_CHANGE_TICKS = 60;
    private static final int DEATH_TICKS = 100;
    private static final double WALK_REACH = ChainedPitLayout.CENTRE_RADIUS * 0.47;
    private static final float TURN_DEGREES = 3.5F;
    private static final double SUNK_DEPTH = 5.5;
    private static final double SUNK_BEYOND_EDGE = 2.2;
    private static final double BEAM_SOCKET_REACH = ChainedPitLayout.SOCKET_RADIUS + 0.6;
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
    private int clientPhase = 1;

    public UnboundWarden(EntityType<? extends UnboundWarden> type, Level level) {
        super(type, level);
        lock = new UnboundLockPart(this);
        parts = new UnboundLockPart[]{lock};
        // The part ids follow the parent's (NeoForge, like the ender dragon: MC-158205).
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
        setNoGravity(true);
    }

    @Override
    public WardenKind kind() {
        return WardenKind.UNBOUND;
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
        if (factor > 1.0 && level() instanceof ServerLevel level) {
            UnboundEffects.burst(level, UnboundEffects.CRACK, lock.position().add(0.0, 1.0, 0.0), 12, 0.7, 0.7, 0.7);
            level.playSound(null, getX(), getY() + 6.0, getZ(), SoundEvents.AMETHYST_BLOCK_HIT, SoundSource.HOSTILE, 2.0F, 0.6F);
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
        attacks.cancel();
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

    @Override
    protected void onPhaseStart(int phase) {
        attacks.cancel();
        triggerAnim(UnboundAnimations.ACTION, phase == 2 ? UnboundAnimations.UNBIND : UnboundAnimations.SINK);
        if (level() instanceof ServerLevel level) {
            level.playSound(null, getX(), getY() + 6.0, getZ(), SoundEvents.CHAIN_BREAK, SoundSource.HOSTILE, 4.0F, 0.3F);
            level.playSound(null, getX(), getY() + 8.0, getZ(), SoundEvents.WARDEN_ANGRY, SoundSource.HOSTILE, 3.0F, 0.5F);
            UnboundEffects.burst(level, UnboundEffects.CRACK, position().add(0.0, 6.0, 0.0), 80, 2.0, 3.0, 2.0);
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
        move(arena);
        attacks.tick(level);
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

    // ------------------------------------------------------------------------------------------------ movement

    private void move(@Nullable WardenArena arena) {
        LivingEntity target = getTarget();
        if (phase() >= 3) {
            if (arena != null) {
                // Down over the north edge, following it as it crumbles.
                Vec3 spot = sunkSpot(arena);
                Vec3 step = spot.subtract(position());
                double speed = isChangingPhase() ? 0.2 : 0.08;
                setPos(step.length() <= speed ? spot : position().add(step.normalize().scale(speed)));
                turnTo(arena.site().facing().toYRot(), TURN_DEGREES * 2.0F);
            }
        } else if (target != null && !attacks.busy() && !isChangingPhase() && !isStunned()) {
            turnTo(yawTo(target.position()), TURN_DEGREES);
            if (phase() == 2 && arena != null && horizontalDistance(target.position()) > 5.0) {
                walkTowards(arena, target.position());
            }
        }
        setDeltaMovement(Vec3.ZERO);
    }

    private Vec3 sunkSpot(WardenArena arena) {
        double radius = arena.value(VALUE_CENTRE_RADIUS) > 0 ? arena.value(VALUE_CENTRE_RADIUS) : ChainedPitLayout.CENTRE_RADIUS;
        return arena.site().world(new Vec3(0.0, -SUNK_DEPTH, -(radius + SUNK_BEYOND_EDGE)));
    }

    private void walkTowards(WardenArena arena, Vec3 goal) {
        Vec3 home = arena.statuePosition();
        Vec3 step = goal.subtract(position()).multiply(1.0, 0.0, 1.0).normalize().scale(getAttributeValue(Attributes.MOVEMENT_SPEED) * 0.35);
        Vec3 next = position().add(step);
        Vec3 fromHome = new Vec3(next.x - home.x, 0.0, next.z - home.z);
        if (fromHome.length() > WALK_REACH) {
            fromHome = fromHome.normalize().scale(WALK_REACH);
        }
        setPos(home.x + fromHome.x, home.y, home.z + fromHome.z);
    }

    private float yawTo(Vec3 point) {
        return (float) (Mth.atan2(point.z - getZ(), point.x - getX()) * Mth.RAD_TO_DEG) - 90.0F;
    }

    private void turnTo(float yaw, float most) {
        float next = Mth.approachDegrees(getYRot(), yaw, most);
        setYRot(next);
        setYBodyRot(next);
        setYHeadRot(next);
    }

    /** An attack turns him onto its mark at once (not in phase 3, where he hangs facing the platform). */
    void faceNow(Vec3 point) {
        if (phase() < 3) {
            turnTo(yawTo(point), 40.0F);
        }
    }

    Vec3 forward() {
        float yaw = yBodyRot * Mth.DEG_TO_RAD;
        return new Vec3(-Mth.sin(yaw), 0.0, Mth.cos(yaw));
    }

    /** The direction he faces as a mathematical angle (0 = +x). */
    double facingAngle() {
        Vec3 forward = forward();
        return Math.atan2(forward.z, forward.x);
    }

    /** His left hand, which throws the chain. */
    Vec3 handPosition() {
        Vec3 forward = forward();
        Vec3 left = new Vec3(forward.z, 0.0, -forward.x);
        return position().add(0.0, 6.2, 0.0).add(forward.scale(2.2)).add(left.scale(1.4));
    }

    /** The middle of the arena floor, wherever he hangs. */
    Vec3 floorCentre() {
        WardenArena arena = arena();
        return arena != null ? arena.statuePosition() : position();
    }

    double horizontalDistance(Vec3 point) {
        return Math.hypot(point.x - getX(), point.z - getZ());
    }

    double attackDamage() {
        return getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    // ------------------------------------------------------------------------------------------------ vanilla

    @Override
    public void tick() {
        super.tick();
        if (!isRemoved() && level() instanceof ServerLevel level && state() == WardenState.WAKING) {
            WardenArena arena = arena();
            if (arena != null) {
                script.pullUpDrawbridge(level, arena, stateTicks());
            }
        }
        placeLock();
    }

    @Override
    protected void onSleep() {
        attacks.cancel();
        script.reset();
        beamTicks = 0;
        entityData.set(DATA_BEAM, -1);
    }

    @Override
    protected double modelOverhang() {
        return 5.0;
    }

    // ------------------------------------------------------------------------------------------------ GeckoLib

    @Override
    public String attackController() {
        return UnboundAnimations.ACTION;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, UnboundAnimations.BODY, 8, this::bodyAnimation));
        Map<String, RawAnimation> clips = new LinkedHashMap<>();
        for (String name : new String[]{UnboundAnimations.SWEEP, UnboundAnimations.CHAIN_THROW, UnboundAnimations.MANTLE_SWEEP,
                UnboundAnimations.PLATE_THROW, UnboundAnimations.UNBIND, UnboundAnimations.SINK, UnboundAnimations.SLAM}) {
            clips.put(name, UnboundAnimations.once(name));
        }
        // Attacks start without a blend, so the damage tick is the clip's tick (MOTION MB-8). The phase clips blend in,
        // and so does the slam: it starts from the sunk pose of phase 3, which its first frame does not match yet (M4).
        controllers.add(WardenControllers.action(this, UnboundAnimations.ACTION, clips,
                Map.of(UnboundAnimations.UNBIND, WardenControllers.INTERRUPT_BLEND,
                        UnboundAnimations.SINK, WardenControllers.INTERRUPT_BLEND,
                        UnboundAnimations.SLAM, WardenControllers.INTERRUPT_BLEND), null));
    }

    private PlayState bodyAnimation(AnimationState<UnboundWarden> state) {
        if (isDeadOrDying()) {
            return state.setAndContinue(UnboundAnimations.DEATH);
        }
        return state.setAndContinue(switch (state()) {
            case SLEEPING -> UnboundAnimations.DORMANT;
            case WAKING -> UnboundAnimations.WAKE;
            case ACTIVE -> phase() >= 3 ? UnboundAnimations.IDLE_SUNK : UnboundAnimations.IDLE;
        });
    }
}
