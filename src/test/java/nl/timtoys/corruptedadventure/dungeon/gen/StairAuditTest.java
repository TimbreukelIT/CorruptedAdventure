package nl.timtoys.corruptedadventure.dungeon.gen;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.SamplePlans;
import nl.timtoys.corruptedadventure.dungeon.dev.DevPlans;
import nl.timtoys.corruptedadventure.dungeon.module.FrameSink;
import nl.timtoys.corruptedadventure.dungeon.module.Module;
import nl.timtoys.corruptedadventure.dungeon.module.ModuleContext;
import nl.timtoys.corruptedadventure.dungeon.module.Transform;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.Element;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class StairAuditTest {
    @Test
    void theSampleAndTheShowcaseKeepEveryStep() {
        assertEquals(List.of(), StairAudit.problems(SamplePlans.sample()));
        assertEquals(List.of(), StairAudit.problems(DevPlans.stairs()));
    }

    @Test
    void findsACutStepALowOneAJumpAndATurnedOne() {
        BoundingBox room = new BoundingBox(0, 0, 0, 12, 6, 4);
        Module flights = new Module() {
            @Override
            public BoundingBox bounds() {
                return room;
            }

            @Override
            public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
                FrameSink s = new FrameSink(sink, Transform.IDENTITY, ctx);
                s.fill(0, 0, 0, 12, 0, 4, Voxel.of(Role.FLOOR), 0);
                // One column early: the step up out of it is a full block.
                s.put(1, 1, 1, Role.STAIR, Form.STAIR, Direction.EAST);
                s.fill(2, 1, 1, 2, 2, 1, Voxel.of(Role.FLOOR), 0);
                // Under a beam.
                s.put(5, 1, 1, Role.STAIR, Form.STAIR, Direction.EAST);
                s.put(5, 3, 1, Role.CEILING);
                // A beam over the floor before it: no room to step up.
                s.put(3, 1, 3, Role.STAIR, Form.STAIR, Direction.EAST);
                s.put(2, 3, 3, Role.CEILING);
                // Where the other element walls up.
                s.put(8, 1, 2, Role.STAIR, Form.STAIR, Direction.EAST);
                // Where the other element faces it back.
                s.put(11, 1, 2, Role.STAIR, Form.STAIR, Direction.EAST);
            }
        };
        Module other = new Module() {
            @Override
            public BoundingBox bounds() {
                return room;
            }

            @Override
            public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
                FrameSink s = new FrameSink(sink, Transform.IDENTITY, ctx);
                s.put(8, 1, 2, Role.WALL);
                s.put(11, 1, 2, Role.STAIR, Form.STAIR, Direction.WEST);
            }
        };
        DungeonPlan base = DevPlans.stairs();
        List<Element> elements = List.of(
                new Element("flights", "stairs", new Shape.Box(room), flights, 10, false),
                new Element("other", "stairs", new Shape.Box(new BoundingBox(8, 1, 2, 11, 1, 2)), other, 20, false));
        DungeonPlan plan = new DungeonPlan(base.version(), base.kind(), base.site(), room.inflatedBy(2), elements,
                List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), List.of(), Map.of());

        Set<String> found = StairAudit.audit(plan).stream()
                .filter(f -> f.element().equals("flights"))
                .map(f -> f.kind() + " " + f.local().getX() + " " + f.local().getZ())
                .collect(Collectors.toSet());
        assertEquals(Set.of("JUMP 1 1", "LOW 5 1", "LOW 3 3", "CUT 8 2", "TURNED 11 2"), found);
    }
}
