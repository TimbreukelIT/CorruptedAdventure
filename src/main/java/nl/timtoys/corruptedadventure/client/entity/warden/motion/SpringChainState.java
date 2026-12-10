package nl.timtoys.corruptedadventure.client.entity.warden.motion;

import net.minecraft.util.Mth;
import nl.timtoys.corruptedadventure.entity.warden.motion.SpringChain;

import java.util.Arrays;

/**
 * The swing of one {@link SpringChain} of one warden (MOTION MB-11), pure so it can be tested. Angles are degrees round
 * the model's x and z axes (see {@link ModelSpace}).
 * <p>
 * Once per tick the warden's motion gives a <i>drive</i>: the angle the cloth would hang at if that motion went on
 * (turning, speeding up or slowing down, the clip swinging the bone it hangs from). Every frame each bone springs toward
 * that drive as it was {@code i × lagPerBone} ticks ago, a little further for the bones down the chain; a bone gets the
 * difference with the bone above it, so the chain bends and its end whips after. Semi-implicit Euler in steps of at
 * most a quarter tick.
 */
final class SpringChainState {
    /** Ticks of drive kept for the delays down the chain. */
    private static final int HISTORY = 32;
    private static final float MAX_STEP = 0.25F;
    /** Each bone further down hangs this much further out than the one above (a cloth bends, it does not swing stiff). */
    private static final float TIP_GAIN = 0.3F;
    /** How fast a controller bone's weight is followed, ticks. */
    private static final float WEIGHT_TICKS = 4.0F;

    private final SpringChain chain;
    private final int size;
    private final float[] angleX;
    private final float[] angleZ;
    private final float[] speedX;
    private final float[] speedZ;
    private final float[] driveX = new float[HISTORY];
    private final float[] driveZ = new float[HISTORY];
    /** Index of the newest drive sample; -1 = none yet. */
    private int newest = -1;
    private int samples;
    private double newestTime;
    private float weight = 1.0F;

    SpringChainState(SpringChain chain) {
        this.chain = chain;
        this.size = chain.bones().size();
        this.angleX = new float[size];
        this.angleZ = new float[size];
        this.speedX = new float[size];
        this.speedZ = new float[size];
    }

    /**
     * The drive of one tick, in degrees.
     *
     * @param yawRate     body yaw change this tick, degrees (positive turns it to its right)
     * @param accelX      acceleration this tick in model space, blocks/tick² (+x = its right)
     * @param accelZ      the same along z (+z = its back)
     * @param leverX      where the chain hangs from, model space in blocks (its root bone's pivot)
     * @param leverZ      the same along z
     * @param parentRateX how fast the clip turns the bones it hangs from round x, degrees/tick
     * @param parentRateZ the same round z
     * @param parentGain  how far the cloth stays behind such a turn, degrees per degree/tick
     */
    static Swing drive(SpringChain chain, float yawRate, float accelX, float accelZ, float leverX, float leverZ,
                       float parentRateX, float parentRateZ, float parentGain) {
        // Turning moves the root sideways (ω × r); the cloth lags the other way. Speeding up leaves it behind.
        float x = chain.yawDrive() * yawRate * leverX + chain.accelDrive() * accelZ - parentGain * parentRateX;
        float z = chain.yawDrive() * yawRate * leverZ - chain.accelDrive() * accelX - parentGain * parentRateZ;
        return new Swing(x, z);
    }

    /** Adds the drive of the tick that starts at {@code tickTime} (one per tick, in order). */
    void push(double tickTime, Swing drive) {
        newest = (newest + 1) % HISTORY;
        driveX[newest] = drive.x();
        driveZ[newest] = drive.z();
        newestTime = tickTime;
        samples = Math.min(samples + 1, HISTORY);
    }

    /**
     * Springs every bone {@code dt} ticks on, up to {@code now}; {@code weightTarget} (0..1) fades the whole chain in or
     * out, from a controller bone in the clip.
     */
    void step(double now, float dt, float weightTarget) {
        if (dt <= 0.0F) {
            return;
        }
        weight += (Mth.clamp(weightTarget, 0.0F, 1.0F) - weight) * (1.0F - (float) Math.exp(-dt / WEIGHT_TICKS));
        int steps = Math.max(1, (int) Math.ceil(dt / MAX_STEP));
        float h = dt / steps;
        float keep = (float) Math.pow(1.0F - Mth.clamp(chain.damping(), 0.0F, 1.0F), h);
        for (int s = 1; s <= steps; s++) {
            double time = now - dt + h * s;
            for (int i = 0; i < size; i++) {
                double at = time - i * chain.lagPerBone();
                float gain = weight * (1.0F + TIP_GAIN * i);
                float targetX = sample(driveX, at) * gain;
                float targetZ = sample(driveZ, at) * gain;
                speedX[i] = (speedX[i] + chain.stiffness() * (targetX - angleX[i]) * h) * keep;
                speedZ[i] = (speedZ[i] + chain.stiffness() * (targetZ - angleZ[i]) * h) * keep;
                angleX[i] += speedX[i] * h;
                angleZ[i] += speedZ[i] * h;
            }
        }
    }

    /** What bone {@code i} adds to its clip pose round x, degrees: its own swing less the one of the bone above. */
    float relativeX(int i) {
        return relative(angleX, i);
    }

    float relativeZ(int i) {
        return relative(angleZ, i);
    }

    int size() {
        return size;
    }

    /** Hangs still again (after the warden was out of sight, or on a jump in time). */
    void reset() {
        Arrays.fill(angleX, 0.0F);
        Arrays.fill(angleZ, 0.0F);
        Arrays.fill(speedX, 0.0F);
        Arrays.fill(speedZ, 0.0F);
        newest = -1;
        samples = 0;
    }

    private float relative(float[] angles, int i) {
        float own = i == 0 ? angles[0] : angles[i] - angles[i - 1];
        return Mth.clamp(own, -chain.maxDeg(), chain.maxDeg()) * weight;
    }

    /**
     * The drive at {@code time}, linear between the tick samples: the newest one after it, nothing (rest) before the
     * oldest one it still has.
     */
    private float sample(float[] drive, double time) {
        double back = Math.max(0.0, newestTime - time);
        int whole = (int) back;
        float part = (float) (back - whole);
        return Mth.lerp(part, sampleBack(drive, whole), sampleBack(drive, whole + 1));
    }

    private float sampleBack(float[] drive, int ticksBack) {
        return ticksBack < samples ? drive[Math.floorMod(newest - ticksBack, HISTORY)] : 0.0F;
    }

    /** A swing round the model's x and z axes, degrees. */
    record Swing(float x, float z) {
        static final Swing NONE = new Swing(0.0F, 0.0F);
    }
}
