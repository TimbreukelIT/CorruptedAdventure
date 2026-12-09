package nl.timtoys.corruptedadventure.entity.warden.motion;

import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import org.jetbrains.annotations.Nullable;
import software.bernie.geckolib.animation.AnimationController;
import software.bernie.geckolib.animation.PlayState;
import software.bernie.geckolib.animation.RawAnimation;
import software.bernie.geckolib.animation.keyframe.event.data.KeyFrameData;

import java.util.Map;
import java.util.function.Function;

/**
 * The controller of a warden's clips (MOTION MB-8): its triggered clips start without a blend (0 ticks, so clip time is
 * server time) or with the short blend of an interrupter, it blends back to the predicate's clip, it stops a triggered
 * clip when the warden dies, its keyframe events go to {@link WardenFx}, and it keeps its own clock:
 * <ul>
 *     <li><b>catch-up:</b> a triggered clip starts at the ticks the server is already into it
 *     ({@link WardenClock#catchUp}), also when the warden was out of view and did not render;</li>
 *     <li><b>integrated speed:</b> time advances by {@code dt × speed}, so a changing speed (the walk) never jumps.</li>
 * </ul>
 * Only {@code adjustTick}, {@code tryTriggerAnimation} and the state handler are touched: {@code process} names client
 * classes and stays GeckoLib's. These are protected internals of GeckoLib 4.9.3 (pinned in {@code gradle.properties}).
 */
public class WardenBodyController<W extends SealWarden> extends AnimationController<W> {
    private final Map<String, Integer> interruptBlend;
    private int triggerTick = WardenClock.NO_TRIGGER;
    private int triggerBlend;
    private double phase;
    private double last = Double.NaN;

    /**
     * @param returnBlend    ticks of the blend back to the predicate's clip after a triggered one
     * @param predicate      the clip to play when nothing is triggered; null stops the controller
     * @param deathClip      the triggered or predicate clip of dying, which a death does not stop; null for none
     * @param interruptBlend blend in front of the named triggered clips (stagger, phase changes, death); the rest get 0
     */
    public WardenBodyController(W warden, String name, int returnBlend, Function<W, RawAnimation> predicate,
                                @Nullable RawAnimation deathClip, Map<String, Integer> interruptBlend) {
        super(warden, name, returnBlend, handler(returnBlend, predicate, deathClip));
        this.interruptBlend = Map.copyOf(interruptBlend);
        receiveTriggeredAnimations();
        WardenControllers.routeEvents(this);
    }

    /**
     * Wraps the predicate: while a triggered clip plays it keeps playing (a dead warden stops it, unless it is the death
     * clip); else the blend back is set and the predicate chooses. GeckoLib calls the handler again right after a STOP of
     * a triggered clip, and then no clip is triggered any more.
     */
    private static <W extends SealWarden> AnimationStateHandler<W> handler(int returnBlend,
            Function<W, RawAnimation> predicate, @Nullable RawAnimation deathClip) {
        return state -> {
            AnimationController<W> controller = state.getController();
            W warden = state.getAnimatable();
            RawAnimation triggered = controller.getTriggeredAnimation();
            if (triggered != null) {
                return warden.isDeadOrDying() && triggered != deathClip ? PlayState.STOP : PlayState.CONTINUE;
            }
            controller.transitionLength(returnBlend);
            RawAnimation clip = predicate.apply(warden);
            return clip == null ? PlayState.STOP : state.setAndContinue(clip);
        };
    }

    /** Client: a trigger came in; it starts at once, even when the same clip still plays. */
    @Override
    public boolean tryTriggerAnimation(String name) {
        if (!triggerableAnimations.containsKey(name)) {
            return false;
        }
        triggerBlend = Math.max(0, interruptBlend.getOrDefault(name, 0));
        transitionLength(triggerBlend);
        triggerTick = animatable.tickCount;
        forceAnimationReset();
        return super.tryTriggerAnimation(name);
    }

    /**
     * GeckoLib resets the tick twice for a new clip: when its blend starts (state TRANSITIONING) and when the clip itself
     * starts (state RUNNING). Only the second may jump ahead, and only for the clip that was triggered.
     */
    @Override
    protected double adjustTick(double tick) {
        if (shouldResetTick) {
            if (getAnimationState() != State.STOPPED) {
                tickOffset = tick;
            }
            shouldResetTick = false;
            last = tick;
            phase = 0.0;
            if (getAnimationState() == State.RUNNING && triggeredAnimation != null
                    && currentRawAnimation == triggeredAnimation) {
                phase = WardenClock.catchUp(animatable.tickCount, triggerTick, triggerBlend);
                triggerTick = WardenClock.NO_TRIGGER;
            }
            return phase;
        }
        double dt = Double.isNaN(last) ? 0.0 : Math.max(0.0, tick - last);
        last = tick;
        phase += dt * animationSpeedModifier.apply(animatable);
        return phase;
    }

    /** Whether a keyframe event is a leftover of a catch-up jump, which is not played. */
    static boolean isStale(KeyFrameData data, double clipTick) {
        return WardenClock.isStale(data.getStartTick(), clipTick);
    }

    /** For a test or a debug overlay: the clip time this controller last returned. */
    public double clipTime() {
        return phase;
    }
}
