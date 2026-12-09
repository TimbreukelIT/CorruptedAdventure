package nl.timtoys.corruptedadventure.dungeon.dev;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.module.Module;
import nl.timtoys.corruptedadventure.dungeon.module.ModuleContext;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonBlueprint;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonSite;
import nl.timtoys.corruptedadventure.dungeon.plan.Edge;
import nl.timtoys.corruptedadventure.dungeon.plan.EdgeKind;
import nl.timtoys.corruptedadventure.dungeon.plan.Element;
import nl.timtoys.corruptedadventure.dungeon.plan.EncounterSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.HearthSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.MissionGraph;
import nl.timtoys.corruptedadventure.dungeon.plan.Node;
import nl.timtoys.corruptedadventure.dungeon.plan.NodeRole;
import nl.timtoys.corruptedadventure.dungeon.plan.RegionSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.SectionSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import nl.timtoys.corruptedadventure.dungeon.plan.SizeHint;
import nl.timtoys.corruptedadventure.dungeon.plan.TerrainProbe;
import nl.timtoys.corruptedadventure.dungeon.style.Form;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * A small fixed dungeon to draw while the engine core (D1) builds the real {@code SampleBlueprint}: entry, a stair
 * down, a corridor, a vaulted hall with a loop back, a spiral stair and a gate room, plus one of every spec the maps
 * draw. Ignores the terrain and the seed. {@link DevPlans} switches to D1's sample once it is merged (INT-E).
 */
final class StubSample implements DungeonBlueprint {
    static final StubSample INSTANCE = new StubSample();
    private static final int VERSION = 1;
    private static final int ROOM = 1;
    private static final int PASSAGE = 2;

    static final BoundingBox ENTRY = new BoundingBox(-4, 0, 2, 4, 5, 10);
    static final Shape.Prism STAIR = new Shape.Prism(new BlockPos(0, 0, 11), Direction.SOUTH, 14, 3, 4, -7);
    static final BoundingBox CORRIDOR = new BoundingBox(-1, -7, 25, 1, -4, 38);
    static final Shape LOOP = new Shape.Union(List.of(new Shape.Box(new BoundingBox(2, -7, 28, 12, -4, 30)),
            new Shape.Box(new BoundingBox(10, -7, 31, 12, -4, 44))));
    static final BoundingBox HALL = new BoundingBox(-9, -7, 39, 9, 4, 59);
    static final Shape SPIRAL = new Shape.Union(List.of(new Shape.Cylinder(0, 64, 3.5, -17, -3),
            new Shape.Box(new BoundingBox(-1, -7, 60, 1, -4, 60))));
    static final BoundingBox GATE_DOOR = new BoundingBox(-1, -17, 68, 1, -14, 68);
    static final BoundingBox GATE = new BoundingBox(-4, -17, 69, 4, -12, 79);

    private static final MissionGraph GRAPH = new MissionGraph(List.of(
            new Node("entry", NodeRole.ENTRY, 0, new SizeHint(9, 9, 6)),
            new Node("corridor", NodeRole.FORECOURT, -1, new SizeHint(3, 14, 4)),
            new Node("hall", NodeRole.HALL, -1, new SizeHint(19, 21, 12)),
            new Node("spiral", NodeRole.HUB, -1, new SizeHint(7, 7, 15)),
            new Node("gate", NodeRole.EXIT, -2, new SizeHint(9, 11, 6))), List.of(
            new Edge("entry", "corridor", EdgeKind.STAIR, null, false),
            new Edge("corridor", "hall", EdgeKind.CORRIDOR, null, false),
            new Edge("hall", "corridor", EdgeKind.CORRIDOR, null, true),
            new Edge("hall", "spiral", EdgeKind.DOOR, null, false),
            new Edge("spiral", "gate", EdgeKind.DOOR, "encounter.hall_guard.cleared", false)));

    private StubSample() {
    }

    @Override
    public int version() {
        return VERSION;
    }

    @Override
    public MissionGraph graph() {
        return GRAPH;
    }

    @Override
    public DungeonPlan embed(DungeonSite site, TerrainProbe terrain, long seed) {
        List<Element> elements = List.of(
                new Element("entry", "entry", new Shape.Box(ENTRY), new Outline(new Shape.Box(ENTRY), true), ROOM, false),
                new Element("entry_stair", "entry", STAIR, new Composite(List.of(new Outline(STAIR, false), new Steps(STAIR))),
                        PASSAGE, false),
                new Element("corridor", "corridor", new Shape.Box(CORRIDOR), new Outline(new Shape.Box(CORRIDOR), true), PASSAGE, false),
                new Element("loop", "hall", LOOP, new Outline(LOOP, false), PASSAGE, false),
                new Element("hall", "hall", new Shape.Box(HALL), new Composite(List.of(new Outline(new Shape.Box(HALL), true),
                        new Pillars(hallPillars(), HALL.minY(), HALL.maxY()))), ROOM, false),
                new Element("spiral", "spiral", SPIRAL, new Composite(List.of(new Outline(SPIRAL, false),
                        new Spiral(0, 64, -17, -7))), PASSAGE, false),
                new Element("gate_door", "spiral", new Shape.Box(GATE_DOOR), new Outline(new Shape.Box(GATE_DOOR), false),
                        PASSAGE, false),
                new Element("gate", "gate", new Shape.Box(GATE), new Outline(new Shape.Box(GATE), true), ROOM, false));
        BoundingBox all = elements.getFirst().shape().bounds();
        for (Element element : elements) {
            all = union(all, element.shape().bounds());
        }
        BoundingBox lowerZone = union(SPIRAL.bounds(), union(GATE_DOOR, GATE));
        BoundingBox hallFloor = new BoundingBox(HALL.minX(), HALL.minY(), HALL.minZ(), HALL.maxX(), HALL.minY() + 2, HALL.maxZ());
        return new DungeonPlan(VERSION, site.kind(), site.anchor(), all.inflatedBy(3), elements,
                List.of(new SectionSpec("upper", List.of(ENTRY, STAIR.bounds(), CORRIDOR, LOOP.bounds(), HALL), List.of(HALL)),
                        new SectionSpec("lower", List.of(lowerZone), List.of(GATE_DOOR))),
                List.of(new MechanismSpec("gate_swap", "swap", "lower", GATE_DOOR, Direction.SOUTH,
                                List.of("encounter.hall_guard.cleared"), false,
                                Map.of("closed", "minecraft:iron_bars", "open", "minecraft:air")),
                        new MechanismSpec("hall_zone", "zone", "upper", hallFloor, Direction.SOUTH, List.of(), false, Map.of())),
                List.of(new EncounterSpec("hall_guard", "upper", new BoundingBox(-5, -7, 45, 5, -4, 53),
                        List.of(new BlockPos(-4, -7, 55), new BlockPos(0, -7, 56), new BlockPos(4, -7, 55)), "sample", 1,
                        "encounter.hall_guard.cleared", false)),
                List.of(new RegionSpec("veil_mist", lowerZone, "veil_mist", 0.6F, null)),
                List.of(new HearthSpec("hall_hearth", new BlockPos(-7, -7, 41), new BlockPos(-6, -7, 42), 0.0F,
                        new BoundingBox(-9, -7, 39, -4, -4, 44))),
                List.of(all.inflatedBy(3)),
                List.of(new BoundingBox(-3, -17, 61, 3, -16, 67)),
                Map.of("node.entry", new BlockPos(0, 0, 6), "node.corridor", new BlockPos(0, -7, 30),
                        "node.hall", new BlockPos(0, -7, 48), "node.spiral", new BlockPos(0, -7, 61),
                        "node.gate", new BlockPos(0, -17, 74)));
    }

    private static List<BlockPos> hallPillars() {
        List<BlockPos> pillars = new ArrayList<>();
        for (int z = HALL.minZ() + 3; z <= HALL.maxZ() - 3; z += 6) {
            pillars.add(new BlockPos(HALL.minX() + 3, 0, z));
            pillars.add(new BlockPos(HALL.maxX() - 3, 0, z));
        }
        return pillars;
    }

    static BoundingBox union(BoundingBox a, BoundingBox b) {
        return new BoundingBox(Math.min(a.minX(), b.minX()), Math.min(a.minY(), b.minY()), Math.min(a.minZ(), b.minZ()),
                Math.max(a.maxX(), b.maxX()), Math.max(a.maxY(), b.maxY()), Math.max(a.maxZ(), b.maxZ()));
    }

    /** Every voxel of {@code box} that also lies in the area being drawn. */
    private interface Visit {
        void at(int x, int y, int z);
    }

    private static void each(BoundingBox box, BoundingBox area, Visit visit) {
        for (int y = Math.max(box.minY(), area.minY()); y <= Math.min(box.maxY(), area.maxY()); y++) {
            for (int z = Math.max(box.minZ(), area.minZ()); z <= Math.min(box.maxZ(), area.maxZ()); z++) {
                for (int x = Math.max(box.minX(), area.minX()); x <= Math.min(box.maxX(), area.maxX()); x++) {
                    visit.at(x, y, z);
                }
            }
        }
    }

    /**
     * Floor under, ceiling over and walls round a shape, only into untouched rock: another element's air (a doorway)
     * and what it built there stay.
     */
    record Outline(Shape shape, boolean lights) implements Module {
        @Override
        public BoundingBox bounds() {
            return shape.bounds().inflatedBy(1);
        }

        @Override
        public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
            each(bounds(), ctx.area(), (x, y, z) -> {
                if (shape.contains(x, y, z) || sink.get(x, y, z).role() != Role.KEEP) {
                    return;
                }
                Role role = null;
                if (shape.contains(x, y + 1, z)) {
                    role = Math.floorMod(x + z, 4) == 0 ? Role.FLOOR_ACCENT : Role.FLOOR;
                } else if (shape.contains(x, y - 1, z)) {
                    role = Role.CEILING;
                } else if (beside(x, y, z)) {
                    role = lights && Math.floorMod(x + z, 6) == 0 && Math.floorMod(y, 5) == 2 ? Role.LIGHT : Role.WALL;
                }
                if (role != null) {
                    sink.put(x, y, z, Voxel.of(role), ctx.priority());
                }
            });
        }

        private boolean beside(int x, int y, int z) {
            for (int dx = -1; dx <= 1; dx++) {
                for (int dz = -1; dz <= 1; dz++) {
                    if ((dx != 0 || dz != 0) && shape.contains(x + dx, y, z + dz)) {
                        return true;
                    }
                }
            }
            return false;
        }
    }

    /** A stair block where a sloped tunnel's floor steps, climbing back up the slope. */
    record Steps(Shape.Prism prism) implements Module {
        @Override
        public BoundingBox bounds() {
            return prism.bounds();
        }

        @Override
        public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
            Direction right = prism.along().getClockWise();
            int left = (prism.width() - 1) / 2;
            for (int i = 1; i < prism.length(); i++) {
                int step = prism.base(i) - prism.base(i - 1);
                if (step == 0) {
                    continue;
                }
                int section = step < 0 ? i : i - 1;
                Direction up = step < 0 ? prism.along().getOpposite() : prism.along();
                BlockPos middle = prism.start().relative(prism.along(), section);
                for (int a = -left; a <= prism.width() - 1 - left; a++) {
                    BlockPos at = middle.relative(right, a);
                    sink.put(at.getX(), prism.base(section), at.getZ(), Voxel.of(Role.STAIR, Form.STAIR, up), ctx.priority());
                }
            }
        }
    }

    /** Full height pillars standing in a room, at the given x and z. */
    record Pillars(List<BlockPos> columns, int minY, int maxY) implements Module {
        @Override
        public BoundingBox bounds() {
            BoundingBox box = new BoundingBox(columns.getFirst().getX(), minY, columns.getFirst().getZ(),
                    columns.getFirst().getX(), maxY, columns.getFirst().getZ());
            for (BlockPos column : columns) {
                box = union(box, new BoundingBox(column.getX(), minY, column.getZ(), column.getX(), maxY, column.getZ()));
            }
            return box;
        }

        @Override
        public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
            for (BlockPos column : columns) {
                each(new BoundingBox(column.getX(), minY, column.getZ(), column.getX(), maxY, column.getZ()), ctx.area(),
                        (x, y, z) -> sink.put(x, y, z, Voxel.of(Role.PILLAR, Form.FULL, Direction.UP), ctx.priority() + 1));
            }
        }
    }

    /** A newel round (cx, cz) and one ring of stair blocks per block of descent, eight to a turn. */
    record Spiral(int centreX, int centreZ, int bottomY, int topY) implements Module {
        @Override
        public BoundingBox bounds() {
            return new BoundingBox(centreX - 3, bottomY, centreZ - 3, centreX + 3, topY, centreZ + 3);
        }

        @Override
        public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
            each(new BoundingBox(centreX, bottomY, centreZ, centreX, topY + 4, centreZ), ctx.area(),
                    (x, y, z) -> sink.put(x, y, z, Voxel.of(Role.PILLAR, Form.FULL, Direction.UP), ctx.priority()));
            each(bounds(), ctx.area(), (x, y, z) -> {
                int dx = x - centreX;
                int dz = z - centreZ;
                if (dx == 0 && dz == 0 || dx * dx + dz * dz > 12) {
                    return;
                }
                int octant = Math.floorMod((int) Math.round(Math.atan2(dz, dx) / (Math.PI / 4)), 8);
                // Step k stands at topY - 1 - k, one octant further clockwise (seen from above) per block down; it
                // climbs back against the turn.
                if (Math.floorMod(topY - 1 - y, 8) == octant && y < topY) {
                    Direction up = Direction.getNearest(dz, 0, -dx);
                    sink.put(x, y, z, Voxel.of(Role.STAIR, Form.STAIR, up), ctx.priority());
                }
            });
        }
    }

    /** Several modules as one element. */
    record Composite(List<Module> parts) implements Module {
        @Override
        public BoundingBox bounds() {
            BoundingBox box = parts.getFirst().bounds();
            for (Module part : parts) {
                box = union(box, part.bounds());
            }
            return box;
        }

        @Override
        public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
            for (Module part : parts) {
                part.emit(sink, ctx);
            }
        }
    }
}
