package nl.timtoys.corruptedadventure.entity.warden.dummy;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import software.bernie.geckolib.animation.AnimatableManager;

/**
 * The stand-in of a kind without a warden of its own yet, and what the base's GameTests fight: it walks up and hits.
 * Invisible (no model); it is the kind of its arena.
 */
public final class DummyWarden extends SealWarden {
    public DummyWarden(EntityType<? extends DummyWarden> type, Level level) {
        super(type, level);
    }

    @Override
    public WardenKind kind() {
        WardenArena arena = arena();
        return arena == null ? WardenKind.VEIL : arena.kind();
    }

    @Override
    protected void registerGoals() {
        super.registerGoals();
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.0, true) {
            @Override
            public boolean canUse() {
                return mayAttack() && super.canUse();
            }
        });
        goalSelector.addGoal(3, new LookAtPlayerGoal(this, Player.class, 24.0F));
    }

    @Override
    public void registerControllers(AnimatableManager.ControllerRegistrar controllers) {
    }
}
