package nl.timtoys.corruptedadventure.entity.warden.unbound;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.neoforged.neoforge.entity.PartEntity;

/**
 * The seal lock on his chest, a hitbox of its own (the weak spot). Placed on both sides every tick, never saved or sent:
 * the client makes its own with the parent.
 */
public final class UnboundLockPart extends PartEntity<UnboundWarden> {
    static final float SIZE = 2.0F;
    private static final EntityDimensions DIMENSIONS = EntityDimensions.scalable(SIZE, SIZE);

    UnboundLockPart(UnboundWarden parent) {
        super(parent);
        refreshDimensions();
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
    public boolean isPickable() {
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !isInvulnerableTo(source) && getParent().hurtLock(source, amount);
    }

    @Override
    public boolean is(Entity entity) {
        return this == entity || getParent() == entity;
    }

    @Override
    public EntityDimensions getDimensions(Pose pose) {
        return DIMENSIONS;
    }

    @Override
    public boolean shouldBeSaved() {
        return false;
    }
}
