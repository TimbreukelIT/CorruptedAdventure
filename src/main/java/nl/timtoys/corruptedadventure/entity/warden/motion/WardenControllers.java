package nl.timtoys.corruptedadventure.entity.warden.motion;

import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.RawAnimation;

import java.util.Map;
import java.util.function.Function;

/**
 * The controller layout of a warden (MOTION MB-8):
 * <ul>
 *     <li><b>body</b> ({@link #BODY}, registered last, so it wins on its bones): the predicate's clips (statue, awaken,
 *     stance, idle, walk, turn, death) and every triggered clip (attacks, phase clips, stagger);</li>
 *     <li><b>overlays</b> (registered before body): only bones body never keys, such as a hatch or a heart guard;</li>
 *     <li>head tracking and springs are the client's, on top (MB-9, MB-11).</li>
 * </ul>
 * Triggered clips start with a blend of 0 ticks, interrupters ({@code interruptBlend}) with their own, usually 4.
 * Every controller made here sends its keyframe events to {@link WardenFx}.
 */
public final class WardenControllers {
    public static final String BODY = "body";
    /** The clip name of dying; a death does not stop it. */
    public static final String DEATH = "death";
    /** The usual blend in front of an interrupter (stagger, phase change, death). */
    public static final int INTERRUPT_BLEND = 4;

    private WardenControllers() {
    }

    /**
     * The body controller. {@code clips} are its triggerable clips by trigger name; the one named {@link #DEATH}, if any,
     * is the clip a death leaves playing.
     */
    public static <W extends SealWarden> WardenBodyController<W> body(W warden, int returnBlend,
            Function<W, RawAnimation> predicate, Map<String, RawAnimation> clips, Map<String, Integer> interruptBlend) {
        WardenBodyController<W> controller = new WardenBodyController<>(warden, BODY, returnBlend, predicate,
                clips.get(DEATH), interruptBlend);
        clips.forEach(controller::triggerableAnim);
        return controller;
    }

    /**
     * A controller of triggered clips only, on top of a separate base controller (the layout before the M streams): it
     * stops when no clip is triggered, and a death stops any clip it plays except {@code deathClip}. Same clock and
     * blends as {@link #body}.
     */
    public static <W extends SealWarden> WardenBodyController<W> action(W warden, String name,
            Map<String, RawAnimation> clips, Map<String, Integer> interruptBlend, @Nullable String deathClip) {
        WardenBodyController<W> controller = new WardenBodyController<>(warden, name, 0, w -> null,
                deathClip == null ? null : clips.get(deathClip), interruptBlend);
        clips.forEach(controller::triggerableAnim);
        return controller;
    }

    /** An overlay controller with its own blend; register it before the body. */
    public static <W extends SealWarden> AnimationController<W> overlay(W warden, String name, int blend,
            AnimationController.AnimationStateHandler<W> handler) {
        return routeEvents(new AnimationController<>(warden, name, blend, handler));
    }

    /** Sends the sound, particle and instruction keyframes of {@code controller} to {@link WardenFx}. */
    public static <W extends SealWarden, C extends AnimationController<W>> C routeEvents(C controller) {
        controller.setSoundKeyframeHandler(event -> {
            if (WardenBodyController.isStale(event.getKeyframeData(), event.getAnimationTick())) {
                return;
            }
            String[] parts = event.getKeyframeData().getSound().split("\\|");
            WardenFx.get().sound(event.getAnimatable(), parts[0].strip(), number(parts, 1), number(parts, 2));
        });
        controller.setParticleKeyframeHandler(event -> {
            if (WardenBodyController.isStale(event.getKeyframeData(), event.getAnimationTick())) {
                return;
            }
            String locator = event.getKeyframeData().getLocator();
            WardenFx.get().particle(event.getAnimatable(), event.getKeyframeData().getEffect(),
                    locator == null || locator.isBlank() ? null : locator);
        });
        controller.setCustomInstructionKeyframeHandler(event -> {
            if (WardenBodyController.isStale(event.getKeyframeData(), event.getAnimationTick())) {
                return;
            }
            WardenFx fx = WardenFx.get();
            for (WardenInstruction instruction : WardenInstruction.parseAll(event.getKeyframeData().getInstructions())) {
                fx.instruction(event.getAnimatable(), instruction);
            }
        });
        return controller;
    }

    private static float number(String[] parts, int index) {
        if (index >= parts.length) {
            return 1.0F;
        }
        try {
            return Float.parseFloat(parts[index].strip());
        } catch (NumberFormatException e) {
            return 1.0F;
        }
    }
}
