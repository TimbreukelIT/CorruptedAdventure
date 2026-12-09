package nl.timtoys.corruptedadventure.entity.warden.ashsworn;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.WardenState;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;

import javax.annotation.Nullable;
import java.util.Map;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenControllers;

/**
 * The Ashsworn, seal warden of the border between ring 3 and ring 4: a fallen king of charred bronze who once kept the
 * water of ring 3 and lost it. Three phases: the ash cloud, the lava channels, the flood. His seal heart opens after
 * every ground slam and stays open in the last phase; hits from the front then count double.
 */
public class AshswornWarden extends SealWarden {
    /** The awakening animation: 4 s. */
    private static final int WAKE_TICKS = 80;
    /** The plant and the roar: 3 s; the channels open when the sword lands (1.5 s). */
    private static final int CHANGE_TICKS = 60;
    private static final int PLANT_HIT = 30;

    private static final EntityDataAccessor<Boolean> DATA_SEAL_OPEN =
            SynchedEntityData.defineId(AshswornWarden.class, EntityDataSerializers.BOOLEAN);

    private int sealTicks;
    private int changeTick;
    private boolean channelsOpen;
    private boolean flooded;
    @Nullable
    private Vec3 steamSpot;

    public AshswornWarden(EntityType<? extends AshswornWarden> type, Level level) {
        super(type, level);
        // He wades through his own lava.
        setPathfindingMalus(PathType.LAVA, 0.0F);
        setPathfindingMalus(PathType.WATER, 0.0F);
        setPathfindingMalus(PathType.DANGER_FIRE, 0.0F);
        setPathfindingMalus(PathType.DAMAGE_FIRE, 0.0F);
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

    @Override
    public int wakeTicks() {
        return WAKE_TICKS;
    }

    @Override
    protected int deathTicks() {
        return 100;
    }

    @Override
    protected int phaseTransitionTicks(int phase) {
        return CHANGE_TICKS;
    }

    @Override
    protected void onWakeStart() {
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

    @Override
    protected void onPhaseStart(int phase) {
        changeTick = 0;
        triggerAnim(AshswornAnimations.ACTIONS, phase == 2 ? "plant" : "roar");
        playSound(SoundEvents.WARDEN_ROAR, 4.0F, phase == 2 ? 0.5F : 0.7F);
    }

    @Override
    protected void fightTick(ServerLevel level, @Nullable WardenArena arena) {
        if (sealTicks > 0 && --sealTicks == 0 && phase() < 3) {
            entityData.set(DATA_SEAL_OPEN, false);
        }
        if (phase() >= 3 && !isSealOpen()) {
            openSeal(1);
        }
        if (arena == null) {
            return;
        }
        WardenSite site = arena.site();
        changeTick++;
        if (phase() == 1) {
            AshswornArenaChanges.ashCloud(level, site, fighters(), tickCount);
        }
        // A phase may be skipped past by one hard hit's worth of ticks, so each change checks what already happened.
        if (phase() >= 2 && !channelsOpen) {
            if (changeTick >= PLANT_HIT || phase() > 2) {
                channelsOpen = true;
                AshswornArenaChanges.openChannels(level, site);
            } else if (changeTick % 4 == 0) {
                AshswornArenaChanges.warnChannels(level, site);
            }
        }
        if (phase() >= 3) {
            if (!flooded && changeTick >= PLANT_HIT) {
                flooded = true;
                AshswornArenaChanges.flood(level, site);
            }
            if (flooded && !isChangingPhase()) {
                steamSpot = AshswornArenaChanges.steam(level, site, fighters(), steamSpot, tickCount);
            }
        }
    }

    @Override
    protected void onSleep() {
        sealTicks = 0;
        changeTick = 0;
        channelsOpen = false;
        flooded = false;
        steamSpot = null;
        entityData.set(DATA_SEAL_OPEN, false);
    }

    // A fight can resume after a reload: without these the lava would be laid into the flooded floor again.
    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("ChannelsOpen", channelsOpen);
        tag.putBoolean("Flooded", flooded);
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        channelsOpen = tag.getBoolean("ChannelsOpen");
        flooded = tag.getBoolean("Flooded");
    }

    @Override
    public boolean canStandOnFluid(FluidState fluid) {
        return fluid.is(net.minecraft.tags.FluidTags.LAVA);
    }

    @Override
    protected double modelOverhang() {
        return 5.0;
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

    @Override
    public String attackController() {
        return AshswornAnimations.ACTIONS;
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, AshswornAnimations.BODY, 6, state -> {
            if (isDeadOrDying()) {
                return state.setAndContinue(AshswornAnimations.DEATH);
            }
            return state.setAndContinue(switch (state()) {
                case SLEEPING -> AshswornAnimations.SLEEP;
                case WAKING -> AshswornAnimations.AWAKEN;
                case ACTIVE -> state.isMoving() ? AshswornAnimations.WALK : AshswornAnimations.IDLE;
            });
        }));
        // Attacks start without a blend, so the damage tick is the clip's tick; the phase clips blend in (MOTION MB-8).
        controllers.add(WardenControllers.action(this, AshswornAnimations.ACTIONS, Map.of(
                        "sweep", AshswornAnimations.SWEEP, "slam", AshswornAnimations.SLAM, "grab", AshswornAnimations.GRAB,
                        "plant", AshswornAnimations.PLANT, "roar", AshswornAnimations.ROAR),
                Map.of("plant", WardenControllers.INTERRUPT_BLEND, "roar", WardenControllers.INTERRUPT_BLEND), null));
        controllers.add(new AnimationController<>(this, AshswornAnimations.CLOAK, 10, state -> {
            if (state() == WardenState.SLEEPING || isDeadOrDying()) {
                return PlayState.STOP;
            }
            return state.setAndContinue(state() == WardenState.WAKING ? AshswornAnimations.CLOAK_RISE
                    : phase() >= 2 ? AshswornAnimations.CLOAK_WILD : AshswornAnimations.CLOAK_CALM);
        }));
        controllers.add(new AnimationController<>(this, AshswornAnimations.HATCH, 4, state ->
                isSealOpen() && !isDeadOrDying() ? state.setAndContinue(AshswornAnimations.HATCH_OPEN) : PlayState.STOP));
    }
}
