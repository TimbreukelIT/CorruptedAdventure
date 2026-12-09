package nl.timtoys.corruptedadventure.entity.warden.motion;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.control.BodyRotationControl;

/**
 * The body is the yaw on both sides (MOTION MB-3): no vanilla slack of 75 degrees and no trailing turn of 10 + 10 ticks,
 * so hit areas, weak spots and part hitboxes match what the player sees. {@code SealWarden.tickHeadTurn} does the work;
 * this one does nothing. Made in the {@code Mob} constructor, before any field of the warden exists.
 */
public final class WardenBodyControl extends BodyRotationControl {
    public WardenBodyControl(Mob mob) {
        super(mob);
    }

    @Override
    public void clientTick() {
    }
}
