package nl.timtoys.corruptedadventure.dungeon.runtime;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class FlagLogicTest {
    private static final BoundingBox BOX = new BoundingBox(0, 0, 0, 0, 2, 2);

    private static MechanismSpec spec(String id, String type, List<String> opensWhen, boolean permanent, Map<String, String> args) {
        return new MechanismSpec(id, type, "hall", BOX, Direction.NORTH, opensWhen, permanent, args);
    }

    @Test
    void opensOnlyWhenEveryFlagIsOn() {
        MechanismSpec gate = spec("gate", "swap", List.of("lever.a", "zone.b"), false, Map.of());
        assertFalse(FlagLogic.wantsOpen(gate, Set.of("lever.a")::contains, Set.of()));
        assertTrue(FlagLogic.wantsOpen(gate, Set.of("lever.a", "zone.b")::contains, Set.of()));
    }

    @Test
    void withoutOpensWhenItFollowsItsOwnFlag() {
        MechanismSpec lever = spec("a", "lever", List.of(), true, Map.of());
        assertEquals("lever.a", FlagLogic.ownFlag(lever));
        assertFalse(FlagLogic.wantsOpen(lever, Set.<String>of()::contains, Set.of()));
        assertTrue(FlagLogic.wantsOpen(lever, Set.of("lever.a")::contains, Set.of()));
    }

    @Test
    void aPermanentMechanismOnceOpenNeverClosesAgain() {
        MechanismSpec shortcut = spec("shortcut", "swap", List.of("lever.a"), true, Map.of());
        MechanismSpec trap = spec("trap", "swap", List.of("lever.a"), false, Map.of());
        Set<String> opened = Set.of("shortcut", "trap");
        assertTrue(FlagLogic.wantsOpen(shortcut, Set.<String>of()::contains, opened));
        assertFalse(FlagLogic.wantsOpen(trap, Set.<String>of()::contains, opened), "only a permanent one stays open");
    }

    @Test
    void anArenaGateIsLeftToTheArenaUnlessItIsIdle() {
        MechanismSpec gate = spec("door", "swap", List.of("arena.won"), false, Map.of("arenaGate", "true"));
        Map<String, Boolean> applied = new HashMap<>();
        assertTrue(FlagLogic.changes(List.of(gate), Set.of("arena.won", "arena.fight")::contains, Set.of(), applied).isEmpty());
        List<FlagLogic.Change> idle = FlagLogic.changes(List.of(gate), Set.of("arena.won", "arena.idle")::contains, Set.of(), applied);
        assertEquals(List.of(new FlagLogic.Change(gate, true)), idle);
    }

    @Test
    void theSameFlagsTwiceChangeNothingTheSecondTime() {
        MechanismSpec gate = spec("gate", "swap", List.of("zone.b"), false, Map.of());
        MechanismSpec lever = spec("a", "lever", List.of(), true, Map.of());
        Set<String> flags = new HashSet<>(Set.of("zone.b"));
        Map<String, Boolean> applied = new HashMap<>();
        List<FlagLogic.Change> first = FlagLogic.changes(List.of(gate, lever), flags::contains, Set.of(), applied);
        assertEquals(List.of(new FlagLogic.Change(gate, true), new FlagLogic.Change(lever, false)), first,
                "never applied: everything once");
        first.forEach(change -> applied.put(change.spec().id(), change.open()));
        assertTrue(FlagLogic.changes(List.of(gate, lever), flags::contains, Set.of(), applied).isEmpty());
        flags.remove("zone.b");
        assertEquals(List.of(new FlagLogic.Change(gate, false)),
                FlagLogic.changes(List.of(gate, lever), flags::contains, Set.of(), applied));
    }
}
