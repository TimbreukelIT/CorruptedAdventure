package nl.timtoys.corruptedadventure.entity.warden.dummy;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArena;
import nl.timtoys.corruptedadventure.entity.warden.motion.CancelReason;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimatableManager;

import java.util.ArrayList;
import java.util.List;

/**
 * The stand-in of a kind without a warden of its own yet, and what the base's GameTests fight: it walks up (with the
 * weight of {@code WardenMoveControl}) and hits. Invisible (no model); it is the kind of its arena. It remembers the
 * clips the server triggered on it, for the motion GameTests.
 */
public final class DummyWarden extends SealWarden {
    public static final String STAGGER = "stagger";

    private final List<String> triggered = new ArrayList<>();
    private final List<String> stopped = new ArrayList<>();

    public DummyWarden(EntityType<? extends DummyWarden> type, Level level) {
        super(type, level);
        useWardenMoveControl();
    }

    /** The clips triggered on it so far (server), oldest first. */
    public List<String> triggered() {
        return triggered;
    }

    @Override
    public void triggerAnim(@Nullable String controllerName, String animName) {
        if (!level().isClientSide()) {
            triggered.add(animName);
        }
        super.triggerAnim(controllerName, animName);
    }

    /** The stops the server sent, oldest first: {@code controller:clip}, {@code *} for whatever was triggered. */
    public List<String> stopped() {
        return stopped;
    }

    @Override
    public void stopTriggeredAnim(@Nullable String controllerName, @Nullable String animName) {
        if (!level().isClientSide()) {
            stopped.add(controllerName + ":" + (animName == null ? "*" : animName));
        }
        super.stopTriggeredAnim(controllerName, animName);
    }

    @Override
    @Nullable
    protected String interruptClip(CancelReason reason) {
        return switch (reason) {
            case STUN -> STAGGER;
            case DEATH -> "death";
            case PHASE, SLEEP -> null;
        };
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
