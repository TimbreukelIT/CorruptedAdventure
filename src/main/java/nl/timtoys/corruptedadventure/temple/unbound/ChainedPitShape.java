package nl.timtoys.corruptedadventure.temple.unbound;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChainBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.block.state.properties.WallSide;
import nl.timtoys.corruptedadventure.registry.ModBlocks;
import org.jetbrains.annotations.Nullable;

/**
 * The blocks of The Chained Pit, position by position: the pit it cuts for itself down to the void, the lined rim with
 * its four anchor pillars and their chains, the platforms and chain bridges over the pit, the gate house with the
 * drawbridge and the short courtyard. A pure function of the position relative to the arena origin (see
 * {@link ChainedPitLayout}), so it can be placed chunk by chunk and rebuilt exactly.
 */
public final class ChainedPitShape {
    /** How far below the arena floor the lining of the pit goes; below that the cut rock shows. */
    private static final int LINING_BOTTOM = -48;
    /** Above the rim everything inside the temple's circle is cleared up to here. */
    public static final int CLEAR_TOP = 40;
    private static final int PILLAR_OFFSET = 23;
    private static final int PILLAR_TOP = 18;
    private static final int PILLAR_BOTTOM = -30;
    private static final int TOWER_TOP = 17;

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
            built = courtyard(x, y, z);
        }
        if (built == null) {
            built = pillar(x, y, z);
        }
        if (built != null) {
            return built;
        }
        double r = Math.hypot(x, z);
        if (r <= ChainedPitLayout.PIT_RADIUS) {
            BlockState arena = arena(x, y, z);
            if (arena != null) {
                return arena;
            }
            BlockState chain = anchorChain(x, y, z);
            return chain != null ? chain : Blocks.AIR.defaultBlockState();
        }
        if (r <= ChainedPitLayout.RIM_RADIUS) {
            return rim(x, y, z, r);
        }
        return null;
    }

    /** The arena pieces: floor, underside, rail, hanging chains and the drawbridge. Null for open air over the pit. */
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
                return Blocks.POLISHED_BLACKSTONE.defaultBlockState();
            }
            return y == 0 ? Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState() : null;
        }
        if (column.bridge()) {
            if (y == -1) {
                return pick(x, y, z, 7, Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE);
            }
            return null;
        }
        if (y >= 0) {
            return null;
        }
        if (y == -1) {
            return floor(x, z, column);
        }
        // The underside narrows like a hanging rock of seal stone.
        double radius = radiusOf(column.part());
        double reach = radius - (-1 - y) * (radius / 4.6);
        if (y >= ChainedPitLayout.ROCK_BOTTOM && column.distance() <= reach) {
            return pick(x, y, z, 5, Blocks.DEEPSLATE, Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS,
                    Blocks.COBBLED_DEEPSLATE);
        }
        // Loose ends of chain below the middle of each platform.
        if (column.distance() < 0.5 && y < -1) {
            return Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y);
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

    private static BlockState floor(int x, int z, ChainedPitLayout.Column column) {
        double d = column.distance();
        double radius = radiusOf(column.part());
        if (d > radius - 1.0) {
            return Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        }
        if (column.part() == ChainedPitLayout.Part.CENTRE) {
            if (d < 1.0) {
                return Blocks.CHISELED_DEEPSLATE.defaultBlockState();
            }
            // The seal in the floor: a ring and eight spokes, lit here and there by sky glass.
            if (Math.abs(d - 4.0) < 0.5) {
                return (x == 0 || z == 0 || Math.abs(x) == Math.abs(z)) ? skyGlass() : Blocks.GILDED_BLACKSTONE.defaultBlockState();
            }
            if (d < 4.0 && (x == 0 || z == 0 || Math.abs(x) == Math.abs(z))) {
                return Blocks.GILDED_BLACKSTONE.defaultBlockState();
            }
        } else if (Math.abs(d - (radius - 2.0)) < 0.5 && radius > 3) {
            return Blocks.GILDED_BLACKSTONE.defaultBlockState();
        }
        return pick(x, -1, z, 9, Blocks.POLISHED_DEEPSLATE, Blocks.DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE,
                Blocks.CRACKED_DEEPSLATE_TILES);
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

    /** The lined wall of the pit and the walkway on top of it. */
    @Nullable
    private static BlockState rim(int x, int y, int z, double r) {
        int top = ChainedPitLayout.RIM_Y - 1;
        if (y > top) {
            // The parapet along the inner edge, open where the drawbridge lands.
            if (y == ChainedPitLayout.RIM_Y && r <= ChainedPitLayout.PIT_RADIUS + 1.0 && !(Math.abs(x) <= 3 && z > 0)) {
                return Math.floorMod(x + z, 5) == 0 ? Blocks.AIR.defaultBlockState()
                        : Blocks.POLISHED_BLACKSTONE_BRICK_WALL.defaultBlockState();
            }
            return Blocks.AIR.defaultBlockState();
        }
        if (y == top) {
            return pick(x, y, z, 11, Blocks.DEEPSLATE_TILES, Blocks.POLISHED_DEEPSLATE, Blocks.CRACKED_DEEPSLATE_TILES,
                    Blocks.DEEPSLATE_BRICKS, Blocks.COBBLED_DEEPSLATE);
        }
        if (y < LINING_BOTTOM) {
            return null;
        }
        boolean face = r <= ChainedPitLayout.PIT_RADIUS + 2.0;
        if (!face && y < -14) {
            return null;
        }
        if (face && y < -9 && y > -36 && hash(x, y, z) % 53 == 0) {
            return ModBlocks.GLITCH_BLOCK.get().defaultBlockState();
        }
        if (face && Math.floorMod(y, 8) == 0 && y >= -16) {
            return Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        }
        // The deeper, the more of the lining has crumbled to the rock behind it.
        if (y < -22 && hash(z, y, x) % 100 < (-22 - y) * 3) {
            return null;
        }
        return pick(x, y, z, 13, Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.CRACKED_DEEPSLATE_BRICKS,
                Blocks.DEEPSLATE, Blocks.DEEPSLATE_TILES);
    }

    /** The four anchor pillars on the diagonals of the rim. */
    @Nullable
    private static BlockState pillar(int x, int y, int z) {
        int dx = Math.abs(Math.abs(x) - PILLAR_OFFSET);
        int dz = Math.abs(Math.abs(z) - PILLAR_OFFSET);
        if (dx > 2 || dz > 2 || y < PILLAR_BOTTOM || y > PILLAR_TOP + 3) {
            return null;
        }
        int reach = Math.max(dx, dz);
        if (y > PILLAR_TOP) {
            if (y == PILLAR_TOP + 1) {
                return Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
            }
            if (reach == 0) {
                return y == PILLAR_TOP + 2 ? skyGlass() : Blocks.GILDED_BLACKSTONE.defaultBlockState();
            }
            return null;
        }
        boolean foot = y <= ChainedPitLayout.RIM_Y + 1;
        boolean cap = y >= PILLAR_TOP - 1;
        if (reach > 1 && !foot && !cap) {
            return null;
        }
        if (cap || y == ChainedPitLayout.RIM_Y + 2) {
            return Blocks.GILDED_BLACKSTONE.defaultBlockState();
        }
        return pick(x, y, z, 17, Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_BRICKS);
    }

    /** The great chains from the pillar tops down to the centre platform: they hold it over the pit. */
    @Nullable
    private static BlockState anchorChain(int x, int y, int z) {
        int ax = Math.abs(x);
        int az = Math.abs(z);
        int from = PILLAR_OFFSET - 2;
        int to = 6;
        if (y < 0 || y > PILLAR_TOP - 1 || ax < to || ax > from || az != ax) {
            return null;
        }
        // A sagging line: it drops steeply from the pillar and runs flat into the platform.
        double t = (ax - to) / (double) (from - to);
        double height = (PILLAR_TOP - 1) * Math.pow(t, 1.35);
        double next = (PILLAR_TOP - 1) * Math.pow(Math.min(1.0, (ax + 1 - to) / (double) (from - to)), 1.35);
        if (y < Math.floor(height) || y > Math.max(Math.floor(height), Math.floor(next) - 1)) {
            return null;
        }
        return Blocks.CHAIN.defaultBlockState().setValue(ChainBlock.AXIS, Direction.Axis.Y);
    }

    /** The gate house on the south rim: two towers, the passage between them. */
    @Nullable
    private static BlockState gateHouse(int x, int y, int z) {
        int ax = Math.abs(x);
        int front = ChainedPitLayout.GATE_Z;
        int back = ChainedPitLayout.COURTYARD_FROM_Z - 1;
        if (ax > 8 || z < front || z > back) {
            return null;
        }
        int floor = ChainedPitLayout.RIM_Y - 1;
        if (y < floor - 20) {
            return null;
        }
        if (y <= floor) {
            return y == floor ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                    : pick(x, y, z, 19, Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE);
        }
        boolean passage = ax <= ChainedPitLayout.GATE_HALF_WIDTH && y < ChainedPitLayout.RIM_Y + ChainedPitLayout.GATE_HEIGHT;
        if (passage) {
            if (z == front + 2 && ax == 0 && y == ChainedPitLayout.RIM_Y + ChainedPitLayout.GATE_HEIGHT - 1) {
                return Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
            }
            return Blocks.AIR.defaultBlockState();
        }
        int towerTop = ax >= 3 ? TOWER_TOP : ChainedPitLayout.RIM_Y + ChainedPitLayout.GATE_HEIGHT + 2;
        if (y > towerTop) {
            // Battlements.
            boolean edge = ax == 3 || ax == 8 || z == front || z == back;
            return y == towerTop + 1 && ax >= 3 && edge && Math.floorMod(ax + z, 2) == 0
                    ? Blocks.DEEPSLATE_BRICK_WALL.defaultBlockState() : Blocks.AIR.defaultBlockState();
        }
        if (ax == 8 && (z == front || z == back) && y > ChainedPitLayout.RIM_Y + 8) {
            return Blocks.AIR.defaultBlockState();
        }
        if (ax == 5 && (z == front || z == back) && (y == TOWER_TOP - 3 || y == TOWER_TOP - 4)) {
            return skyGlass();
        }
        if (y == towerTop || y == ChainedPitLayout.RIM_Y + ChainedPitLayout.GATE_HEIGHT) {
            return Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState();
        }
        if (y == ChainedPitLayout.RIM_Y + ChainedPitLayout.GATE_HEIGHT + 1 && ax <= 1 && (z == front || z == back)) {
            return Blocks.GILDED_BLACKSTONE.defaultBlockState();
        }
        return pick(x, y, z, 23, Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_BRICKS, Blocks.DEEPSLATE_TILES,
                Blocks.CRACKED_DEEPSLATE_BRICKS);
    }

    /** The short forecourt: a paved yard with a low wall and two lamps, open to the south. */
    @Nullable
    private static BlockState courtyard(int x, int y, int z) {
        int ax = Math.abs(x);
        int half = ChainedPitLayout.COURTYARD_HALF_WIDTH;
        if (ax > half || z < ChainedPitLayout.COURTYARD_FROM_Z || z > ChainedPitLayout.COURTYARD_TO_Z) {
            return null;
        }
        int floor = ChainedPitLayout.RIM_Y - 1;
        if (y < floor - 12) {
            return null;
        }
        if (y < floor) {
            return pick(x, y, z, 29, Blocks.DEEPSLATE, Blocks.COBBLED_DEEPSLATE);
        }
        if (y == floor) {
            if (ax <= 1) {
                return Blocks.POLISHED_DEEPSLATE.defaultBlockState();
            }
            return pick(x, y, z, 31, Blocks.DEEPSLATE_TILES, Blocks.CRACKED_DEEPSLATE_TILES, Blocks.DEEPSLATE_BRICKS,
                    Blocks.COBBLED_DEEPSLATE);
        }
        boolean side = ax == half;
        boolean southWall = z == ChainedPitLayout.COURTYARD_TO_Z && ax > 2;
        if (side || southWall) {
            boolean post = Math.floorMod(z - ChainedPitLayout.COURTYARD_FROM_Z, 4) == 0 && side
                    || z == ChainedPitLayout.COURTYARD_TO_Z && ax == 3;
            if (y == ChainedPitLayout.RIM_Y) {
                return Blocks.DEEPSLATE_BRICKS.defaultBlockState();
            }
            if (y == ChainedPitLayout.RIM_Y + 1) {
                return post ? Blocks.POLISHED_BLACKSTONE_BRICKS.defaultBlockState()
                        : Blocks.DEEPSLATE_BRICK_SLAB.defaultBlockState().setValue(SlabBlock.TYPE, SlabType.BOTTOM);
            }
            if (post && y == ChainedPitLayout.RIM_Y + 2 && z == ChainedPitLayout.COURTYARD_TO_Z) {
                return Blocks.SOUL_LANTERN.defaultBlockState();
            }
        }
        return Blocks.AIR.defaultBlockState();
    }

    private static BlockState skyGlass() {
        return ModBlocks.SKY_GLASS.get().defaultBlockState();
    }

    private static BlockState pick(int x, int y, int z, int salt, Block... choices) {
        return choices[Math.floorMod(hash(x + salt, y, z), choices.length)].defaultBlockState();
    }

    /** A positional hash: the same temple every time, whatever order the chunks come in. */
    private static int hash(int x, int y, int z) {
        long h = x * 73428767L ^ y * 912931L ^ z * 42317861L;
        h = (h ^ (h >>> 13)) * 1274126177L;
        return (int) ((h ^ (h >>> 16)) & 0x7FFFFFFF);
    }
}
