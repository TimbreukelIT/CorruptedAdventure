package nl.timtoys.corruptedadventure.temple.unbound;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.WallSide;
import net.neoforged.neoforge.registries.DeferredBlock;
import nl.timtoys.corruptedadventure.registry.ModBlocks;
import org.jetbrains.annotations.Nullable;

/**
 * What is built in The Chained Pit, position by position: the platforms and chain bridges with their seal in the floor,
 * the four anchor masts and their chains, the broken galleries and the lights down the walls, the gate house with the
 * drawbridge and the forecourt. A pure function of the position relative to the arena origin (see
 * {@link ChainedPitLayout}), so it can be placed chunk by chunk and rebuilt exactly. The land round it, the pit and the
 * cracks are {@link ChainedPitTerrain}.
 *
 * <p>The stone is that of the water ring, weathered, going over into the corrupted and void blocks of the ring beyond.
 */
public final class ChainedPitShape {
    /** Above the arena everything of the gate house and forecourt is cleared up to here. */
    public static final int CLEAR_TOP = 40;
    /** x and z of the anchor masts, on the diagonals at the pit's edge. */
    static final int MAST_OFFSET = (int) Math.round((ChainedPitLayout.PIT_RADIUS + 6.0) / Math.sqrt(2.0));
    private static final int MAST_TOP = 24;
    private static final int MAST_BOTTOM = -22;
    /** The north-west mast has snapped. */
    private static final int BROKEN_MAST_TOP = 11;
    private static final int TOWER_TOP = 20;
    private static final int[] GALLERIES = {-7, -19, -31};
    private static final double GALLERY_DEPTH = 3.6;

    private ChainedPitShape() {
    }

    /**
     * The block at a position relative to the arena origin; null to leave the world as it is. Walls come with their
     * connections: temples are written without neighbour updates.
     */
    @Nullable
    public static BlockState stateAt(int x, int y, int z) {
        BlockState state = blockAt(x, y, z);
        if (state == null || !(state.getBlock() instanceof WallBlock)) {
            return state;
        }
        boolean north = joinsWall(x, y, z - 1);
        boolean south = joinsWall(x, y, z + 1);
        boolean west = joinsWall(x - 1, y, z);
        boolean east = joinsWall(x + 1, y, z);
        boolean straight = north && south && !west && !east || west && east && !north && !south;
        return state.setValue(WallBlock.NORTH_WALL, side(north))
                .setValue(WallBlock.SOUTH_WALL, side(south))
                .setValue(WallBlock.WEST_WALL, side(west))
                .setValue(WallBlock.EAST_WALL, side(east))
                .setValue(WallBlock.UP, !straight);
    }

    private static boolean joinsWall(int x, int y, int z) {
        BlockState state = blockAt(x, y, z);
        return state != null && !state.isAir() && !(state.getBlock() instanceof ChainBlock);
    }

    private static WallSide side(boolean joined) {
        return joined ? WallSide.LOW : WallSide.NONE;
    }

    @Nullable
    private static BlockState blockAt(int x, int y, int z) {
        if (y > CLEAR_TOP) {
            return null;
        }
        BlockState built = gateHouse(x, y, z);
        if (built == null) {
            built = forecourt(x, y, z);
        }
        if (built == null) {
            built = mast(x, y, z);
        }
        if (built != null) {
            return built;
        }
        double r = Math.hypot(x, z);
        if (r <= ChainedPitLayout.ARENA_RADIUS + 1.0 || z > 0 && Math.abs(x) <= 2 && z < ChainedPitLayout.GATE_Z) {
            built = arena(x, y, z);
        }
        if (built == null) {
            built = anchorChain(x, y, z);
        }
        if (built == null && r > ChainedPitLayout.PIT_RADIUS - GALLERY_DEPTH) {
            built = wall(x, y, z, r);
        }
        return built;
    }

    // ------------------------------------------------------------------------------------------------ arena

    /** The arena pieces: floor, underside, rail, what hangs below and the drawbridge. */
    @Nullable
    private static BlockState arena(int x, int y, int z) {
        if (y < ChainedPitLayout.PLATFORM_BOTTOM || y > ChainedPitLayout.RIM_Y + 1) {
            return null;
        }
        ChainedPitLayout.Column column = ChainedPitLayout.columnAt(x, z);
        if (column.part() == ChainedPitLayout.Part.NONE) {
            return null;
        }
        if (column.part() == ChainedPitLayout.Part.DRAWBRIDGE) {
            return drawbridge(x, y, z);
        }
        if (column.rail()) {
            if (y == -1) {
                return of(ModBlocks.POLISHED_TIDESTONE);
            }
            // A rail knocked out here and there.
            if (y != 0 || hash(x, 3, z) % 9 == 0) {
                return null;
            }
            return of(ModBlocks.TIDESTONE_BRICK_WALL);
        }
        if (column.bridge()) {
            if (y == -1) {
                int roll = hash(x, y, z) % 12;
                return roll == 0 ? of(ModBlocks.CORRUPTED_STONE) : roll <= 2 ? of(ModBlocks.MOSSY_TIDESTONE)
                        : roll <= 4 ? of(ModBlocks.COBBLED_TIDESTONE) : of(ModBlocks.TIDESTONE_BRICKS);
            }
            // Ribs under the bridge, every few steps.
            return y == -2 && column.distance() < 1.0 && Math.floorMod(x + z, 4) == 0 ? of(ModBlocks.TIDESTONE_BRICK_WALL) : null;
        }
        if (y >= 0) {
            return null;
        }
        if (y == -1) {
            return floor(x, z, column);
        }
        // The underside: a hanging root of rock, going over into the void's stone towards its tip.
        double radius = radiusOf(column.part());
        double jag = (hash(x, 7, z) % 100) / 100.0 * 1.6;
        double reach = radius + jag - (-1 - y) * (radius / (-1.0 - ChainedPitLayout.ROCK_BOTTOM));
        if (y >= ChainedPitLayout.ROCK_BOTTOM && column.distance() <= reach) {
            int roll = hash(x, y, z) % 16;
            if (y <= -5 && roll < 7) {
                return roll == 0 ? of(ModBlocks.GLITCH_BLOCK) : of(ModBlocks.VOIDSTONE);
            }
            if (roll < 4) {
                return of(ModBlocks.CORRUPTED_STONE);
            }
            return roll < 8 ? of(ModBlocks.COBBLED_TIDESTONE) : of(ModBlocks.TIDESTONE);
        }
        // Loose ends of chain below each platform.
        if (column.distance() < 0.5) {
            return chain();
        }
        if (y >= -4 - hash(x, 11, z) % 8 && column.distance() > radius - 1.4 && hash(x, 13, z) % 17 == 0) {
            return chain();
        }
        return null;
    }

    private static double radiusOf(ChainedPitLayout.Part part) {
        return switch (part) {
            case CENTRE -> ChainedPitLayout.CENTRE_RADIUS;
            case SOCKET_NORTH, SOCKET_EAST, SOCKET_SOUTH, SOCKET_WEST -> ChainedPitLayout.SOCKET_RADIUS;
            default -> ChainedPitLayout.BETWEEN_RADIUS;
        };
    }

    /** The seal in the floor: rings, spokes and a lit eye in the middle; broken and corrupted towards the edges. */
    private static BlockState floor(int x, int z, ChainedPitLayout.Column column) {
        double d = column.distance();
        double radius = radiusOf(column.part());
        int[] middle = middleOf(column.part());
        int dx = x - middle[0];
        int dz = z - middle[1];
        boolean axis = dx == 0 || dz == 0;
        boolean diagonal = Math.abs(dx) == Math.abs(dz);
        if (d > radius - 1.0) {
            return hash(x, 5, z) % 7 == 0 ? of(ModBlocks.CORRUPTED_STONE) : of(ModBlocks.POLISHED_TIDESTONE);
        }
        if (column.part() == ChainedPitLayout.Part.CENTRE) {
            if (d < 1.0) {
                return of(ModBlocks.SKY_GLASS);
            }
            if (d < 2.2) {
                return Blocks.GILDED_BLACKSTONE.defaultBlockState();
            }
            // Two rings, eight spokes between them and a toothed outer band: the broken seal.
            if (Math.abs(d - 4.6) < 0.5 || Math.abs(d - 7.6) < 0.5) {
                return axis || diagonal ? of(ModBlocks.SKY_GLASS) : of(ModBlocks.JADE_INLAID_TIDESTONE);
            }
            if (d < 7.6 && (axis || diagonal)) {
                return of(ModBlocks.JADE_INLAID_TIDESTONE);
            }
            double tooth = Math.atan2(dz, dx) * 16.0 / (Math.PI * 2.0);
            if (d > 8.4 && Math.floorMod((int) Math.floor(tooth), 2) == 0) {
                return Blocks.POLISHED_BLACKSTONE.defaultBlockState();
            }
        } else if (radius > 4.5) {
            if (Math.abs(d - (radius - 2.2)) < 0.5) {
                return axis ? of(ModBlocks.SKY_GLASS) : of(ModBlocks.JADE_INLAID_TIDESTONE);
            }
            if (d < radius - 2.2 && diagonal) {
                return of(ModBlocks.JADE_INLAID_TIDESTONE);
            }
        } else if (d < 2.0 && axis) {
            return of(ModBlocks.JADE_INLAID_TIDESTONE);
        }
        int roll = hash(x, -1, z) % 20;
        if (roll == 0) {
            return of(ModBlocks.CORRUPTED_STONE);
        }
        return roll <= 3 ? of(ModBlocks.MOSSY_TIDESTONE) : roll <= 6 ? of(ModBlocks.TIDESTONE) : of(ModBlocks.TIDESTONE_BRICKS);
    }

    private static int[] middleOf(ChainedPitLayout.Part part) {
        if (part == ChainedPitLayout.Part.CENTRE) {
            return new int[]{0, 0};
        }
        int index = part.ordinal() - ChainedPitLayout.Part.SOCKET_NORTH.ordinal();
        return index < 4 ? ChainedPitLayout.SOCKETS[index] : ChainedPitLayout.BETWEEN[index - 4];
    }

    @Nullable
    private static BlockState drawbridge(int x, int y, int z) {
        int height = ChainedPitLayout.drawbridgeHeight(z);
        if (Math.abs(x) == 2) {
            return y == height - 1 ? Blocks.STRIPPED_DARK_OAK_LOG.defaultBlockState() : null;
        }
        if (y != height - 1) {
            return null;
        }
        if (height > ChainedPitLayout.drawbridgeHeight(z - 1)) {
            return Blocks.DARK_OAK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, Direction.SOUTH);
        }
        return Blocks.DARK_OAK_PLANKS.defaultBlockState();
    }

    // ------------------------------------------------------------------------------------------------ walls

    /**
     * What clings to the walls of the pit: broken galleries on arches at three depths, and lights and glitch far down.
     * Everything else of the wall is the land's own rock.
     */
    @Nullable
    private static BlockState wall(int x, int y, int z, double r) {
        double in = ChainedPitLayout.pitEdge(x, z) - r;
        if (in < 0.0 || in > GALLERY_DEPTH) {
            return null;
        }
        // Steps along the wall, roughly in blocks.
        double along = Math.atan2(z, x) * ChainedPitLayout.PIT_RADIUS;
        int step = Math.floorMod((int) Math.floor(along), 7);
        for (int level = 0; level < GALLERIES.length; level++) {
            int floor = GALLERIES[level];
            double stands = ChainedPitLayout.noise(along, level * 50.0, 11.0, 6) - 0.42 - level * 0.05;
            if (stands <= 0.0) {
                continue;
            }
            // The ends crumble: less of the ledge the nearer it is to a break.
            double depth = GALLERY_DEPTH * Math.min(1.0, stands * 6.0);
            if (y == floor && in <= depth) {
                int roll = hash(x, y, z) % 10;
                return roll == 0 ? of(ModBlocks.CORRUPTED_STONE) : roll <= 3 ? of(ModBlocks.MOSSY_TIDESTONE)
                        : of(ModBlocks.TIDESTONE_BRICKS);
            }
            int below = floor - y;
            // Pillars, and the arches between them.
            if (in <= 1.6 && below > 0 && (step == 0 && below <= 7 || below == 1 || below == 2 && (step == 1 || step == 6))) {
                return below == 1 ? of(ModBlocks.POLISHED_TIDESTONE) : of(ModBlocks.TIDESTONE_BRICKS);
            }
            if (y == floor + 1 && step == 0 && depth > 2.0 && in <= depth && in > depth - 1.0) {
                return hash(x, y, z) % 3 == 0 ? of(ModBlocks.PURITY_CRYSTAL_LAMP) : of(ModBlocks.TIDESTONE_BRICK_WALL);
            }
        }
        // Lights in the depth.
        if (y < -12 && y > -56 && in <= 1.2) {
            int roll = hash(x, y, z);
            if (roll % 131 == 0) {
                return of(ModBlocks.STILL_LIGHT);
            }
            if (roll % 67 == 1) {
                return of(ModBlocks.GLITCH_BLOCK);
            }
        }
        return null;
    }

    // ------------------------------------------------------------------------------------------------ masts

    /** The four anchor masts on the diagonals, their feet buried in the pit's edge; the north-west one has snapped. */
    @Nullable
    private static BlockState mast(int x, int y, int z) {
        int dx = Math.abs(Math.abs(x) - MAST_OFFSET);
        int dz = Math.abs(Math.abs(z) - MAST_OFFSET);
        if (dx > 3 || dz > 3 || y < MAST_BOTTOM || y > MAST_TOP + 4) {
            return null;
        }
        boolean broken = x < 0 && z < 0;
        int top = broken ? BROKEN_MAST_TOP + hash(x, 17, z) % 4 : MAST_TOP;
        int reach = Math.max(dx, dz);
        if (y > top) {
            if (broken) {
                return null;
            }
            if (y == MAST_TOP + 1 && reach <= 2) {
                return of(ModBlocks.POLISHED_TIDESTONE);
            }
            if (reach == 0) {
                return y == MAST_TOP + 2 ? of(ModBlocks.PURITY_CRYSTAL_LAMP) : Blocks.GILDED_BLACKSTONE.defaultBlockState();
            }
            return null;
        }
        // A stepped foot, a shaft of three, a capital.
        boolean foot = y <= ChainedPitLayout.RIM_Y + 1 + (3 - reach) * 2;
        boolean capital = !broken && y >= MAST_TOP - 2;
        boolean band = y == ChainedPitLayout.RIM_Y + 9;
        if (reach > 1 && !(reach == 2 && (foot || capital || band)) && !(reach == 3 && y <= ChainedPitLayout.RIM_Y)) {
            return null;
        }
        if (capital && reach == 2 || band) {
            return of(ModBlocks.JADE_INLAID_TIDESTONE);
        }
        if (y < -8 && hash(x, y, z) % 3 == 0) {
            return of(ModBlocks.CORRUPTED_STONE);
        }
        return stone(x, y, z);
    }

    /** The great chains from the mast tops down to the centre platform; from the snapped mast one hangs loose. */
    @Nullable
    private static BlockState anchorChain(int x, int y, int z) {
        int ax = Math.abs(x);
        int az = Math.abs(z);
        int from = MAST_OFFSET - 2;
        int to = (int) (ChainedPitLayout.CENTRE_RADIUS / Math.sqrt(2.0)) + 1;
        if (y < ChainedPitLayout.PLATFORM_BOTTOM || y > MAST_TOP - 1 || ax < to || ax > from || az != ax && az != ax + 1) {
            return null;
        }
        if (x < 0 && z < 0) {
            if (az != ax) {
                return null;
            }
            // Snapped: a short end from the stump, another dragging off the platform.
            boolean stump = ax >= from - 1 && y <= BROKEN_MAST_TOP - 2 && y >= -6;
            boolean dragging = ax == to && y <= -2;
            return stump || dragging ? chain() : null;
        }
        double height = chainHeight(ax, from, to);
        double next = chainHeight(ax + 1, from, to);
        // One unbroken line along the diagonal. Chain blocks do not meet corner to corner, so every turn is a heavy link
        // of wall blocks, which join up, with chain in the rising stretches between.
        int low = (int) Math.floor(height);
        int high = (int) Math.floor(next);
        if (az != ax) {
            return ax < from && y == high ? link() : null;
        }
        if (y < low || y > high) {
            return null;
        }
        return y == low || y == high && ax < from ? link() : chain();
    }

    private static BlockState link() {
        return Blocks.POLISHED_BLACKSTONE_WALL.defaultBlockState();
    }

    /** A sagging line: it drops steeply from the mast and runs flat into the platform. */
    private static double chainHeight(int ax, int from, int to) {
        double t = Math.max(0.0, Math.min(1.0, (ax - to) / (double) (from - to)));
        return (MAST_TOP - 1) * Math.pow(t, 1.5);
    }

    // ------------------------------------------------------------------------------------------------ gate

    /** The gate house on the south edge: two stepped towers, one of them broken, and the passage between. */
    @Nullable
    private static BlockState gateHouse(int x, int y, int z) {
        int ax = Math.abs(x);
        int front = ChainedPitLayout.GATE_Z;
        int back = ChainedPitLayout.COURTYARD_FROM_Z - 1;
        int floor = ChainedPitLayout.RIM_Y - 1;
        if (ax > 10 || z < front - 1 || z > back || y < floor - 24) {
            return null;
        }
        if (ax == 10 || z == front - 1) {
            // Buttresses at the corners and under the towers, running down the wall of the pit.
            boolean here = ax >= 3 && ax <= 4 && z == front - 1 || ax == 10 && (z == front || z == back);
            return here && y <= ChainedPitLayout.RIM_Y + 6 ? stone(x, y, z) : null;
        }
        if (y <= floor) {
            if (y == floor) {
                return of(ModBlocks.POLISHED_TIDESTONE);
            }
            // Under the floor only two piers go all the way down; the rest hangs ragged between them.
            boolean pier = ax >= 6 && ax <= 8 && z <= front + 1;
            return pier || y >= floor - 3 - (int) (ChainedPitLayout.noise(x, z, 3.0, 22) * 11.0) ? stone(x, y, z) : null;
        }
        boolean passage = ax <= ChainedPitLayout.GATE_HALF_WIDTH && y < ChainedPitLayout.RIM_Y + ChainedPitLayout.GATE_HEIGHT;
        if (passage) {
            if (z == front + 3 && ax == 0 && y == ChainedPitLayout.RIM_Y + ChainedPitLayout.GATE_HEIGHT - 1) {
                return Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
            }
            return Blocks.AIR.defaultBlockState();
        }
        // The east tower stands whole, the west one has lost its crown.
        int towerTop = ax >= 3 ? TOWER_TOP : ChainedPitLayout.RIM_Y + ChainedPitLayout.GATE_HEIGHT + 3;
        if (x < -2) {
            towerTop -= (int) (ChainedPitLayout.noise(x, z, 3.0, 7) * 8.0);
        }
        if (y > towerTop) {
            boolean edge = ax == 3 || ax == 9 || z == front || z == back;
            return y == towerTop + 1 && x > 2 && edge && Math.floorMod(ax + z, 2) == 0
                    ? of(ModBlocks.TIDESTONE_BRICK_WALL) : Blocks.AIR.defaultBlockState();
        }
        // Stepped back above half height.
        if ((ax == 9 || ax == 3 && (z == front || z == back)) && y > ChainedPitLayout.RIM_Y + 11) {
            return Blocks.AIR.defaultBlockState();
        }
        if (ax == 6 && (z == front || z == back) && y >= TOWER_TOP - 7 && y <= TOWER_TOP - 4) {
            return of(ModBlocks.SKY_GLASS);
        }
        // The seal over the gate.
        int over = ChainedPitLayout.RIM_Y + ChainedPitLayout.GATE_HEIGHT + 1;
        if ((z == front || z == back) && ax <= 2 && y >= over && y <= over + 2) {
            return ax == 0 && y == over + 1 ? of(ModBlocks.SKY_GLASS) : of(ModBlocks.JADE_INLAID_TIDESTONE);
        }
        if (y == towerTop || y == ChainedPitLayout.RIM_Y + ChainedPitLayout.GATE_HEIGHT || y == ChainedPitLayout.RIM_Y + 11) {
            return of(ModBlocks.POLISHED_TIDESTONE);
        }
        return stone(x, y, z);
    }

    /** The forecourt: a broken paving with the seal, the stumps of a colonnade and two lamps; open to the south. */
    @Nullable
    private static BlockState forecourt(int x, int y, int z) {
        int ax = Math.abs(x);
        int half = ChainedPitLayout.COURTYARD_HALF_WIDTH;
        if (ax > half || z < ChainedPitLayout.COURTYARD_FROM_Z || z > ChainedPitLayout.COURTYARD_TO_Z) {
            return null;
        }
        int floor = ChainedPitLayout.RIM_Y - 1;
        if (y < floor - 7) {
            return null;
        }
        if (y < floor) {
            if (!forecourtPier(x, z) && y < floor - 1 - (int) (ChainedPitLayout.noise(x, z, 3.0, 23) * 6.0)) {
                return null;
            }
            return stone(x, y, z);
        }
        if (y == floor) {
            if (Math.abs(Math.hypot(x, z - ChainedPitLayout.EXIT_Z) - 4.0) < 0.5) {
                return of(ModBlocks.JADE_INLAID_TIDESTONE);
            }
            if (ax <= 1) {
                return of(ModBlocks.POLISHED_TIDESTONE);
            }
            return hash(x, y, z) % 11 == 0 ? of(ModBlocks.CORRUPTED_DIRT) : stone(x, y, z);
        }
        int along = z - ChainedPitLayout.COURTYARD_FROM_Z;
        if (ax >= half - 1 && Math.floorMod(along, 5) <= 1) {
            int stands = 1 + hash(x < 0 ? -1 : 1, 19, along / 5) % 7;
            if (y <= floor + stands) {
                return stone(x, y, z);
            }
        }
        if (ax == 4 && z == ChainedPitLayout.COURTYARD_TO_Z && y <= ChainedPitLayout.RIM_Y + 2) {
            return y == ChainedPitLayout.RIM_Y + 2 ? Blocks.SOUL_LANTERN.defaultBlockState() : of(ModBlocks.TIDESTONE_BRICK_WALL);
        }
        return Blocks.AIR.defaultBlockState();
    }

    /** The columns of the forecourt that go on down into the land. */
    static boolean forecourtPier(int x, int z) {
        return Math.floorMod(x, 6) <= 1 && Math.floorMod(z - ChainedPitLayout.COURTYARD_FROM_Z, 6) <= 1;
    }

    /** Weathered stone of the water ring, here and there already corrupted. */
    private static BlockState stone(int x, int y, int z) {
        int roll = hash(x, y, z) % 16;
        if (roll == 0) {
            return of(ModBlocks.CORRUPTED_STONE);
        }
        return roll <= 3 ? of(ModBlocks.MOSSY_TIDESTONE) : roll <= 5 ? of(ModBlocks.COBBLED_TIDESTONE)
                : of(ModBlocks.TIDESTONE_BRICKS);
    }

    private static BlockState chain() {
        return Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y);
    }

    private static BlockState of(DeferredBlock<?> block) {
        return block.get().defaultBlockState();
    }

    private static int hash(int x, int y, int z) {
        return ChainedPitLayout.hash(x, y, z);
    }
}
