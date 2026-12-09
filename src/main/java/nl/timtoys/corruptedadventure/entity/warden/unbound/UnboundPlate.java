package nl.timtoys.corruptedadventure.entity.warden.unbound;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.registry.ModUnboundWarden;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animatable.GeoEntity;
import software.bernie.geckolib.animatable.instance.AnimatableInstanceCache;
import software.bernie.geckolib.animation.AnimatableManager;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.util.GeckoLibUtil;

/**
 * A plate of his own harness, torn out of its circle and thrown (phase 2 on). It flies straight, hurts the first fighter
 * it meets and falls apart after a few seconds. Never saved.
 */
public class UnboundPlate extends Entity implements GeoEntity {
    private static final int LIFE_TICKS = 50;
    private static final RawAnimation SPIN = RawAnimation.begin().thenLoop("animation.unbound_plate.spin");

    private final AnimatableInstanceCache geoCache = GeckoLibUtil.createInstanceCache(this);
    @Nullable
    private UnboundWarden thrower;
    private int age;

    public UnboundPlate(EntityType<? extends UnboundPlate> type, Level level) {
        super(type, level);
        noPhysics = true;
    }

    static void throwFrom(ServerLevel level, UnboundWarden thrower, Vec3 from, Vec3 at) {
        UnboundPlate plate = new UnboundPlate(ModUnboundWarden.UNBOUND_PLATE.get(), level);
        plate.thrower = thrower;
        // Cleared away with the arena's restore.
        plate.addTag("corruptedadventure.warden_temp");
        plate.setPos(from);
        plate.setDeltaMovement(at.subtract(from).normalize().scale(ServerConfig.UNBOUND_WARDEN.plateSpeed.get()));
        level.addFreshEntity(plate);
    }

    @Override
    public void tick() {
        super.tick();
        setPos(position().add(getDeltaMovement()));
        if (!(level() instanceof ServerLevel level)) {
            return;
        }
        if (++age > LIFE_TICKS || thrower == null || !thrower.isAlive()) {
            discard();
            return;
        }
        UnboundEffects.burst(level, UnboundEffects.CRACK, position(), 1, 0.2, 0.2, 0.2);
        AABB reach = getBoundingBox().inflate(0.3);
        for (ServerPlayer player : thrower.fighters()) {
            if (thrower.isPrey(player) && player.getBoundingBox().intersects(reach)) {
                float damage = (float) (thrower.attackDamage() * ServerConfig.UNBOUND_WARDEN.plateDamageFactor.get());
                if (player.hurt(damageSources().mobAttack(thrower), damage)) {
                    Vec3 push = getDeltaMovement().multiply(1.0, 0.0, 1.0).normalize();
                    player.setDeltaMovement(push.x * 0.7, 0.3, push.z * 0.7);
                    player.hurtMarked = true;
                }
                level.playSound(null, getX(), getY(), getZ(), SoundEvents.ANVIL_LAND, SoundSource.HOSTILE, 1.0F, 0.6F);
                discard();
                return;
            }
        }
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
    }

    @Override
    protected void readAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    protected void addAdditionalSaveData(CompoundTag tag) {
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
        controllers.add(new AnimationController<>(this, "spin", 0, state -> state.setAndContinue(SPIN)));
    }

    @Override
    public AnimatableInstanceCache getAnimatableInstanceCache() {
        return geoCache;
    }
}
