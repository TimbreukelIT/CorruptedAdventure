package nl.timtoys.corruptedadventure.dungeon.veil;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterDesign;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout;
import nl.timtoys.corruptedadventure.temple.veil.VeilGully;

import java.util.ArrayList;
import java.util.List;

/**
 * The measures of De Onderkerk (31-concepten-grens-1-2.md A2), in the Veil Cloister's local frame: +z the front (the bell
 * tower stands over that gate), -x the ring 2 bank, y 0 the first free layer of the courtyard. A y named "feet" or a
 * box's minY is a walking level, the floor block one lower. One source for the generator, the system and the tests, as
 * {@link VeilCloisterLayout} is for the temple.
 */
public final class VeilDungeonLayout {
    /** The walking level of the lower floor: crypt, chapter house, ossuary, the culvert's foot. */
    public static final int LOWER = -20;

    // ---- the culvert (duiker): out of the gully bed, down under the forecourt and the front wall into the crypt
    /**
     * The middle of the gully bed where the culvert opens, on land as high as the gully: the step there is level with
     * the bed's floor of {@link #mouthFeet}. Where the land (and so the bed) lies lower the open steps stop sooner, and
     * where the bed's next riser stands right behind it one step more takes that ({@code VeilDungeonEmbed.culvert}).
     */
    public static final int MOUTH_X = -2;
    public static final int MOUTH_Z = 44;
    /**
     * Steps open to the sky from the portal up to {@link #MOUTH_Z}, and all the culvert's steps from there down to
     * the landing: they fix the portal and the tunnel, whatever the land does to the open steps.
     */
    public static final int CULVERT_OPEN = 4;
    public static final int CULVERT_STEPS = 10;
    /** The landing (bordes) under the forecourt where the culvert turns west. */
    public static final BoundingBox LANDING = new BoundingBox(-11, -6, 32, 0, -3, 34);
    /** Where the culvert's one brother rises: at the west end of the landing, by the head of the long flight. */
    public static final BlockPos CULVERT_BROTHER = new BlockPos(-9, LANDING.minY(), 33);
    /**
     * The one lamp that teaches "light makes fast" (31 A6), in the bend: a niche in the landing's far wall, nearly
     * straight ahead of whoever comes down the culvert (its steps lie on x -4..0), its circle over the brother's spot.
     */
    public static final BlockPos CULVERT_LAMP = new BlockPos(-5, LANDING.minY() + 1, LANDING.minZ() - 1);
    /** The long flight south under the forecourt and the front wall, into the crypt. */
    public static final int FLIGHT_X = -10;
    public static final int FLIGHT_TOP_Z = 31;
    public static final int FLIGHT_STEPS = 16;
    /** The recess beside the flight with the grate over the mist font. */
    public static final BlockPos PEEPHOLE = new BlockPos(-8, -16, 21);

    // ---- the crypt (onderkerk), the hub under the courtyard
    /** Free room: minY the floor's walking level, maxY the vault's top layer. */
    public static final BoundingBox CRYPT = new BoundingBox(-15, LOWER, -11, 15, -11, 11);
    public static final int CRYPT_SPRINGING = -16;
    public static final int CRYPT_RISE = 3;
    public static final List<int[]> CRYPT_ROWS = List.of(new int[]{-5, -4}, new int[]{4, 5});
    public static final List<int[]> CRYPT_COLUMNS = List.of(new int[]{-13, -12}, new int[]{-8, -7}, new int[]{-3, -2},
            new int[]{2, 3}, new int[]{7, 8}, new int[]{12, 13});
    /** The middle pillar, under the statue's plinth. */
    public static final BoundingBox MIDDLE_PILLAR = new BoundingBox(-1, LOWER, -1, 1, CRYPT.maxY(), 1);
    /** The lamp niches of the crypt (two lit at once open the chapter door), standing in the side walls. */
    public static final List<BlockPos> CRYPT_LAMPS = List.of(new BlockPos(-6, LOWER + 1, -12), new BlockPos(6, LOWER + 1, -12),
            new BlockPos(-5, LOWER + 1, 12), new BlockPos(5, LOWER + 1, 12));
    /** The niche in the middle pillar where the Lanternbearer's lantern burns once it has fallen. */
    public static final BlockPos MIDDLE_LAMP = new BlockPos(0, LOWER + 1, 1);
    /** The doors in the crypt's east and west walls stand on this z. */
    public static final int SIDE_DOOR_Z = -8;

    // ---- the chapter house (kapittelzaal), under the lantern chapel
    public static final BoundingBox CHAPTER = new BoundingBox(24, LOWER, -15, 37, -10, -2);
    public static final int CHAPTER_SPRINGING = -15;
    public static final int CHAPTER_RISE = 3;
    public static final List<int[]> CHAPTER_ROWS = List.of(new int[]{-12, -11}, new int[]{-6, -5});
    public static final List<int[]> CHAPTER_COLUMNS = List.of(new int[]{26, 27}, new int[]{30, 31}, new int[]{34, 35});
    public static final List<BlockPos> CHAPTER_LAMPS = List.of(new BlockPos(29, LOWER + 1, -16), new BlockPos(32, LOWER + 1, -1));

    // ---- the ossuary (knekelhuis), the side room under the landslide
    /** The vault's frame: its middle, the floor block's y and its first z, going +z. */
    public static final BlockPos OSSUARY_AT = new BlockPos(-29, LOWER - 1, -12);
    public static final int OSSUARY_WIDTH = 13;
    public static final int OSSUARY_LENGTH = 25;
    /** The floor that gives way (its blocks) over the bone pit, and the pit's free room under it. */
    public static final BoundingBox BONE_FLOOR = new BoundingBox(-32, LOWER - 1, -2, -27, LOWER - 1, 2);
    public static final BoundingBox BONE_PIT = new BoundingBox(-32, LOWER - 4, -2, -27, LOWER - 2, 2);
    public static final BlockPos OSSUARY_CHEST = new BlockPos(-29, LOWER, 9);

    // ---- the mist font (mistbron)
    public static final int FONT_X = 0;
    public static final int FONT_Z = 25;
    public static final double FONT_RADIUS = 8.5;
    /** The floor block and the highest free layer under the flat ceiling. */
    public static final int FONT_FLOOR = -36;
    public static final int FONT_CEILING = -27;
    public static final List<BlockPos> FONT_PLATFORMS = List.of(new BlockPos(-5, FONT_FLOOR, FONT_Z - 5),
            new BlockPos(5, FONT_FLOOR, FONT_Z - 5), new BlockPos(-5, FONT_FLOOR, FONT_Z + 5), new BlockPos(5, FONT_FLOOR, FONT_Z + 5));
    public static final int PLATFORM_HEIGHT = 2;
    /** The winding stair from the mist gate down beside the font: its middle at the crypt floor's layer. */
    public static final BlockPos MIST_STAIR = new BlockPos(13, LOWER - 1, 19);
    /** From the crypt's walking level down to the font's. */
    public static final int MIST_STAIR_RISE = LOWER - (FONT_FLOOR + 1);
    /**
     * Seventeen wedges a turn and step 0 in wedge 1: the top landing faces the mist gate (north), and after the
     * {@code 2 * 15 - 1} slab steps the way out faces west, the font's door.
     */
    public static final int MIST_STAIR_TURN = 17;
    public static final int MIST_STAIR_FIRST = 1;
    /** The mist gate in the crypt's +z wall, its middle. */
    public static final int MIST_GATE_X = 13;

    // ---- the tower's foot (torenvoet): the winding stair from the font's floor up to the gatehouse
    /**
     * The stair's middle (over the font's) at its head's floor layer: a landing (walking y -3) under the gatehouse floor,
     * south-east, from where a straight flight of three ({@code TOWER_FLIGHT_*}) climbs north into the gatehouse's east
     * end. The stair winds down clockwise from there to the font's floor and leaves it on the south side.
     */
    public static final BlockPos TOWER_STAIR = new BlockPos(FONT_X, -4, FONT_Z);
    /** From the landing down to the font's walking level. */
    public static final int TOWER_RISE = TOWER_STAIR.getY() + 1 - (FONT_FLOOR + 1);
    /** The flight up into the gatehouse: its columns, and the z of its top step (in the gatehouse floor's layer). */
    public static final int TOWER_FLIGHT_X0 = FONT_X + 3;
    public static final int TOWER_FLIGHT_X1 = FONT_X + 4;
    public static final int TOWER_FLIGHT_TOP = FONT_Z;
    /** Two to walk on and the rail inside: the engine's sample has the same. */
    public static final int TOWER_RADIUS = 6;
    /** The statue's niche in the south wall, level with the step beside it a turn under the head, where a brother waits. */
    public static final BlockPos TOWER_NICHE = new BlockPos(FONT_X, -11, FONT_Z + TOWER_RADIUS - 1);

    // ---- the gatehouse (poorthuis) in the foot of the bell tower
    /** The passage widened to the tower's one-block skin: room for the stair's head in its east end. */
    public static final BoundingBox GATEHOUSE = new BoundingBox(-4, 0, 24, 4, 4, 27);
    /** The portcullis (valhek) at the tower's front; the inner gate is the arena's front gate. */
    public static final int PORTCULLIS_Z = VeilCloisterLayout.WALL + 5;
    public static final BoundingBox PORTCULLIS = new BoundingBox(-VeilCloisterLayout.GATE_HALF, 0, PORTCULLIS_Z,
            VeilCloisterLayout.GATE_HALF, VeilCloisterLayout.GATE_HEIGHT - 1, PORTCULLIS_Z);
    /**
     * By the portcullis, on the masonry beside it; the hearth in the west corner there: the tower's stair comes up in the
     * east end, the climb to the window starts in the west one.
     */
    public static final BlockPos LEVER = new BlockPos(-3, 1, 27);
    public static final BlockPos HEARTH = new BlockPos(-4, 0, 27);
    public static final BlockPos RESPAWN = new BlockPos(-2, 0, 27);

    // ---- the climb to the tower window (torenvenster): the glimpse of ring 2
    /** The newel of the narrow stair in the gatehouse's west end, at the floor. */
    public static final BlockPos CLIMB_NEWEL = new BlockPos(-3, 0, 25);
    /**
     * Twenty-one cells, from the east cell clockwise: the landing (feet y 20, level with the last step) lies west, against
     * the tower's face, the window at eye height; above
     * what the outworks pile against the tower (up to y 17 there; seed 20260930).
     */
    public static final int CLIMB_STEPS = 21;
    public static final BlockPos TOWER_WINDOW = new BlockPos(-VeilCloisterLayout.TOWER_HALF, CLIMB_STEPS, 25);
    /** Where the arena throws its fighters out: in the gatehouse, by the hearth (D5 VRAAG 4 a). */
    public static final BlockPos THROWN_OUT = VeilCloisterDesign.THROWN_OUT;

    // ---- the way out to ring 2
    /** The Veil Gate (Sluierpoort) in the -x wall: a third gate of the arena. */
    public static final BoundingBox VEIL_GATE = VeilCloisterDesign.VEIL_GATE;
    /** The bank stair starts just outside it and climbs west, two up in three. */
    public static final int BANK_STAIR_X = -VeilCloisterLayout.WALL - 1;
    public static final int BANK_STAIR_MIN = 3;
    /** With the arch on its ridge behind it, everything stays within the dungeon's reach. */
    public static final int BANK_STAIR_MAX = 36;
    /** The view arch's crest stands this far behind the bank stair's top. */
    static final int ARCH_GAP = 2;
    /**
     * The nearest the view arch's crest can stand to the Veil Gate: behind the shortest bank stair (its least columns
     * and the three level ones on top), its ramp and {@link #ARCH_GAP}. The cloister's site finder asks this point to
     * lie in ring 2.
     */
    public static final int ARCH_NEAREST_X = BANK_STAIR_X - (BANK_STAIR_MIN + 2) - ViewArch.CREST_HALF_X - ViewArch.RAMP
            - ARCH_GAP;

    /** The back gate, shut for good under a heap of rubble: the arena is entered from the dungeon. */
    public static final BoundingBox BACK_GATE = new BoundingBox(-VeilCloisterLayout.GATE_HALF, 0, -VeilCloisterLayout.WALL,
            VeilCloisterLayout.GATE_HALF, VeilCloisterLayout.GATE_HEIGHT - 1, -VeilCloisterLayout.WALL);

    // ---- the bell
    public static final BlockPos BELL = new BlockPos(0, VeilCloisterLayout.TOWER_TOP - 5, 26);

    private VeilDungeonLayout() {
    }

    /** The bed's walking level at {@link #MOUTH_Z} where the land does not lie lower: the culvert follows the gully. */
    public static int mouthFeet() {
        return VeilGully.height(MOUTH_Z);
    }

    /** The y of the block of the flight's step {@code i} (0 at the landing). */
    public static int flightStep(int i) {
        return LANDING.minY() - 1 + Math.floorDiv(i * (LOWER - LANDING.minY()), FLIGHT_STEPS - 1);
    }

    /** The z of the flight's step {@code i}. */
    public static int flightZ(int i) {
        return FLIGHT_TOP_Z - i;
    }

    /** Every crypt pillar of the rows, and the middle one. */
    public static List<BoundingBox> cryptPillars() {
        List<BoundingBox> pillars = new ArrayList<>();
        for (int[] row : CRYPT_ROWS) {
            for (int[] column : CRYPT_COLUMNS) {
                pillars.add(new BoundingBox(column[0], LOWER, row[0], column[1], CRYPT.maxY(), row[1]));
            }
        }
        pillars.add(MIDDLE_PILLAR);
        return pillars;
    }
}
