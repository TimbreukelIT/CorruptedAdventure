package nl.timtoys.corruptedadventure.entity.warden.motion;

import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.phys.Vec3;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;

/**
 * Walking with weight (MOTION MB-4): it speeds up over {@link WardenGait#accelTicks()}, slows down over
 * {@link WardenGait#decelTicks()} when nothing asks it to move, turns at {@link WardenGait#walkTurnDeg()} through the
 * warden's turning API, and stands to turn first when its way lies more than {@link WardenGait#turnFirstDeg()} off.
 * In glide mode it moves by its velocity (vanilla {@code travel}, so collisions and the leg animation stay right)
 * instead of by walking input. The gait is read every tick, so it may change per phase.
 * <p>
 * Like vanilla, a wanted position lasts one tick: a goal or the navigation sets it again each tick. Server only.
 */
public class WardenMoveControl extends MoveControl {
    private final SealWarden warden;
    /** 0..1 of the wanted speed. */
    private double fraction;
    private double topSpeed;

    public WardenMoveControl(SealWarden warden) {
        super(warden);
        this.warden = warden;
    }

    @Override
    public void tick() {
        if (operation == Operation.STRAFE || operation == Operation.JUMPING) {
            super.tick();
            return;
        }
        WardenGait gait = warden.gait();
        double wanted = 0.0;
        if (operation == Operation.MOVE_TO) {
            operation = Operation.WAIT;
            double dx = wantedX - warden.getX();
            double dz = wantedZ - warden.getZ();
            if (dx * dx + dz * dz > MIN_SPEED_SQR) {
                float yaw = (float) (Mth.atan2(dz, dx) * Mth.RAD_TO_DEG) - 90.0F;
                warden.turnToYaw(yaw, gait.walkTurnDeg());
                boolean onCourse = Math.abs(Mth.wrapDegrees(yaw - warden.getYRot())) <= gait.turnFirstDeg();
                topSpeed = speedModifier * warden.getAttributeValue(Attributes.MOVEMENT_SPEED);
                wanted = onCourse ? 1.0 : 0.0;
            }
        }
        fraction = wanted > fraction ? Math.min(wanted, fraction + 1.0 / gait.accelTicks())
                : Math.max(wanted, fraction - 1.0 / gait.decelTicks());
        if (fraction < 1.0E-6) {
            fraction = 0.0;
        }
        drive(gait);
    }

    /**
     * Vanilla's walking push grows with the square of the speed it is given ({@code setSpeed} becomes both the input and
     * its scale), so the root of the fraction makes the push, and the speed it settles at, follow the ramp linearly.
     */
    private void drive(WardenGait gait) {
        if (gait.glide()) {
            glide((float) (fraction * topSpeed));
            return;
        }
        float speed = (float) (Math.sqrt(fraction) * topSpeed);
        if (fraction > 0.0 && speed > MIN_SPEED) {
            warden.setSpeed(speed);
        } else {
            warden.setSpeed(0.0F);
            warden.setZza(0.0F);
        }
    }

    private void glide(float speed) {
        warden.setSpeed(0.0F);
        float yaw = warden.getYRot() * Mth.DEG_TO_RAD;
        Vec3 velocity = warden.getDeltaMovement();
        warden.setDeltaMovement(-Mth.sin(yaw) * speed, velocity.y, Mth.cos(yaw) * speed);
    }

    /** 0..1 of its wanted speed now. */
    public double currentSpeed() {
        return fraction;
    }

    /** Plants it at once (an attack starts): no walking input, no slide. */
    public void brake() {
        operation = Operation.WAIT;
        fraction = 0.0;
        warden.setSpeed(0.0F);
        warden.setZza(0.0F);
        warden.setXxa(0.0F);
        Vec3 velocity = warden.getDeltaMovement();
        warden.setDeltaMovement(0.0, velocity.y, 0.0);
    }
}
