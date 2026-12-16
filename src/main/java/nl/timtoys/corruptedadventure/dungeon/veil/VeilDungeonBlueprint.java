package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.properties.AttachFace;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.block.dungeon.DungeonLootTables;
import nl.timtoys.corruptedadventure.dungeon.gen.ChunkIndex;
import nl.timtoys.corruptedadventure.dungeon.module.Corridor;
import nl.timtoys.corruptedadventure.dungeon.module.GateOpening;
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
import nl.timtoys.corruptedadventure.dungeon.style.DungeonStyle;
import nl.timtoys.corruptedadventure.registry.ModDungeonBlocks;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeonLayout.*;

/**
 * De Onderkerk, the dungeon of boundary 1-2 under the Veil Cloister (D5, concept A of 31-concepten-grens-1-2.md): from
 * the gully down a culvert into a pillared crypt under the courtyard, its lamps opening the chapter house where the
 * Lanternbearer waits, its mist gate then letting the way down to the mist font, up the tower's foot to the gatehouse
 * with the hearth and the portcullis lever, through the inner gate into the arena, and after the fight out through the
 * Veil Gate up the bank to ring 2. Everything under and in the cloister has fixed measures ({@link VeilDungeonLayout});
 * only the bank stair follows the land.
 */
public final class VeilDungeonBlueprint implements DungeonBlueprint {
    public static final VeilDungeonBlueprint INSTANCE = new VeilDungeonBlueprint();
    public static final int VERSION = 1;
    /** The lamp of the culvert's lesson; outside the lamp flags and the fog values of {@link VeilDungeonSystem}. */
    public static final String CULVERT_LAMP_MARK = "culvert.lamp";

    private static final int ROOM = 10;
    private static final int PASSAGE = 12;
    private static final int STAIRS = 14;
    private static final int TOWER = 16;
    private static final int GATE = 30;
    private static final int DETAIL = 40;
    /** How high the plume's column stands over the culvert's mouth (the client draws it, D6). */
    private static final int PLUME = 32;
    /** Below everything: the temple's rooms beside the parts in it stay as they are (no shell in them). */
    private static final int SHIELD = 1;

    /** The temple's air next to the parts in it: the gate passage and the gallery inside the three gates. */
    private static final List<BoundingBox> SHIELDED = List.of(
            new BoundingBox(-8, 0, 17, 8, 8, 32),
            new BoundingBox(VEIL_GATE.minX() + 1, -1, -6, VEIL_GATE.minX() + 6, 16, 6),
            new BoundingBox(-4, 0, BACK_GATE.minZ() + 1, 4, 8, BACK_GATE.minZ() + 3));

    public static final String KAPITTEL_OPEN = "kapittel.open";
    public static final String MINIBOSS_DEAD = "miniboss.lanternbearer.dead";
    public static final String LEVER_FLAG = "lever.poorthuis";

    private static final MissionGraph GRAPH = new MissionGraph(List.of(
            new Node("geul", NodeRole.ENTRY, 0, new SizeHint(13, 40, 14)),
            new Node("voorpoort", NodeRole.VISTA, 0, new SizeHint(9, 5, 6)),
            new Node("duiker", NodeRole.ENCOUNTER, -1, new SizeHint(9, 30, 6)),
            new Node("onderkerk", NodeRole.HUB, -1, new SizeHint(31, 23, 9)),
            new Node("knekelhuis", NodeRole.SIDE, -1, new SizeHint(9, 21, 8)),
            new Node("kapittel", NodeRole.ENCOUNTER, -1, new SizeHint(14, 14, 10)),
            new Node("bron", NodeRole.PUZZLE, -2, new SizeHint(17, 17, 10)),
            new Node("torenvoet", NodeRole.HALL, -1, new SizeHint(11, 11, 34)),
            new Node("poorthuis", NodeRole.HEARTH, 0, new SizeHint(7, 4, 5)),
            new Node("arena", NodeRole.ARENA, 0, new SizeHint(39, 39, 12)),
            new Node("uitgang", NodeRole.EXIT, 0, new SizeHint(5, 30, 16))), List.of(
            new Edge("geul", "voorpoort", EdgeKind.CORRIDOR, null, false),
            new Edge("geul", "duiker", EdgeKind.STAIR, null, false),
            new Edge("duiker", "onderkerk", EdgeKind.STAIR, null, false),
            new Edge("onderkerk", "knekelhuis", EdgeKind.CORRIDOR, null, false),
            new Edge("onderkerk", "kapittel", EdgeKind.DOOR, KAPITTEL_OPEN, false),
            new Edge("onderkerk", "bron", EdgeKind.STAIR, MINIBOSS_DEAD, false),
            new Edge("bron", "torenvoet", EdgeKind.STAIR, null, false),
            new Edge("torenvoet", "poorthuis", EdgeKind.STAIR, null, false),
            new Edge("poorthuis", "geul", EdgeKind.DOOR, LEVER_FLAG, true),
            new Edge("poorthuis", "arena", EdgeKind.DOOR, null, false),
            new Edge("arena", "uitgang", EdgeKind.DOOR, "arena.won", false)));

    private VeilDungeonBlueprint() {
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
        return VeilDungeonStyle.get();
    }

    @Override
    public DungeonPlan embed(DungeonSite site, TerrainProbe terrain, long seed) {
        Parts parts = new Parts();
        Culvert culvert = VeilDungeonEmbed.culvert(terrain);
        culvert(parts, culvert);
        crypt(parts);
        chapter(parts);
        ossuary(parts);
        font(parts);
        gatehouse(parts);
        BankStair bank = VeilDungeonEmbed.bankStair(terrain);
        ViewArch arch = VeilDungeonEmbed.viewArch(terrain, bank, seed);
        exit(parts, bank, arch);
        TempleShield shield = new TempleShield(SHIELDED);
        parts.add("temple_shield", "arena", shield.shape(), shield, SHIELD, false);

        Map<String, BlockPos> marks = new HashMap<>();
        // On the culvert's step in the gully: the top one, or the one at the bed's level below the riser it takes.
        int mouthZ = Math.min(MOUTH_Z, culvert.mouthZ());
        BlockPos mouth = new BlockPos(MOUTH_X, culvert.step(mouthZ) + 1, mouthZ);
        marks.put("node.geul", mouth);
        marks.put("node.voorpoort", new BlockPos(0, 0, PORTCULLIS_Z + 2));
        marks.put("node.duiker", new BlockPos(-5, LANDING.minY(), 33));
        marks.put("node.onderkerk", new BlockPos(0, LOWER, 7));
        marks.put("node.knekelhuis", new BlockPos(OSSUARY_AT.getX(), LOWER, 5));
        marks.put("node.kapittel", new BlockPos(30, LOWER, -8));
        marks.put("node.bron", new BlockPos(FONT_X + 7, FONT_FLOOR + 1, FONT_Z));
        marks.put("node.torenvoet", TOWER_NICHE);
        marks.put("node.poorthuis", new BlockPos(0, 0, 25));
        marks.put("node.arena", new BlockPos(0, 0, 8));
        marks.put("node.uitgang", new BlockPos(arch.x(), arch.top(), arch.z()));
        marks.put("entry", marks.get("node.geul"));
        marks.put("exit", new BlockPos(arch.westFoot(), arch.base(), arch.z()));
        marks.put("bank.top", new BlockPos(bank.x(bank.length() - 1), bank.top(), bank.z()));
        marks.put("glimpse", new TowerClimb(CLIMB_NEWEL, CLIMB_STEPS, 0, TOWER_WINDOW).landing());
        for (int i = 0; i < CRYPT_LAMPS.size(); i++) {
            marks.put("lamp.crypt_" + i, CRYPT_LAMPS.get(i));
        }
        for (int i = 0; i < CHAPTER_LAMPS.size(); i++) {
            marks.put("lamp.chapter_" + i, CHAPTER_LAMPS.get(i));
        }
        marks.put("lamp.middle", MIDDLE_LAMP);
        // Not a "lamp." mark: the tower foot's mist box reaches over this wall, and that mist must not thin with this lamp.
        marks.put(CULVERT_LAMP_MARK, CULVERT_LAMP);
        marks.put("font", new BlockPos(FONT_X, FONT_FLOOR + 1, FONT_Z));
        marks.put("statue.tower", TOWER_NICHE);
        marks.put(VeilBell.MARK, BELL);

        List<RegionSpec> regions = regions(mouth);
        return new DungeonPlan(VERSION, site.kind(), site.anchor(), parts.bounds(regions), parts.elements, sections(bank),
                mechanisms(), encounters(), regions, hearths(), parts.protect(), List.of(), marks);
    }

    // ------------------------------------------------------------------ the parts

    private static void culvert(Parts parts, Culvert culvert) {
        parts.add("culvert", "duiker", culvert.shape(), culvert, PASSAGE, true);
        LampNiche niche = new LampNiche(CULVERT_LAMP);
        parts.add("culvert_lamp", "duiker", niche.shape(), niche, DETAIL, false);
        Stair flight = new Stair(Transform.at(new BlockPos(FLIGHT_X, flightStep(0), FLIGHT_TOP_Z), Direction.NORTH),
                FLIGHT_STEPS, 3, LOWER - LANDING.minY(), 4);
        parts.add("flight", "duiker", flight.shape(), flight, STAIRS, false);
        Peephole peephole = new Peephole(PEEPHOLE, 3, FONT_CEILING + 1);
        parts.add("peephole", "duiker", peephole.shape(), peephole, DETAIL, false);
        parts.gate("crypt_door", "duiker", FLIGHT_X, LOWER - 1, flightZ(FLIGHT_STEPS - 1) - 1, Direction.NORTH, 4, 4, false);
    }

    private static void crypt(Parts parts) {
        PillaredVault crypt = new PillaredVault(CRYPT, CRYPT_ROWS, CRYPT_COLUMNS, List.of(MIDDLE_PILLAR), CRYPT_SPRINGING,
                CRYPT_RISE, withMiddle(CRYPT_LAMPS));
        parts.add("crypt", "onderkerk", crypt.shape(), crypt, ROOM, false);
        // East to the chapter house, its door shut until two lamps burn at once.
        parts.gate("chapter_way", "onderkerk", CRYPT.maxX(), LOWER - 1, SIDE_DOOR_Z, Direction.EAST, 4, 4, false);
        parts.corridor("chapter_passage", "onderkerk", CRYPT.maxX() + 4, SIDE_DOOR_Z, Direction.EAST, 2);
        parts.gate("chapter_door", "onderkerk", CHAPTER.minX() - 3, LOWER - 1, SIDE_DOOR_Z, Direction.EAST, 4, 4, true);
        // West to the ossuary.
        parts.gate("ossuary_way", "onderkerk", CRYPT.minX(), LOWER - 1, SIDE_DOOR_Z, Direction.WEST, 4, 4, false);
        parts.corridor("ossuary_passage", "knekelhuis", CRYPT.minX() - 4, SIDE_DOOR_Z, Direction.WEST, 3);
        parts.gate("ossuary_door", "knekelhuis", CRYPT.minX() - 7, LOWER - 1, SIDE_DOOR_Z, Direction.WEST, 4, 4, false);
        // Down to the mist font: the mist gate in the +z wall, shut until the Lanternbearer has fallen.
        parts.gate("mist_gate", "onderkerk", MIST_GATE_X, LOWER - 1, CRYPT.maxZ(), Direction.SOUTH, 5, 4, true);
    }

    private static List<BlockPos> withMiddle(List<BlockPos> lamps) {
        List<BlockPos> all = new ArrayList<>(lamps);
        all.add(MIDDLE_LAMP);
        return all;
    }

    private static void chapter(Parts parts) {
        PillaredVault chapter = new PillaredVault(CHAPTER, CHAPTER_ROWS, CHAPTER_COLUMNS, List.of(), CHAPTER_SPRINGING,
                CHAPTER_RISE, CHAPTER_LAMPS);
        parts.add("chapter", "kapittel", chapter.shape(), chapter, ROOM, false);
    }

    private static void ossuary(Parts parts) {
        Vault ossuary = new Vault(Transform.at(OSSUARY_AT, Direction.SOUTH), OSSUARY_WIDTH, OSSUARY_LENGTH, 4, 6);
        parts.add("ossuary", "knekelhuis", new Shape.Box(ossuary.bounds()), ossuary, ROOM, false);
        BonePit pit = new BonePit(BONE_FLOOR, BONE_PIT);
        parts.add("bone_pit", "knekelhuis", pit.shape(), pit, DETAIL, false);
    }

    private static void font(Parts parts) {
        MistFont font = new MistFont(FONT_X, FONT_Z, FONT_RADIUS, FONT_FLOOR, FONT_CEILING, TOWER_RADIUS + 0.5);
        parts.add("font", "bron", font.shape(), font, ROOM, false);
        FontPlatforms platforms = new FontPlatforms(FONT_X, FONT_Z, FONT_FLOOR, PLATFORM_HEIGHT, FONT_PLATFORMS);
        parts.add("font_platforms", "bron", platforms.shape(), platforms, TOWER + 2, false);
        SpiralStair down = new SpiralStair(new Transform(MIST_STAIR, Rotation.NONE, false), 5, MIST_STAIR_RISE,
                MIST_STAIR_TURN, MIST_STAIR_FIRST, 4, SpiralStair.Tread.SLAB, SpiralStair.Core.NEWEL, 0, 2);
        parts.add("mist_stair", "bron", down.shape(), down, STAIRS, false);
        parts.gate("font_door", "bron", MIST_STAIR.getX() - 4, FONT_FLOOR, MIST_STAIR.getZ(), Direction.WEST, 6, 4, false);
        // Turned half round: its head's landing (the last three wedges before step 0) lies south-east under the gatehouse.
        SpiralStair up = new SpiralStair(new Transform(TOWER_STAIR, Rotation.CLOCKWISE_180, false), TOWER_RADIUS,
                TOWER_RISE, 16, 0, 3, SpiralStair.Tread.SLAB, SpiralStair.Core.WELL, 1, 3);
        TowerFoot foot = new TowerFoot(up, -2, FONT_FLOOR, FONT_CEILING, TOWER_FLIGHT_X0, TOWER_FLIGHT_X1, TOWER_FLIGHT_TOP,
                TOWER_NICHE);
        parts.add("tower_foot", "torenvoet", foot.shape(), foot, TOWER, false);
    }

    private static void gatehouse(Parts parts) {
        GateHouse house = new GateHouse(GATEHOUSE, PORTCULLIS);
        parts.add("gatehouse", "poorthuis", house.shape(), house, TOWER, false);
        // Up to the tower window: the glimpse of ring 2 (D5 VRAAG 1 a).
        TowerClimb climb = new TowerClimb(CLIMB_NEWEL, CLIMB_STEPS, 0, TOWER_WINDOW);
        parts.add("tower_climb", "poorthuis", climb.shape(), climb, DETAIL, false);
    }

    private static void exit(Parts parts, BankStair bank, ViewArch arch) {
        VeilGateCut gate = new VeilGateCut(VEIL_GATE, VEIL_GATE.minX() + 2, bank.x(0) - 3, bank.bounds());
        parts.add("veil_gate", "uitgang", gate.shape(), gate, GATE, false);
        parts.add("bank_stair", "uitgang", bank.shape(), bank, PASSAGE, true);
        parts.add("view_arch", "uitgang", arch.shape(), arch, PASSAGE, true);
        BackGate back = new BackGate(BACK_GATE, 6);
        parts.add("back_gate", "arena", back.shape(), back, GATE, false);
    }

    // ------------------------------------------------------------------ the running dungeon

    private static List<MechanismSpec> mechanisms() {
        BoundingBox chapterDoor = new BoundingBox(CHAPTER.minX() - 1, LOWER, SIDE_DOOR_Z - 1, CHAPTER.minX() - 1, LOWER + 3,
                SIDE_DOOR_Z + 1);
        BoundingBox mistGate = new BoundingBox(MIST_GATE_X - 1, LOWER, CRYPT.maxZ() + 2, MIST_GATE_X + 1, LOWER + 3,
                CRYPT.maxZ() + 2);
        BoundingBox lamps = new BoundingBox(CRYPT.minX(), LOWER, CRYPT.minZ() - 1, CRYPT.maxX(), LOWER + 3, CRYPT.maxZ() + 1);
        return List.of(
                new MechanismSpec("poorthuis", "lever", "poorthuis", new BoundingBox(LEVER.getX(), LEVER.getY(), LEVER.getZ(),
                        LEVER.getX(), LEVER.getY(), LEVER.getZ()), Direction.NORTH, List.of(), true, Map.of()),
                new MechanismSpec("valhek", "swap", "poorthuis", PORTCULLIS, Direction.SOUTH, List.of(LEVER_FLAG), true,
                        Map.of("closed", "minecraft:iron_bars[east=true,west=true]", "anim", "slide:0,6,0:40")),
                new MechanismSpec("onderkerk_lamps", VeilLampMechanism.TYPE, "onderkerk", lamps, Direction.UP,
                        List.of(MINIBOSS_DEAD), true, Map.of("sets", KAPITTEL_OPEN, "needed", "2")),
                new MechanismSpec("kapitteldeur", "swap", "onderkerk", chapterDoor, Direction.WEST, List.of(KAPITTEL_OPEN),
                        true, Map.of("closed", "minecraft:polished_deepslate", "anim", "sink:4:30")),
                new MechanismSpec("mistpoort", "swap", "onderkerk", mistGate, Direction.NORTH, List.of(MINIBOSS_DEAD), true,
                        Map.of("closed", "corruptedadventure:veil_mist_barrier", "anim", "dissolve:30")),
                new MechanismSpec("sluierpoort", "swap", "poorthuis", VEIL_GATE, Direction.EAST,
                        List.of("arena.won", "arena.idle"), true,
                        Map.of("closed", "minecraft:iron_bars[north=true,south=true]", "arenaGate", "true",
                                "anim", "slide:0,6,0:50")),
                new MechanismSpec("knekelvloer", "crumble", "knekelhuis", BONE_FLOOR, Direction.UP, List.of(), false,
                        Map.of()));
    }

    private static List<EncounterSpec> encounters() {
        BoundingBox crypt = new BoundingBox(CRYPT.minX(), LOWER, CRYPT.minZ(), CRYPT.maxX(), LOWER + 3, CRYPT.maxZ());
        BoundingBox font = new BoundingBox(FONT_X - 7, FONT_FLOOR + 1, FONT_Z - 7, FONT_X + 7, FONT_FLOOR + 6, FONT_Z + 7);
        BoundingBox tower = new BoundingBox(FONT_X - 5, -16, FONT_Z - 5, FONT_X + 5, -6, FONT_Z + 5);
        BoundingBox chapter = new BoundingBox(CHAPTER.minX(), LOWER, CHAPTER.minZ(), CHAPTER.maxX(), LOWER + 3, CHAPTER.maxZ());
        return List.of(
                new EncounterSpec("duiker", "duiker", LANDING, List.of(CULVERT_BROTHER), "veil_brother", 1, null, false),
                // A wave is as many brothers as spawn points (D7), so two corners for 2 + 2: away from the flight's foot.
                new EncounterSpec("onderkerk", "onderkerk", crypt, List.of(new BlockPos(-11, LOWER, -9),
                        new BlockPos(11, LOWER, 9)), "veil_brother", 2, null, false),
                new EncounterSpec("kapittel", "kapittel", chapter, List.of(new BlockPos(31, LOWER, -8)), "veil_lanternbearer",
                        1, MINIBOSS_DEAD, true),
                new EncounterSpec("bron", "bron", font, List.of(new BlockPos(FONT_X - 7, FONT_FLOOR + 1, FONT_Z),
                        new BlockPos(FONT_X + 7, FONT_FLOOR + 1, FONT_Z)), "veil_brother", 1, null, false),
                new EncounterSpec("torenvoet", "toren", tower, List.of(TOWER_NICHE), "veil_brother_statue", 1, null,
                        false));
    }

    private static List<RegionSpec> regions(BlockPos mouth) {
        return List.of(
                new RegionSpec("geul", new BoundingBox(-12, 0, PORTCULLIS_Z + 1, 8, 14, MOUTH_Z + 4), "veil_low", 0.5F, null),
                new RegionSpec("duiker", new BoundingBox(-13, -22, 14, 2, 4, MOUTH_Z), "veil_mist", 0.2F, null),
                new RegionSpec("onderkerk", new BoundingBox(CRYPT.minX(), LOWER, CRYPT.minZ() - 2, CRYPT.maxX(), CRYPT.maxY(),
                        CRYPT.maxZ() + 2), "veil_mist", 0.5F, null),
                new RegionSpec("kapittel", new BoundingBox(CRYPT.maxX() + 1, LOWER, CHAPTER.minZ() - 2, CHAPTER.maxX(),
                        CHAPTER.maxY(), CHAPTER.maxZ() + 2), "veil_mist", 0.5F, null),
                new RegionSpec("knekelhuis", new BoundingBox(OSSUARY_AT.getX() - 4, LOWER - 4, -10, CRYPT.minX() - 1, -13, 10),
                        "veil_mist", 0.5F, null),
                new RegionSpec("bron", new BoundingBox(FONT_X - 9, FONT_FLOOR + 1, FONT_Z - 12, MIST_STAIR.getX() + 5,
                        FONT_CEILING, FONT_Z + 9), "veil_mist", 0.8F, null),
                new RegionSpec("torenvoet", new BoundingBox(FONT_X - 6, FONT_CEILING + 1, FONT_Z - 6, FONT_X + 6, -2, FONT_Z + 6),
                        "veil_mist", 0.6F, null),
                new RegionSpec("poorthuis", GATEHOUSE, "veil_mist", 0.2F, null),
                // For the client (D6): mist seeping out under the shut portcullis, and the white plume over the culvert.
                new RegionSpec("valhek", PORTCULLIS, "veil_seep", 0.0F, null),
                new RegionSpec("pluim", new BoundingBox(mouth.getX() - 1, mouth.getY(), mouth.getZ() - 1, mouth.getX() + 1,
                        mouth.getY() + PLUME, mouth.getZ() + 1), "veil_plume", 0.0F, null));
    }

    private static List<HearthSpec> hearths() {
        return List.of(new HearthSpec("poorthuis", HEARTH, RESPAWN, 180.0F, GATEHOUSE));
    }

    private static List<SectionSpec> sections(BankStair bank) {
        return List.of(
                new SectionSpec("duiker", List.of(new BoundingBox(-13, -22, 14, 2, 4, MOUTH_Z)), List.of()),
                new SectionSpec("onderkerk", List.of(new BoundingBox(CRYPT.minX() - 2, LOWER - 1, CRYPT.minZ() - 2,
                        CRYPT.maxX() + 2, CRYPT.maxY(), CRYPT.maxZ() + 4)), List.of()),
                new SectionSpec("kapittel", List.of(new BoundingBox(CRYPT.maxX() + 3, LOWER - 1, CHAPTER.minZ() - 2,
                        CHAPTER.maxX() + 2, CHAPTER.maxY(), CHAPTER.maxZ() + 2)), List.of()),
                new SectionSpec("knekelhuis", List.of(new BoundingBox(OSSUARY_AT.getX() - 6, BONE_PIT.minY() - 1, -12,
                        CRYPT.minX() - 3, -12, 12)), List.of(BONE_FLOOR)),
                new SectionSpec("bron", List.of(new BoundingBox(FONT_X - 11, FONT_FLOOR, FONT_Z - 13, MIST_STAIR.getX() + 6,
                        FONT_CEILING, FONT_Z + 11)), List.of()),
                new SectionSpec("toren", List.of(new BoundingBox(FONT_X - 7, FONT_CEILING + 1, FONT_Z - 7, FONT_X + 7, -2,
                        FONT_Z + 7)), List.of()),
                new SectionSpec("poorthuis", List.of(GATEHOUSE, new BoundingBox(bank.x(bank.length() - 1), -1, -3,
                        VEIL_GATE.minX(), bank.top() + 4, 3)), List.of()));
    }

    // ------------------------------------------------------------------ fixed blocks

    @Override
    public void furnish(DungeonPlan plan, TempleCanvas canvas) {
        for (BlockPos lamp : CRYPT_LAMPS) {
            canvas.set(lamp.getX(), lamp.getY(), lamp.getZ(), ModDungeonBlocks.VEIL_LAMP.get().defaultBlockState());
        }
        for (BlockPos lamp : CHAPTER_LAMPS) {
            canvas.set(lamp.getX(), lamp.getY(), lamp.getZ(), ModDungeonBlocks.VEIL_LAMP.get().defaultBlockState());
        }
        canvas.set(CULVERT_LAMP.getX(), CULVERT_LAMP.getY(), CULVERT_LAMP.getZ(),
                ModDungeonBlocks.VEIL_LAMP.get().defaultBlockState());
        canvas.set(HEARTH.getX(), HEARTH.getY(), HEARTH.getZ(), ModDungeonBlocks.SEAL_HEARTH.get().defaultBlockState());
        canvas.set(LEVER.getX(), LEVER.getY(), LEVER.getZ(), Blocks.LEVER.defaultBlockState()
                .setValue(LeverBlock.FACE, AttachFace.WALL).setValue(LeverBlock.FACING, Direction.NORTH));
        canvas.lootChest(OSSUARY_CHEST.getX(), OSSUARY_CHEST.getY(), OSSUARY_CHEST.getZ(),
                Blocks.CHEST.defaultBlockState().setValue(ChestBlock.FACING, Direction.NORTH), DungeonLootTables.VEIL_OSSUARY);
    }

    // ------------------------------------------------------------------ collecting the parts

    private static final class Parts {
        private final List<Element> elements = new ArrayList<>();

        void add(String id, String node, Shape shape, Module module, int priority, boolean surface) {
            elements.add(new Element(id, node, shape, module, priority, surface));
        }

        /** A doorway at the bottom middle of its first layer (the threshold's block), going {@code forward}. */
        void gate(String id, String node, int x, int y, int z, Direction forward, int depth, int height, boolean closed) {
            GateOpening gate = new GateOpening(Transform.at(new BlockPos(x, y, z), forward), 3, height, depth, closed);
            add(id, node, gate.shape(), gate, GATE, false);
        }

        void corridor(String id, String node, int x, int z, Direction forward, int length) {
            Corridor corridor = new Corridor(Transform.at(new BlockPos(x, LOWER - 1, z), forward), length, 3, 4, 6, false);
            add(id, node, new Shape.Box(corridor.bounds()), corridor, PASSAGE, false);
        }

        /** Every element and the room its changes need, and the regions. */
        BoundingBox bounds(List<RegionSpec> regions) {
            BoundingBox bounds = null;
            for (Element element : elements) {
                BoundingBox reach = ChunkIndex.reach(element);
                if (element.surface()) {
                    reach = new BoundingBox(reach.minX(), reach.minY(), reach.minZ(), reach.maxX(),
                            reach.maxY() + ChunkIndex.BLEND_REACH, reach.maxZ());
                }
                bounds = bounds == null ? reach : union(bounds, reach);
            }
            for (RegionSpec region : regions) {
                bounds = union(bounds, region.box());
            }
            return bounds;
        }

        private static BoundingBox union(BoundingBox a, BoundingBox b) {
            return new BoundingBox(Math.min(a.minX(), b.minX()), Math.min(a.minY(), b.minY()), Math.min(a.minZ(), b.minZ()),
                    Math.max(a.maxX(), b.maxX()), Math.max(a.maxY(), b.maxY()), Math.max(a.maxZ(), b.maxZ()));
        }

        /** What the elements build, with the shell round it. */
        List<BoundingBox> protect() {
            return elements.stream().map(e -> e.extent().inflatedBy(3)).toList();
        }
    }
}
