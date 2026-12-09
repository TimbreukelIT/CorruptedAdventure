package nl.timtoys.corruptedadventure.entity.warden.sun;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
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
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import java.util.Map;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenControllers;

/**
 * The Sun Warden, seal warden of boundary 2 to 3 (plate zegelwachter-grens2-3): a four-armed sandstone sentinel.
 * <ul>
 * <li>Phase 1: glaive sweep, a thrown sand fist that flings you back, sand spikes out of the floor.</li>
 * <li>Phase 2: dunes slide over the floor and four pillars collapse; it calls the storm (its seal heart lies bare then).
 * A touched seal pedestal sends out a dew wave that sweeps the sand away and stuns it, once per pedestal.</li>
 * <li>Phase 3: the storm wall closes to about half the floor, blind and hurt outside it; the heart stays bare.</li>
 * </ul>
 * The attacks are in {@link SunAttacks}, the arena in {@link SunArenaChanges}. The client reads the synced runes, heart,
 * storm radius and arena middle and draws the storm wall's particles itself.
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
    private static final DustParticleOptions STORM_DUST = new DustParticleOptions(new Vector3f(0.82F, 0.66F, 0.42F), 4.0F);

    private final SunWardenPart heart;
    private final SunWardenPart[] parts;
    private final SunAttacks attacks;
    private final SunArenaChanges changes;
    /** Server: set while a hit on the heart goes through. */
    private boolean heartHit;
    /** Client: ticks since the awakening began. */
    private int wakeAge;

    public SunWarden(EntityType<? extends SunWarden> type, Level level) {
        super(type, level);
        heart = new SunWardenPart(this);
        parts = new SunWardenPart[] {heart};
        attacks = new SunAttacks(this);
        changes = new SunArenaChanges(this);
        setId(ENTITY_COUNTER.getAndAdd(parts.length + 1) + 1);
    }

    @Override
    public WardenKind kind() {
        return WardenKind.SUN;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new SunWardenAttackGoal(this));
        goalSelector.addGoal(2, new SunWardenMoveGoal(this));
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

    @Override
    protected int phaseTransitionTicks(int phase) {
        return SunWardenTimings.ROAR;
    }

    @Override
    protected void onWakeStart() {
        changes.reset();
        entityData.set(DATA_RUNES, 15);
        entityData.set(DATA_CENTER, frame().origin());
        playSound(SoundEvents.RESPAWN_ANCHOR_SET_SPAWN, 4.0F, 0.5F);
    }

    @Override
    protected void onFightStart() {
        playSound(SoundEvents.RAVAGER_ROAR, 4.0F, 0.5F);
    }

    @Override
    protected void onPhaseStart(int phase) {
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        entityData.set(DATA_CALLING, false);
        triggerAnim(SunWardenAnimations.ACTION, SunWardenAnimations.ROAR);
        playSound(SoundEvents.WARDEN_ROAR, 4.0F, 0.7F);
        changes.startPhase(level, phase);
    }

    @Override
    protected void fightTick(ServerLevel level, @Nullable WardenArena arena) {
        attacks.tickWorld(level);
        changes.tick(level);
    }

    void beginAttack(SunAttack attack, LivingEntity target) {
        if (level() instanceof ServerLevel level) {
            faceTowards(target.position(), 30.0F);
            triggerAnim(SunWardenAnimations.ACTION, attack.animation);
            entityData.set(DATA_CALLING, attack == SunAttack.STORM_CALL);
            attacks.begin(level, attack);
        }
    }

    void endAttack() {
        entityData.set(DATA_CALLING, false);
    }

    void faceTowards(Vec3 point, float maxTurn) {
        float wanted = (float) (Mth.atan2(point.z - getZ(), point.x - getX()) * Mth.RAD_TO_DEG) - 90.0F;
        float yaw = Mth.approachDegrees(yBodyRot, wanted, maxTurn);
        setYRot(yaw);
        setYBodyRot(yaw);
        setYHeadRot(yaw);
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
        if (level().isClientSide()) {
            clientTick();
        } else if (tickCount % 5 == 0) {
            WardenArena arena = arena();
            if (arena != null) {
                entityData.set(DATA_CENTER, arena.site().origin());
                if (state() == WardenState.SLEEPING) {
                    entityData.set(DATA_RUNES, arena.filledPedestals());
                }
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

    @Override
    public String attackController() {
        return SunWardenAnimations.ACTION;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, SunWardenAnimations.AMBIENT, 0, this::ambientAnimation));
        controllers.add(new AnimationController<>(this, SunWardenAnimations.BODY, 6, this::bodyAnimation));
        controllers.add(new AnimationController<>(this, SunWardenAnimations.GUARD, 8, this::guardAnimation));
        // Attacks start without a blend, so the damage tick is the clip's tick; the roar blends in (MOTION MB-8).
        controllers.add(WardenControllers.action(this, SunWardenAnimations.ACTION, Map.of(
                        SunWardenAnimations.SWEEP, once(SunWardenAnimations.SWEEP),
                        SunWardenAnimations.THROW, once(SunWardenAnimations.THROW),
                        SunWardenAnimations.SPIKES, once(SunWardenAnimations.SPIKES),
                        SunWardenAnimations.STORM_CALL, once(SunWardenAnimations.STORM_CALL),
                        SunWardenAnimations.ROAR, once(SunWardenAnimations.ROAR)),
                Map.of(SunWardenAnimations.ROAR, WardenControllers.INTERRUPT_BLEND), null));
    }

    private static RawAnimation once(String name) {
        return RawAnimation.begin().thenPlay(name);
    }

    private PlayState ambientAnimation(AnimationState<SunWarden> animation) {
        if (looksAsleep() || isDeadOrDying()) {
            return PlayState.STOP;
        }
        return animation.setAndContinue(SunWardenAnimations.AMBIENT_LOOP);
    }

    private PlayState bodyAnimation(AnimationState<SunWarden> animation) {
        if (isDeadOrDying()) {
            return animation.setAndContinue(SunWardenAnimations.DEATH);
        }
        return animation.setAndContinue(switch (state()) {
            case SLEEPING -> SunWardenAnimations.STATUE;
            case WAKING -> SunWardenAnimations.WAKE;
            case ACTIVE -> isStunned() ? SunWardenAnimations.STUNNED
                    : animation.isMoving() ? SunWardenAnimations.WALK : SunWardenAnimations.IDLE;
        });
    }

    private PlayState guardAnimation(AnimationState<SunWarden> animation) {
        return isHeartExposed() && !isDeadOrDying() ? animation.setAndContinue(SunWardenAnimations.HEART_OPEN)
                : PlayState.STOP;
    }
}
