package nl.timtoys.corruptedadventure.entity.warden.motion;

import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import org.jetbrains.annotations.Nullable;

/**
 * Where the keyframe events of the warden clips go (MOTION MB-10): camera shake, dust, step sounds, the contact marker.
 * Common code only ever names this interface; the server and the unit tests keep the no-op {@link #NONE}, the client sets
 * its implementation once during client setup. Events a catch-up jumped over never get here (see
 * {@link WardenClock#isStale}).
 */
public interface WardenFx {
    /** Does nothing: the server, tests, and the client before its setup. */
    WardenFx NONE = new WardenFx() {
        @Override
        public void instruction(SealWarden warden, WardenInstruction instruction) {
        }

        @Override
        public void sound(SealWarden warden, String soundId, float volume, float pitch) {
        }

        @Override
        public void particle(SealWarden warden, String effect, @Nullable String locator) {
        }
    };

    /** One token of a timeline keyframe, such as {@code shake:1.5:16}, {@code dust:3} or {@code contact}. */
    void instruction(SealWarden warden, WardenInstruction instruction);

    /** A sound keyframe ({@code id|volume|pitch} in the clip; volume and pitch 1 when left out). */
    void sound(SealWarden warden, String soundId, float volume, float pitch);

    /** A particle keyframe; {@code locator} is the bone or locator it starts from, null for the entity itself. */
    void particle(SealWarden warden, String effect, @Nullable String locator);

    /**
     * Ticks the warden's animation clock is held back now (an optional client hitstop, MOTION Q7); 0 means none. Only
     * the client implementation may return more, and only in recovery or idle.
     */
    default double clockOffset(SealWarden warden) {
        return 0.0;
    }

    /** The current implementation, {@link #NONE} unless the client set one. */
    static WardenFx get() {
        return Holder.current;
    }

    /** Client setup only. */
    static void set(WardenFx fx) {
        Holder.current = fx == null ? NONE : fx;
    }

    final class Holder {
        private static volatile WardenFx current = NONE;

        private Holder() {
        }
    }
}
