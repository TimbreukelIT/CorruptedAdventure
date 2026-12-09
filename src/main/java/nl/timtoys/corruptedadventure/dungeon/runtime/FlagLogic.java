package nl.timtoys.corruptedadventure.dungeon.runtime;

import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/**
 * From flags to mechanism states. A mechanism is open while all its {@code opensWhen} flags are on, or, with none, while
 * its own flag ({@code <type>.<id>}: {@code lever.gate}, {@code zone.hall}) is on. A permanent one, once open, stays
 * open. An {@code arenaGate} is the arena's own gate: the runtime only touches it while the arena is idle (the arena
 * closes and restores it itself during and after a fight). Pure: the instance applies the changes.
 */
final class FlagLogic {
    static final String ARENA_FIGHT = "arena.fight";
    static final String ARENA_IDLE = "arena.idle";
    static final String ARENA_WON = "arena.won";
    static final String ARENA_PHASE = "arena.phase";

    record Change(MechanismSpec spec, boolean open) {
    }

    private FlagLogic() {
    }

    static String ownFlag(MechanismSpec spec) {
        return spec.type() + "." + spec.id();
    }

    static boolean wantsOpen(MechanismSpec spec, Predicate<String> flag, Set<String> opened) {
        if (spec.permanent() && opened.contains(spec.id())) {
            return true;
        }
        return spec.opensWhen().isEmpty() ? flag.test(ownFlag(spec)) : spec.opensWhen().stream().allMatch(flag);
    }

    /** Left alone now: an arena gate while the arena is not idle. */
    static boolean held(MechanismSpec spec, Predicate<String> flag) {
        return Boolean.parseBoolean(spec.args().get("arenaGate")) && !flag.test(ARENA_IDLE);
    }

    /**
     * The mechanisms whose wanted state differs from what was applied last ({@code applied}: id → open; missing = never
     * applied since loading, so applied now). Same flags twice gives no changes the second time.
     */
    static List<Change> changes(List<MechanismSpec> specs, Predicate<String> flag, Set<String> opened,
                                Map<String, Boolean> applied) {
        List<Change> changes = new ArrayList<>();
        for (MechanismSpec spec : specs) {
            if (held(spec, flag)) {
                continue;
            }
            boolean open = wantsOpen(spec, flag, opened);
            Boolean before = applied.get(spec.id());
            if (before == null || before != open) {
                changes.add(new Change(spec, open));
            }
        }
        return changes;
    }
}
