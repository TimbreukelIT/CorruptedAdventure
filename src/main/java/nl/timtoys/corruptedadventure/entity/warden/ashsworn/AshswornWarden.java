package nl.timtoys.corruptedadventure.entity.warden.ashsworn;

import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.entity.warden.motion.CancelReason;
import nl.timtoys.corruptedadventure.entity.warden.motion.GaitTracker;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenBodyController;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenControllers;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenMoveControl;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationState;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.Map;

/**
 * The Ashsworn, seal warden of the border between ring 3 and ring 4: a fallen king of charred bronze who once kept the
 * water of ring 3 and lost it. Three phases: the ash cloud, the lava channels, the flood. His seal heart opens after
 * every ground slam and stays open in the last phase; hits from the front then count double.
 * <p>
 * His attacks run on the shared attack runner ({@link AshswornMotion}'s specs, {@link AshswornStrikes}), chosen by
 * {@link AshswornRhythm}; he walks with weight and turns only through the turning API (MOTION §3 M3). A phase change
 * plays its clip ({@code plant}, {@code roar}) and the arena changes on that clip's frames.
 */
public class AshswornWarden extends SealWarden {
    /** The awakening animation: 4 s. */
    private static final int WAKE_TICKS = 80;
    /** The channels open ring by ring from the middle out, over this many ticks. */
    private static final int CHANNEL_WAVE = 10;
    /** Blocks a tick his feet cover in the walk clips at speed 1 (the clip's two steps over its length). */
    private static final double WALK_STRIDE = 0.095;
    /** His steps sound once a stride of his (3.4 blocks), not vanilla's 1.7 ({@code moveDist} grows by 0.6 a block). */
    private static final float STEP_SPACING = 3.4F * 0.6F;

    private static final int PHASE_LONG_AGO = Integer.MAX_VALUE / 2;

    private static final EntityDataAccessor<Boolean> DATA_SEAL_OPEN =
            SynchedEntityData.defineId(AshswornWarden.class, EntityDataSerializers.BOOLEAN);

    private final AshswornStrikes strikes;
    private int sealTicks;
    /**
     * Ticks since the phase changed: 0 on the change's own tick, so clip tick c of the phase clip is blend + c. A loaded
     * or reset warden starts far past every frame, so the arena catches up with its phase at once.
     */
    private int phaseAge = PHASE_LONG_AGO;
    /** Rings of the channels opened so far; {@link #CHANNEL_WAVE} when all are open. */
    private int channelRings;
    private boolean flooded;
    @Nullable
    private Vec3 steamSpot;
    /** Server: when he may choose his next attack, when the last ended and when the grip is ready again. */
    private long nextAttackTime;
    private long lastAttackEnd;
    private long gripReadyAt;
    /** Server: what follows the attack that just ended, on the same tick (a string), and the string's blows so far. */
    @Nullable
    private AshswornAttack followUp;
    private int stringBlows;
    /** Server: no attack and no walking before this tick count (a string's grip plays out). */
    private int stillUntil;
    /** Server: ticks his prey has kept behind him. */
    private int behindTicks;

    public AshswornWarden(EntityType<? extends AshswornWarden> type, Level level) {
        super(type, level);
        // He wades through his own lava.
        setPathfindingMalus(PathType.LAVA, 0.0F);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.DANGER_FIRE, 0.0F);
        setPathfindingMalus(PathType.DAMAGE_FIRE, 0.0F);
        strikes = new AshswornStrikes(this);
        useWardenMoveControl();
    }

    public static AttributeSupplier.Builder createAttributes() {
        return wardenAttributes();
    }

    @Override
    public WardenKind kind() {
        return WardenKind.ASH;
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(1, new AshswornFightGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(DATA_SEAL_OPEN, false);
    }

    public boolean isSealOpen() {
        return entityData.get(DATA_SEAL_OPEN);
    }

    public void openSeal(int ticks) {
        sealTicks = Math.max(sealTicks, ticks);
        if (sealTicks > 0 && !isSealOpen()) {
            entityData.set(DATA_SEAL_OPEN, true);
            playSound(SoundEvents.BEACON_DEACTIVATE, 3.0F, 0.6F);
        }
    }

    float attackDamage() {
        return (float) getAttributeValue(Attributes.ATTACK_DAMAGE);
    }

    AshswornStrikes strikes() {
        return strikes;
    }

    @Override
    protected float modifyDamage(DamageSource source, float amount) {
        Entity from = source.getDirectEntity();
        if (!isSealOpen() || from == null) {
            return amount;
        }
        // The heart sits in his breast: only from in front of him.
        Vec3 to = from.position().subtract(position()).multiply(1.0, 0.0, 1.0);
        Vec3 facing = Vec3.directionFromRotation(0.0F, yBodyRot);
        if (to.dot(facing) <= 0.0) {
            return amount;
        }
        if (level() instanceof ServerLevel level) {
            Vec3 heart = position().add(facing.scale(2.0)).add(0.0, 7.9, 0.0);
            level.sendParticles(ParticleTypes.END_ROD, heart.x, heart.y, heart.z, 8, 0.3, 0.3, 0.3, 0.1);
        }
        return (float) (amount * ServerConfig.ASHSWORN.sealDamageFactor.get());
    }

    // ------------------------------------------------------------------------------------------------ fight

    @Override
    public int wakeTicks() {
        return WAKE_TICKS;
    }

    @Override
    protected int deathTicks() {
        return WardenControllers.INTERRUPT_BLEND + AshswornMotion.DEATH_LENGTH;
    }

    @Override
    protected int phaseTransitionTicks(int phase) {
        return WardenControllers.INTERRUPT_BLEND + (phase == 2 ? AshswornMotion.PLANT_LENGTH : AshswornMotion.ROAR_LENGTH);
    }

    @Override
    protected void onWakeStart() {
        // Also here: a fight state that outlived a reset (say a string due on the next tick) must not carry over.
        forgetFight();
        playSound(SoundEvents.WARDEN_EMERGE, 4.0F, 0.6F);
        if (level() instanceof ServerLevel level) {
            // The crust of ash bursts off him.
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.LIGHT_GRAY_CONCRETE_POWDER.defaultBlockState()),
                    getX(), getY() + 6.0, getZ(), 200, 1.8, 3.5, 1.8, 0.2);
        }
    }

    @Override
    protected void onFightStart() {
        playSound(SoundEvents.WARDEN_ROAR, 4.0F, 0.6F);
    }

    /** The phase clip (triggered by the base as the interrupt clip) plays; the arena changes wait for its frames. */
    @Override
    protected void onPhaseStart(int phase) {
        // fightTick counts it up to 0 in this same tick.
        phaseAge = -1;
        followUp = null;
        stringBlows = 0;
        playSound(SoundEvents.RAVAGER_STUNNED, 4.0F, 0.5F);
    }

    @Override
    protected void fightTick(ServerLevel level, @Nullable WardenArena arena) {
        if (sealTicks > 0 && --sealTicks == 0 && phase() < 3) {
            entityData.set(DATA_SEAL_OPEN, false);
        }
        if (phase() >= 3 && !isSealOpen()) {
            openSeal(1);
        }
        if (phaseAge < PHASE_LONG_AGO) {
            phaseAge++;
        }
        tickBehind();
        tickArena(level, arena);
        startFollowUp();
    }

    /** The ash cloud, then the channels and the flood on their clips' frames (clip time = server time, blend included). */
    private void tickArena(ServerLevel level, @Nullable WardenArena arena) {
        if (arena == null) {
            return;
        }
        WardenSite site = arena.site();
        int phase = phase();
        if (phase == 1) {
            AshswornArenaChanges.ashCloud(level, site, fighters(), tickCount);
        }
        int plantHit = WardenControllers.INTERRUPT_BLEND + AshswornMotion.PLANT_HIT;
        // A phase may be skipped past by one hard hit's worth of ticks, so each change checks what already happened.
        if (phase >= 2 && channelRings < CHANNEL_WAVE) {
            if (phase > 2) {
                AshswornArenaChanges.openChannels(level, site, 0.0, Double.MAX_VALUE);
                channelRings = CHANNEL_WAVE;
            } else if (phaseAge >= plantHit) {
                // From the sword outward: one ring a tick.
                double radius = AshswornArenaChanges.channelReach();
                AshswornArenaChanges.openChannels(level, site, radius * channelRings / CHANNEL_WAVE,
                        channelRings + 1 == CHANNEL_WAVE ? Double.MAX_VALUE : radius * (channelRings + 1) / CHANNEL_WAVE);
                channelRings++;
            } else if (phaseAge % 4 == 0) {
                AshswornArenaChanges.warnChannels(level, site);
            }
        }
        if (phase >= 3) {
            int peak = WardenControllers.INTERRUPT_BLEND + AshswornMotion.ROAR_PEAK;
            if (!flooded && phaseAge >= peak) {
                flooded = true;
                playSound(SoundEvents.WARDEN_ROAR, 4.0F, 0.7F);
                AshswornArenaChanges.flood(level, site);
            }
            if (flooded && !isChangingPhase()) {
                steamSpot = AshswornArenaChanges.steam(level, site, fighters(), steamSpot, tickCount);
            }
        }
    }

    /** Counts the ticks his prey keeps behind him (more than 120 degrees off his facing); back in front it starts over. */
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
        AshswornAttack next = followUp;
        followUp = null;
        if (next == null) {
            return;
        }
        LivingEntity target = getTarget();
        if (!mayStrike() || target == null || !strike(next, target)) {
            stringBlows = 0;
            rest(next == AshswornAttack.GRAB_TO_SLAM ? AshswornAttack.GRAB_STRING : null);
        }
    }

    /** The pause after {@code ended} (null: no clip still running). */
    private void rest(@Nullable AshswornAttack ended) {
        nextAttackTime = level().getGameTime() + AshswornRhythm.pause(phase(), random);
        if (ended == AshswornAttack.GRAB_STRING) {
            // Its clip runs on to its end without the slam: he stands until then instead of sliding off planted.
            stillUntil = Math.max(stillUntil,
                    tickCount + AshswornMotion.GRAB.length() - AshswornMotion.GRAB_HANDOVER);
        }
    }

    @Override
    @Nullable
    protected String interruptClip(CancelReason reason) {
        return switch (reason) {
            case PHASE -> phase() >= 3 ? AshswornAnimations.ROAR : AshswornAnimations.PLANT;
            case DEATH -> WardenControllers.DEATH;
            case STUN, SLEEP -> null;
        };
    }

    // ------------------------------------------------------------------------------------------------ attacks

    /** The gate before he walks or strikes: fighting, not stunned, not changing phase, not standing out a clip. */
    public boolean mayStrike() {
        return mayAttack() && tickCount >= stillUntil;
    }

    /** Whether his pause is over. */
    boolean restedEnough() {
        return level().getGameTime() >= nextAttackTime;
    }

    /** Ticks his prey has kept behind him. */
    int behindTicks() {
        return behindTicks;
    }

    /** Ticks since his last attack ended. */
    long ticksSinceAttack() {
        return level().getGameTime() - lastAttackEnd;
    }

    /** Starts {@code attack} at {@code target} on the runner; false when one already runs. Public for the GameTests. */
    public boolean strike(AshswornAttack attack, LivingEntity target) {
        return attackRunner().start(this, attack.spec, attack, target);
    }

    /** The attack after the pause, by his rhythm; null when nothing reaches yet. */
    @Nullable
    AshswornAttack plan(LivingEntity target) {
        boolean behind = behindTicks >= ServerConfig.ASHSWORN.rearTicks.get();
        boolean gripReady = level().getGameTime() >= gripReadyAt;
        return AshswornRhythm.pick(phase(), distanceTo2d(target), behind, gripReady,
                ServerConfig.ASHSWORN.grabRange.get(), random);
    }

    /** The runner ended {@code attack}: the string goes on, or he rests. */
    void attackEnded(AshswornAttack attack, boolean completed) {
        long now = level().getGameTime();
        if (attack.grips()) {
            gripReadyAt = now + ServerConfig.ASHSWORN.grabCooldownTicks.get();
        }
        if (attack == AshswornAttack.BACKHAND) {
            behindTicks = 0;
        }
        lastAttackEnd = now;
        stringBlows++;
        AshswornAttack next = completed && getTarget() != null ? AshswornRhythm.followUp(phase(), attack, stringBlows) : null;
        if (next != null) {
            followUp = next;
        } else {
            stringBlows = 0;
            rest(completed ? attack : null);
        }
    }

    double distanceTo2d(LivingEntity target) {
        return Math.sqrt(Mth.lengthSquared(target.getX() - getX(), target.getZ() - getZ()));
    }

    /** His legs' speed share now (0 standing, 1 full stride). */
    double walkShare() {
        return getMoveControl() instanceof WardenMoveControl move ? move.currentSpeed() : 0.0;
    }

    @Override
    protected void onSleep() {
        forgetFight();
        channelRings = 0;
        flooded = false;
        steamSpot = null;
        entityData.set(DATA_SEAL_OPEN, false);
    }

    /** The attack state of the fight: strings, pauses, cooldowns, the shock's struck list and the seal's timer. */
    private void forgetFight() {
        strikes.reset();
        sealTicks = 0;
        phaseAge = PHASE_LONG_AGO;
        followUp = null;
        stringBlows = 0;
        nextAttackTime = 0L;
        gripReadyAt = 0L;
        stillUntil = 0;
        behindTicks = 0;
    }

    /** Whether all lava channels are open (phase 2 on), for the checks. */
    public boolean channelsOpen() {
        return channelRings >= CHANNEL_WAVE;
    }

    /** Whether the water came in (phase 3), for the checks. */
    public boolean flooded() {
        return flooded;
    }

    // A fight can resume after a reload: without these the lava would be laid into the flooded floor again.
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("ChannelsOpen", channelRings >= CHANNEL_WAVE);
        tag.putBoolean("Flooded", flooded);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        channelRings = tag.getBoolean("ChannelsOpen") ? CHANNEL_WAVE : 0;
        flooded = tag.getBoolean("Flooded");
    }

    // ------------------------------------------------------------------------------------------------ body

    @Override
    public boolean canStandOnFluid(FluidState fluid) {
        return fluid.is(net.minecraft.tags.FluidTags.LAVA);
    }

    @Override
    protected double modelOverhang() {
        return 5.0;
    }

    @Override
    protected float nextStep() {
        return moveDist + STEP_SPACING;
    }

    /** A heavy step, once a stride of his (server side, so it is heard behind you too). */
    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        playSound(SoundEvents.WARDEN_STEP, 2.5F, 0.55F);
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide() && state() == WardenState.ACTIVE && isAlive()) {
            // Embers drift off the mantle of ash.
            // Sparingly: his shape and glow must stay readable.
            if (tickCount % 4 == 0) {
                level().addParticle(tickCount % 12 == 0 ? ParticleTypes.LAVA : ParticleTypes.SMOKE,
                        getRandomX(1.2), getY() + random.nextDouble() * 6.0, getRandomZ(1.2), 0.0, 0.03, 0.0);
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ GeckoLib

    /**
     * MOTION MB-8: the cloak and hatch overlays first, the body last (it wins on its bones). The walk plays at the pace of
     * his feet over the ground, everything else at 1, so the server's ticks stay the clips' ticks.
     */
    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(WardenControllers.overlay(this, AshswornAnimations.CLOAK, 10, this::cloakAnimation));
        controllers.add(WardenControllers.overlay(this, AshswornAnimations.HATCH, 4, this::hatchAnimation));
        Map<String, RawAnimation> clips = new HashMap<>();
        for (String clip : AshswornMotion.TRIGGERED) {
            clips.put(clip, AshswornAnimations.once(clip));
        }
        clips.put(WardenControllers.DEATH, AshswornAnimations.DEATH);
        int blend = WardenControllers.INTERRUPT_BLEND;
        WardenBodyController<AshswornWarden> body = WardenControllers.body(this, 6, AshswornWarden::stateClip, clips,
                Map.of(AshswornAnimations.PLANT, blend, AshswornAnimations.ROAR, blend, WardenControllers.DEATH, blend));
        body.setAnimationSpeedHandler(warden -> body.getTriggeredAnimation() == null
                && isWalk(body.getCurrentRawAnimation()) ? warden.strideSpeed() : 1.0);
        controllers.add(body);
    }

    private static boolean isWalk(@Nullable RawAnimation animation) {
        return animation == AshswornAnimations.WALK || animation == AshswornAnimations.WALK_P3;
    }

    /** Client: the walk clip's speed, from how fast his feet really go (MOTION MB-5). */
    private double strideSpeed() {
        double ground = walkAnimation.speed() / 4.0;
        return Mth.clamp(ground / WALK_STRIDE, 0.4, 1.3);
    }

    private RawAnimation stateClip() {
        if (isDeadOrDying()) {
            return AshswornAnimations.DEATH;
        }
        return switch (state()) {
            case SLEEPING -> AshswornAnimations.SLEEP;
            case WAKING -> AshswornAnimations.AWAKEN;
            case ACTIVE -> switch (gaitTracker().gait()) {
                case WALK -> phase() >= 3 ? AshswornAnimations.WALK_P3 : AshswornAnimations.WALK;
                case TURN_LEFT -> AshswornAnimations.TURN_LEFT;
                case TURN_RIGHT -> AshswornAnimations.TURN_RIGHT;
                case STILL -> AshswornAnimations.STANCE;
            };
        };
    }

    private PlayState cloakAnimation(AnimationState<AshswornWarden> animation) {
        if (state() == WardenState.SLEEPING || isDeadOrDying()) {
            return PlayState.STOP;
        }
        return animation.setAndContinue(state() == WardenState.WAKING ? AshswornAnimations.CLOAK_RISE
                : phase() >= 2 ? AshswornAnimations.CLOAK_WILD : AshswornAnimations.CLOAK_CALM);
    }

    /** Open while the seal is; when it closes the doors swing shut once, and then nothing keys them. */
    private PlayState hatchAnimation(AnimationState<AshswornWarden> animation) {
        if (isDeadOrDying()) {
            return PlayState.STOP;
        }
        if (isSealOpen()) {
            return animation.setAndContinue(AshswornAnimations.HATCH_OPEN);
        }
        RawAnimation current = animation.getController().getCurrentRawAnimation();
        if (current == AshswornAnimations.HATCH_OPEN || current == AshswornAnimations.HATCH_CLOSE) {
            return animation.setAndContinue(AshswornAnimations.HATCH_CLOSE);
        }
        return PlayState.STOP;
    }
}
