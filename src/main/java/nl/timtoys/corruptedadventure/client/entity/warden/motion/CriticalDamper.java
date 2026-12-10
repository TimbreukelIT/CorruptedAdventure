package nl.timtoys.corruptedadventure.client.entity.warden.motion;

/**
 * One value that follows its target critically damped: it gets there as fast as it can without overshooting (the
 * head tracking, MOTION MB-9). The step is the exact solution for any {@code dt}, so a low frame rate or a long frame
 * gives the same path as many short ones.
 */
final class CriticalDamper {
    /** Rate in 1/tick; the value is within 5 % of a new target after about 4.7 / omega ticks. */
    private final float omega;
    private float value;
    private float velocity;

    CriticalDamper(float omega) {
        this.omega = omega;
    }

    /** Moves {@code dt} ticks toward {@code target} and returns the new value. */
    float step(float target, float dt) {
        if (dt <= 0.0F) {
            return value;
        }
        float offset = value - target;
        float decay = (float) Math.exp(-omega * dt);
        float drive = (velocity + omega * offset) * dt;
        velocity = (velocity - omega * drive) * decay;
        value = target + (offset + drive) * decay;
        return value;
    }

    float value() {
        return value;
    }

    void reset(float to) {
        value = to;
        velocity = 0.0F;
    }
}
