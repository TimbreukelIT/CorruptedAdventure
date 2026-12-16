package nl.timtoys.corruptedadventure.dungeon.dev;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.dungeon.gen.RoleBuffer;
import nl.timtoys.corruptedadventure.dungeon.module.FrameSink;
import nl.timtoys.corruptedadventure.dungeon.module.Module;
import nl.timtoys.corruptedadventure.dungeon.module.ModuleContext;
import nl.timtoys.corruptedadventure.dungeon.module.SpiralStair;
import nl.timtoys.corruptedadventure.dungeon.module.Stair;
import nl.timtoys.corruptedadventure.dungeon.module.SwitchbackStair;
import nl.timtoys.corruptedadventure.dungeon.module.Transform;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonBlueprint;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonSite;
import nl.timtoys.corruptedadventure.dungeon.plan.Element;
import nl.timtoys.corruptedadventure.dungeon.plan.MechanismSpec;
import nl.timtoys.corruptedadventure.dungeon.plan.MissionGraph;
import nl.timtoys.corruptedadventure.dungeon.plan.Node;
import nl.timtoys.corruptedadventure.dungeon.plan.NodeRole;
import nl.timtoys.corruptedadventure.dungeon.plan.Shape;
import nl.timtoys.corruptedadventure.dungeon.plan.SizeHint;
import nl.timtoys.corruptedadventure.dungeon.plan.TerrainProbe;
import nl.timtoys.corruptedadventure.dungeon.style.DungeonStyle;
import nl.timtoys.corruptedadventure.dungeon.style.Role;
import nl.timtoys.corruptedadventure.dungeon.style.Voxel;
import nl.timtoys.corruptedadventure.dungeon.veil.BankStair;
import nl.timtoys.corruptedadventure.dungeon.veil.BonePit;
import nl.timtoys.corruptedadventure.dungeon.veil.Culvert;
import nl.timtoys.corruptedadventure.dungeon.veil.FontPlatforms;
import nl.timtoys.corruptedadventure.dungeon.veil.TowerClimb;
import nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonBlueprint;
import nl.timtoys.corruptedadventure.dungeon.veil.ViewArch;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Every kind of stair the dungeons build, side by side on landings, in the Veil's style: the engine's straight flight,
 * switchback and winding stairs (of stair blocks and of slabs), and the Onderkerk's own (tower climb, bank stair, arch ramp, culvert, dais step, pit
 * stair). Dev only ({@code /ca studio dungeon stairs}): to look at and photograph them without rock round them, and for
 * {@code StairAudit} on every module at once. Plan-local; the lowest landings at walking level 0.
 */
public final class StairShowcase implements DungeonBlueprint {
    public static final StairShowcase INSTANCE = new StairShowcase();
    private static final int PRIORITY = 14;
    /** Free over a landing (its rock carved, below the exhibits' priority). */
    private static final int ROOM = 5;
    private static final MissionGraph GRAPH = new MissionGraph(List.of(
            new Node("stairs", NodeRole.ENTRY, 0, new SizeHint(9, 9, 4)),
            new Node("top", NodeRole.EXIT, 1, new SizeHint(9, 9, 4))), List.of());

    private StairShowcase() {
    }

    @Override
    public int version() {
        return 1;
    }

    @Override
    public MissionGraph graph() {
        return GRAPH;
    }

    @Override
    public DungeonStyle style() {
        return VeilDungeonBlueprint.INSTANCE.style();
    }

    @Override
    public DungeonPlan embed(DungeonSite site, TerrainProbe terrain, long seed) {
        List<Element> elements = new ArrayList<>();
        Map<String, BlockPos> marks = new TreeMap<>();

        // Winding stairs, each down to a floor at walking level 0. Of stair blocks round an open well (the engine's
        // sample), 15 down; of slabs round a well (the tower's foot), 16 down; of slabs round a newel (the mist stair).
        SpiralStair stairs = new SpiralStair(Transform.at(new BlockPos(-8, 14, 8), Direction.SOUTH), 6, 15, 12, 0, 4,
                SpiralStair.Tread.STAIR, SpiralStair.Core.WELL, 1, 1);
        add(elements, "spiral_stairs", stairs.shape(), stairs);
        SpiralStair well = new SpiralStair(Transform.at(new BlockPos(8, 15, 8), Direction.SOUTH), 6, 16, 16, 0, 3,
                SpiralStair.Tread.SLAB, SpiralStair.Core.WELL, 1, 3);
        add(elements, "spiral_well", well.shape(), well);
        SpiralStair newel = new SpiralStair(Transform.at(new BlockPos(26, 14, 8), Direction.SOUTH), 5, 15, 17, 1, 4,
                SpiralStair.Tread.SLAB, SpiralStair.Core.NEWEL, 0, 2);
        add(elements, "spiral_newel", newel.shape(), newel);
        // The narrow climb round a one-block newel to a window landing.
        TowerClimb climb = new TowerClimb(new BlockPos(40, 0, 8), 13, 0, new BlockPos(38, 13, 8));
        add(elements, "tower_climb", climb.shape(), climb);
        plate(elements, "tower_climb_foot", 42, -1, 6, 45, -1, 10);
        // A straight flight between two landings.
        Stair flight = new Stair(Transform.at(new BlockPos(50, 0, 3), Direction.SOUTH), 12, 3, 8, 4);
        add(elements, "flight", flight.shape(), flight);
        plate(elements, "flight_foot", 48, 0, -1, 52, 0, 2);
        plate(elements, "flight_head", 48, 8, 15, 52, 8, 18);
        // Two flights and a landing.
        SwitchbackStair back = new SwitchbackStair(Transform.at(new BlockPos(62, 0, 3), Direction.SOUTH), 2, 6, 8, 4);
        add(elements, "switchback", new Shape.Box(back.bounds()), back);
        plate(elements, "switchback_foot", 58, 0, -1, 61, 0, 2);
        plate(elements, "switchback_head", 63, 8, -1, 66, 8, 2);
        // The bank stair: two up in every three, on a causeway of its own.
        int[] feet = new int[14];
        int[] ground = new int[14];
        for (int i = 0; i < feet.length; i++) {
            feet[i] = Math.min(7, 2 * i / 3);
            ground[i] = -1;
        }
        BankStair bank = new BankStair(92, 8, feet, ground);
        add(elements, "bank_stair", bank.shape(), bank);
        plate(elements, "bank_foot", 93, -1, 6, 96, -1, 10);
        // The arch's ramps over its ridge.
        ViewArch arch = new ViewArch(115, 8, 0);
        add(elements, "view_arch", arch.shape(), arch);
        plate(elements, "arch_land", arch.westFoot() - 2, -1, 1, arch.eastFoot() + 2, -1, 15);
        // The culvert: an open flight down out of a bed, through a portal, to a landing.
        Culvert culvert = new Culvert(142, 14, 9, 9, 4, 10, new BoundingBox(138, 1, 2, 146, 4, 4));
        add(elements, "culvert", culvert.shape(), culvert);
        plate(elements, "culvert_bed", 137, 9, 15, 147, 9, 18);
        // A dais of two with its step.
        FontPlatforms dais = new FontPlatforms(152, 8, -1, 2, List.of(new BlockPos(157, -1, 8)));
        add(elements, "dais", dais.shape(), dais);
        plate(elements, "dais_floor", 150, -1, 3, 161, -1, 13);
        // The pit's stair up to the floor it fell through.
        BoundingBox boneFloor = new BoundingBox(166, 0, 6, 171, 0, 10);
        BonePit pit = new BonePit(boneFloor, new BoundingBox(166, -3, 6, 171, -1, 10));
        add(elements, "bone_pit", pit.shape(), pit);
        // Its floor gives way (as in the ossuary): the steps under it are climbed once it is gone.
        List<MechanismSpec> mechanisms = List.of(new MechanismSpec("bone_floor", "crumble", "stairs", boneFloor, Direction.UP,
                List.of(), false, Map.of()));
        plate(elements, "bone_floor_round", 165, 0, 4, 176, 0, 12);

        marks.put("node.stairs", new BlockPos(50, 1, 0));
        marks.put("node.top", new BlockPos(50, 9, 16));
        marks.put("entry", marks.get("node.stairs"));
        BoundingBox bounds = null;
        for (Element element : elements) {
            BoundingBox extent = element.extent();
            bounds = bounds == null ? extent : BoundingBox.encapsulatingBoxes(List.of(bounds, extent)).orElseThrow();
        }
        return new DungeonPlan(version(), site.kind(), site.anchor(), bounds.inflatedBy(2), elements, List.of(), mechanisms,
                List.of(), List.of(), List.of(), List.of(), List.of(), marks);
    }

    private static void add(List<Element> elements, String id, Shape shape, Module module) {
        elements.add(new Element(id, "stairs", shape, module, PRIORITY, false));
    }

    /** A landing: a floor of one layer at {@code y}, free above it. */
    private static void plate(List<Element> elements, String id, int x0, int y, int z0, int x1, int y1, int z1) {
        Plate plate = new Plate(new BoundingBox(x0, y, z0, x1, y1, z1));
        BoundingBox room = new BoundingBox(x0, y, z0, x1, y1 + ROOM, z1);
        elements.add(new Element(id, "stairs", new Shape.Box(room), plate, PRIORITY - 4, false));
    }

    /** A floor plate, the landing at either end of an exhibit. */
    record Plate(BoundingBox box) implements Module {
        @Override
        public BoundingBox bounds() {
            return box;
        }

        @Override
        public void emit(RoleBuffer.Sink sink, ModuleContext ctx) {
            FrameSink s = new FrameSink(sink, Transform.IDENTITY, ctx);
            s.fill(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ(), Voxel.of(Role.FLOOR), 0);
        }
    }
}
