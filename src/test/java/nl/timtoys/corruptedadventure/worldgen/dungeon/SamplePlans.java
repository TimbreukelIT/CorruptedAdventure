package nl.timtoys.corruptedadventure.worldgen.dungeon;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.module.Module;
import nl.timtoys.corruptedadventure.dungeon.module.ModuleContext;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.Element;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.temple.WardenSite;

import java.util.List;
import java.util.Map;

/**
 * A small dungeon plan of every kind of shape for the D3 tests (D1's sample blueprint is not on this branch): a hall,
 * a round shaft, a climbing tunnel, a union, an entry that meets the surface and one far-off cell.
 */
final class SamplePlans {
    static final BlockPos ORIGIN = new BlockPos(1000, 70, -2000);
    static final Element HALL = underground("hall", new Shape.Box(new BoundingBox(-15, -20, -11, 15, -13, 11)),
            new BoundingBox(-16, -21, -12, 16, -12, 12));
    static final Element SHAFT = underground("shaft", new Shape.Cylinder(0, 21, 8.5, -35, -25), null);
    static final Element TUNNEL = underground("tunnel",
            new Shape.Prism(new BlockPos(-10, -20, 12), Direction.SOUTH, 20, 3, 4, 12), null);
    static final Element CROSS = underground("cross", new Shape.Union(List.of(
            new Shape.Box(new BoundingBox(20, -20, -2, 30, -16, 2)),
            new Shape.Box(new BoundingBox(23, -20, -6, 27, -16, 6)))), null);
    static final Element ENTRY = new Element("entry", "entry", new Shape.Box(new BoundingBox(-2, -2, 40, 2, 5, 50)),
            new Bounds(new BoundingBox(-2, -2, 40, 2, 5, 50)), 0, true);
    /** Alone, far from the rest: its margin is the only one round it. */
    static final Element CELL = underground("cell", new Shape.Box(new BoundingBox(60, -30, 60, 64, -26, 64)), null);
    static final List<Element> ELEMENTS = List.of(HALL, SHAFT, TUNNEL, CROSS, ENTRY, CELL);

    private SamplePlans() {
    }

    static DungeonPlan plan(Direction facing) {
        return new DungeonPlan(1, WardenKind.VEIL, new WardenSite(ORIGIN, facing),
                new BoundingBox(-70, -40, -70, 70, 10, 70), ELEMENTS, List.of(), List.of(), List.of(), List.of(),
                List.of(), List.of(), List.of(), Map.of());
    }

    private static Element underground(String id, Shape shape, BoundingBox module) {
        return new Element(id, id, shape, new Bounds(module != null ? module : shape.bounds()), 0, false);
    }

    /** A module that only has its bounds. */
    record Bounds(BoundingBox bounds) implements Module {
        @Override
        public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
        }
    }
}
