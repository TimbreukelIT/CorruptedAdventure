package nl.timtoys.corruptedadventure.client.entity.warden.fx;

import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;

import java.util.ArrayList;
import java.util.List;

/**
 * The camera shake of the wardens' blows (MOTION MB-10, user choice Q7: subtle). A {@code shake} keyframe kicks one at
 * the warden; every viewer feels it on their own frame of the contact, weaker with distance and dying away, both
 * quadratically. At most {@link #MAX_DEGREES} in all and only within {@link #MAX_RADIUS} blocks; vanilla's "Screen
 * Effects" option scales it (0 = none). Separate from the ring 3 rumble ({@code client/weather/CameraShake}); merging the
 * two is on the backlog.
 */
public final class WardenShake {
    /** The most the camera turns, degrees, however many shakes overlap. */
    static final float MAX_DEGREES = 2.0F;
    /** No shake reaches further than this, blocks. */
    static final float MAX_RADIUS = 16.0F;
    /** Ticks a shake lasts. */
    static final int DURATION = 12;
    /** Shakes kept at once; a new one replaces the oldest. */
    private static final int MAX_SHAKES = 8;
    private static final float NO_SHAKE = 0.01F;

    private static final List<Shake> SHAKES = new ArrayList<>();

    private WardenShake() {
    }

    public static void register(IEventBus gameBus) {
        gameBus.addListener((ClientTickEvent.Post event) -> tick());
        gameBus.addListener(WardenShake::apply);
        gameBus.addListener((ClientPlayerNetworkEvent.LoggingOut event) -> SHAKES.clear());
    }

    /** Starts a shake of {@code degrees} at {@code origin}, felt up to {@code radius} blocks away (both capped). */
    public static void kick(Vec3 origin, float degrees, float radius) {
        float strength = Math.min(degrees, MAX_DEGREES);
        float reach = Math.min(radius, MAX_RADIUS);
        // Written this way round so a NaN from a clip ("shake:1:nan") is refused too.
        if (!(strength > 0.0F) || !(reach > 0.0F)) {
            return;
        }
        if (SHAKES.size() >= MAX_SHAKES) {
            SHAKES.removeFirst();
        }
        SHAKES.add(new Shake(origin, strength, reach));
    }

    /**
     * Degrees of one shake for a viewer {@code distance} blocks away, {@code age} ticks after the kick: full at the
     * source and at the kick, falling quadratically to 0 at {@code radius} and at {@link #DURATION}.
     */
    static float strength(float degrees, float radius, double distance, float age) {
        if (degrees <= 0.0F || radius <= 0.0F || distance >= radius || age >= DURATION || age < 0.0F) {
            return 0.0F;
        }
        float near = 1.0F - (float) (distance / radius);
        float left = 1.0F - age / DURATION;
        return Math.min(degrees, MAX_DEGREES) * near * near * left * left;
    }

    private static void tick() {
        for (Shake shake : SHAKES) {
            shake.age++;
        }
        SHAKES.removeIf(shake -> shake.age >= DURATION);
    }

    private static void apply(ViewportEvent.ComputeCameraAngles event) {
        if (SHAKES.isEmpty()) {
            return;
        }
        Vec3 eye = event.getCamera().getPosition();
        float partialTick = (float) event.getPartialTick();
        float total = 0.0F;
        for (Shake shake : SHAKES) {
            total += strength(shake.degrees, shake.radius, eye.distanceTo(shake.origin), shake.age + partialTick);
        }
        float amount = Math.min(total, MAX_DEGREES)
                * Minecraft.getInstance().options.screenEffectScale().get().floatValue();
        if (amount < NO_SHAKE) {
            return;
        }
        // Three sines that never line up: a heavy jolt, not a metronome.
        double time = event.getCamera().getEntity().tickCount + partialTick;
        event.setPitch(event.getPitch() + (float) Math.sin(time * 2.9) * amount);
        event.setYaw(event.getYaw() + (float) Math.sin(time * 2.1 + 1.7) * amount * 0.5F);
        event.setRoll(event.getRoll() + (float) Math.sin(time * 3.7 + 0.6) * amount * 0.6F);
    }

    private static final class Shake {
        private final Vec3 origin;
        private final float degrees;
        private final float radius;
        private int age;

        private Shake(Vec3 origin, float degrees, float radius) {
            this.origin = origin;
            this.degrees = degrees;
            this.radius = radius;
        }
    }
}
