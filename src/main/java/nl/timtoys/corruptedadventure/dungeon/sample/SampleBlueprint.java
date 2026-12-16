package nl.timtoys.corruptedadventure.dungeon.sample;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.ChunkIndex;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.module.Corridor;
import nl.timtoys.corruptedadventure.dungeon.module.GateOpening;
import nl.timtoys.corruptedadventure.dungeon.module.Hall;
import nl.timtoys.corruptedadventure.dungeon.module.Module;
import nl.timtoys.corruptedadventure.dungeon.module.SpiralStair;
import nl.timtoys.corruptedadventure.dungeon.module.Stair;
import nl.timtoys.corruptedadventure.dungeon.module.Transform;
import nl.timtoys.corruptedadventure.dungeon.module.Vault;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonBlueprint;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonSite;
import nl.timtoys.corruptedadventure.dungeon.plan.Edge;
import nl.timtoys.corruptedadventure.dungeon.plan.EdgeKind;
import nl.timtoys.corruptedadventure.dungeon.plan.Element;
import nl.timtoys.corruptedadventure.dungeon.plan.Embedder;
import nl.timtoys.corruptedadventure.dungeon.plan.EncounterSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.HearthSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.MissionGraph;
import nl.timtoys.corruptedadventure.dungeon.plan.Node;
import nl.timtoys.corruptedadventure.dungeon.plan.NodeRole;
import nl.timtoys.corruptedadventure.dungeon.plan.PlanChecks;
import nl.timtoys.corruptedadventure.dungeon.plan.Port;
import nl.timtoys.corruptedadventure.dungeon.plan.RegionSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.SectionSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import nl.timtoys.corruptedadventure.dungeon.plan.SizeHint;
import nl.timtoys.corruptedadventure.dungeon.plan.TerrainProbe;
import nl.timtoys.corruptedadventure.dungeon.style.DungeonStyle;
import nl.timtoys.corruptedadventure.temple.TempleLayout;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The engine's test dungeon, for every stream to build and test against before a boundary has its own: a stair down
 * from the surface, an antechamber with a hearth, two passages into a vaulted hall (the second a shortcut that opens
 * from the hall), a winding stair round an open well, and a gate room behind a grille that opens when the hall's
 * fight is won. Hung beside a temple: at its "entry" port when it has one, otherwise in front of it, going sideways.
 * <p>
 * Frame: the entry's ground block at (0, 0, 0), the stair going down along +Z; all numbers below are in that frame.
 */
public final class SampleBlueprint implements DungeonBlueprint {
    public static final SampleBlueprint INSTANCE = new SampleBlueprint();
    public static final int VERSION = 1;

    private static final int TRIES = 16;
    private static final int COVER = 6;
    private static final int ROOM = 10;
    private static final int PASSAGE = 12;
    private static final int STAIRS = 14;
    private static final int GATE = 30;
    /** The entry stair's length; it goes down one block a step, to {@link #DEPTH}, and the antechamber starts at its foot. */
    private static final int RUN = 26;
    private static final int DEPTH = -(RUN - 2);
    private static final int BOTTOM = DEPTH - 15;
    /** Where the antechamber starts along the stair's line; the z of everything below is counted from it. */
    private static final int A = RUN;

    private static final MissionGraph GRAPH = new MissionGraph(List.of(
            new Node("entry", NodeRole.ENTRY, 0, new SizeHint(7, RUN, 6)),
            new Node("corridor", NodeRole.HEARTH, -1, new SizeHint(17, 11, 7)),
            new Node("hall", NodeRole.ENCOUNTER, -1, new SizeHint(17, 21, 12)),
            new Node("spiral", NodeRole.HUB, -1, new SizeHint(13, 13, 24)),
            new Node("gate", NodeRole.EXIT, -2, new SizeHint(11, 11, 7))), List.of(
            new Edge("entry", "corridor", EdgeKind.STAIR, null, false),
            new Edge("corridor", "hall", EdgeKind.CORRIDOR, null, false),
            new Edge("hall", "corridor", EdgeKind.DOOR, "lever.shortcut", true),
            new Edge("hall", "spiral", EdgeKind.DOOR, null, false),
            new Edge("spiral", "gate", EdgeKind.DOOR, "encounter.hall_guard.cleared", false)));

    private SampleBlueprint() {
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
    public DungeonStyle style() {
        return SampleStyle.get();
    }

    @Override
    public DungeonPlan embed(DungeonSite site, TerrainProbe terrain, long seed) {
        Port port = site.ports().get("entry");
        return Embedder.firstFit(seed, TRIES,
                i -> plan(site, frame(site, port, terrain, i)),
                plan -> fits(plan, terrain),
                () -> plan(site, frame(site, port, terrain, 0)));
    }

    /**
     * Try {@code i}: at the port itself, or in front of the temple, a little further out and to the side each try.
     */
    private static Transform frame(DungeonSite site, Port port, TerrainProbe terrain, int i) {
        BlockPos at;
        Direction forward;
        if (port != null) {
            forward = port.facing();
            at = port.local().relative(forward, i).below();
        } else {
            int front = 12;
            for (BoundingBox box : site.kind().temple().layout().protect()) {
                front = Math.max(front, box.maxZ() + 12);
            }
            front = Math.min(front, TempleLayout.MAX_REACH - 44);
            int x = 30 - 6 * (i % 4);
            int z = front + 4 * (i / 4);
            at = new BlockPos(x, terrain.surface(x, z) - 1, z);
            forward = Direction.WEST;
        }
        return new Transform(at, Transform.rotationOf(forward), false);
    }

    /** Dry, not too rough at the mouth, enough rock over every room, and nothing below the deep's lava. */
    private static boolean fits(DungeonPlan plan, TerrainProbe terrain) {
        BlockPos entry = plan.marks().get("node.entry");
        if (terrain.floor(entry.getX(), entry.getZ()) != terrain.surface(entry.getX(), entry.getZ())) {
            return false;
        }
        for (Element element : plan.elements()) {
            if (element.surface()) {
                continue;
            }
            BoundingBox box = element.extent();
            int[][] points = {{box.minX(), box.minZ()}, {box.maxX(), box.minZ()}, {box.minX(), box.maxZ()},
                    {box.maxX(), box.maxZ()}, {(box.minX() + box.maxX()) / 2, (box.minZ() + box.maxZ()) / 2}};
            for (int[] p : points) {
                if (terrain.floor(p[0], p[1]) - 1 < box.maxY() + COVER) {
                    return false;
                }
            }
        }
        return PlanChecks.problems(plan).isEmpty();
    }

    private static DungeonPlan plan(DungeonSite site, Transform frame) {
        Parts parts = new Parts(frame);
        // entry: the stair down from the surface, into the antechamber
        Stair stair = new Stair(parts.at(0, 0, 0, Direction.SOUTH), RUN, 3, DEPTH, 3);
        parts.add("entry_stair", "entry", stair.shape(), stair, STAIRS, true);
        parts.gate("entry_gate", "entry", 0, DEPTH, A - 1, Direction.SOUTH, 4, false);
        // corridor: the antechamber with the hearth, and the two passages to the hall
        Hall antechamber = new Hall(parts.at(0, DEPTH, A, Direction.SOUTH), 17, 11, 7, 6);
        parts.room("antechamber", "corridor", antechamber);
        parts.passage("main_passage", "corridor", -3, A + 11, 6);
        parts.gate("main_gate_a", "corridor", -3, DEPTH, A + 8, Direction.SOUTH, 4, false);
        parts.gate("main_gate_b", "corridor", -3, DEPTH, A + 16, Direction.SOUTH, 4, false);
        parts.passage("side_passage", "hall", 4, A + 11, 6);
        GateOpening shortcut = parts.gate("side_gate_a", "hall", 4, DEPTH, A + 8, Direction.SOUTH, 4, true);
        parts.gate("side_gate_b", "hall", 4, DEPTH, A + 16, Direction.SOUTH, 4, false);
        // hall: the vault with the fight and the shortcut's lever
        Vault hall = new Vault(parts.at(0, DEPTH, A + 17, Direction.SOUTH), 17, 21, 4, 6);
        parts.room("hall", "hall", hall);
        // spiral: of stair blocks round an open well, fifteen steps down to the east door
        SpiralStair spiral = new SpiralStair(parts.at(0, DEPTH, A + 44, Direction.SOUTH), 6, DEPTH - BOTTOM, 12, 0, 4,
                SpiralStair.Tread.STAIR, SpiralStair.Core.WELL, 5, 1);
        parts.add("spiral", "spiral", spiral.shape(), spiral, STAIRS, false);
        // Into a round stair a doorway ends in its wall: its inner frame on the steps would cut them.
        parts.gate("spiral_gate", "hall", 0, DEPTH, A + 35, Direction.SOUTH, 5, false);
        // gate: the passage east and the room behind the grille
        parts.gate("spiral_exit", "spiral", 5, BOTTOM, A + 44, Direction.EAST, 3, false);
        Corridor exit = new Corridor(parts.at(7, BOTTOM, A + 44, Direction.EAST), 8, 3, 3, 6, false);
        parts.add("exit_passage", "spiral", new Shape.Box(exit.bounds()), exit, PASSAGE, false);
        GateOpening grille = parts.gate("exit_gate", "gate", 14, BOTTOM, A + 44, Direction.EAST, 4, true);
        Hall chamber = new Hall(parts.at(15, BOTTOM, A + 44, Direction.EAST), 11, 11, 7, 6);
        parts.room("chamber", "gate", chamber);

        Map<String, BlockPos> marks = new HashMap<>();
        marks.put("node.entry", parts.pos(0, 1, 0));
        marks.put("node.corridor", parts.pos(0, DEPTH + 1, A + 5));
        marks.put("node.hall", parts.pos(0, DEPTH + 1, A + 27));
        marks.put("node.spiral", parts.pos(0, DEPTH + 1, A + 40));
        marks.put("node.gate", parts.pos(20, BOTTOM + 1, A + 44));
        marks.put("entry", marks.get("node.entry"));
        marks.put("exit", marks.get("node.gate"));

        BoundingBox hallInside = parts.box(-6, DEPTH + 1, A + 19, 6, DEPTH + 10, A + 35);
        List<MechanismSpec> mechanisms = List.of(
                new MechanismSpec("shortcut", "lever", "hall", parts.box(6, DEPTH + 2, A + 19, 6, DEPTH + 2, A + 19),
                        frame.apply(Direction.SOUTH), List.of(), true, Map.of()),
                new MechanismSpec("shortcut_door", "swap", "upper", shortcut.grille(), frame.apply(Direction.SOUTH),
                        List.of("lever.shortcut"), true, Map.of("closed", "minecraft:iron_bars", "open", "minecraft:air")),
                new MechanismSpec("hall", "zone", "hall", parts.box(-6, DEPTH + 1, A + 19, 6, DEPTH + 3, A + 21),
                        frame.apply(Direction.SOUTH), List.of(), true, Map.of()),
                new MechanismSpec("exit_gate", "swap", "depths", grille.grille(), frame.apply(Direction.EAST),
                        List.of("encounter.hall_guard.cleared"), true,
                        Map.of("closed", "minecraft:iron_bars", "open", "minecraft:air")));
        List<EncounterSpec> encounters = List.of(new EncounterSpec("hall_guard", "hall", hallInside,
                List.of(parts.pos(-4, DEPTH + 1, A + 30), parts.pos(4, DEPTH + 1, A + 30), parts.pos(0, DEPTH + 1, A + 33)),
                "sample", 1, null, false));
        BoundingBox depths = parts.box(-6, BOTTOM - 5, A + 38, 25, DEPTH + 5, A + 50);
        List<RegionSpec> regions = List.of(new RegionSpec("veil_mist", depths, "veil_mist", 0.6F, null));
        List<HearthSpec> hearths = List.of(new HearthSpec("antechamber", parts.pos(5, DEPTH + 1, A + 5),
                parts.pos(3, DEPTH + 1, A + 5), frame.apply(Direction.SOUTH).toYRot(),
                parts.box(-6, DEPTH + 1, A + 2, 6, DEPTH + 5, A + 8)));
        List<SectionSpec> sections = List.of(
                new SectionSpec("upper", List.of(parts.extent("entry_stair"), antechamber.bounds(),
                        parts.extent("main_passage"), parts.extent("side_passage")), List.of()),
                new SectionSpec("hall", List.of(hall.bounds()), List.of(hallInside)),
                new SectionSpec("depths", List.of(depths), List.of(grille.grille())));
        int pit = spiral.bottom();
        List<BoundingBox> catchVolumes = List.of(parts.box(-1, DEPTH + pit + 1, A + 43, 1, DEPTH + pit + 2, A + 45));
        return new DungeonPlan(VERSION, site.kind(), site.anchor(), parts.bounds(), parts.elements, sections,
                mechanisms, encounters, regions, hearths, parts.protect(), catchVolumes, marks);
    }

    /** Collects the elements in the frame. */
    private static final class Parts {
        private final Transform frame;
        private final List<Element> elements = new ArrayList<>();

        Parts(Transform frame) {
            this.frame = frame;
        }

        Transform at(int x, int y, int z, Direction forward) {
            return frame.then(Transform.at(new BlockPos(x, y, z), forward));
        }

        BlockPos pos(int x, int y, int z) {
            return frame.apply(x, y, z);
        }

        BoundingBox box(int x0, int y0, int z0, int x1, int y1, int z1) {
            return frame.apply(new BoundingBox(x0, y0, z0, x1, y1, z1));
        }

        void add(String id, String node, Shape shape, Module module, int priority, boolean surface) {
            elements.add(new Element(id, node, shape, module, priority, surface));
        }

        void room(String id, String node, Module room) {
            add(id, node, new Shape.Box(room.bounds()), room, ROOM, false);
        }

        void passage(String id, String node, int x, int z, int length) {
            Corridor corridor = new Corridor(at(x, DEPTH, z, Direction.SOUTH), length, 3, 3, 6, false);
            add(id, node, new Shape.Box(corridor.bounds()), corridor, PASSAGE, false);
        }

        GateOpening gate(String id, String node, int x, int y, int z, Direction forward, int depth, boolean closed) {
            GateOpening gate = new GateOpening(at(x, y, z, forward), 3, 3, depth, closed);
            add(id, node, gate.shape(), gate, GATE, false);
            return gate;
        }

        BoundingBox extent(String id) {
            return elements.stream().filter(e -> e.id().equals(id)).findFirst().orElseThrow().extent();
        }

        /** Every element and the room its changes need: the shell and margin, the blend round the mouth. */
        BoundingBox bounds() {
            BoundingBox bounds = null;
            for (Element element : elements) {
                BoundingBox reach = ChunkIndex.reach(element);
                if (element.surface()) {
                    reach = new BoundingBox(reach.minX(), reach.minY(), reach.minZ(), reach.maxX(),
                            reach.maxY() + ChunkIndex.BLEND_REACH, reach.maxZ());
                }
                bounds = bounds == null ? reach : union(bounds, reach);
            }
            return bounds;
        }

        private static BoundingBox union(BoundingBox a, BoundingBox b) {
            return new BoundingBox(Math.min(a.minX(), b.minX()), Math.min(a.minY(), b.minY()), Math.min(a.minZ(), b.minZ()),
                    Math.max(a.maxX(), b.maxX()), Math.max(a.maxY(), b.maxY()), Math.max(a.maxZ(), b.maxZ()));
        }

        /** What the elements build, with the shell round it. */
        List<BoundingBox> protect() {
            return elements.stream().map(e -> e.extent().inflatedBy(RoleBuffer.MARGIN - 1)).toList();
        }
    }
}
