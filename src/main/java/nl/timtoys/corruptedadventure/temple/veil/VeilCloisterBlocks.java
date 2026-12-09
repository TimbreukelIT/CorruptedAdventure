package nl.timtoys.corruptedadventure.temple.veil;

import net.minecraft.core.Direction;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.WallSide;
import nl.timtoys.corruptedadventure.registry.ModBlocks;
import org.jetbrains.annotations.Nullable;

import static nl.timtoys.corruptedadventure.temple.veil.VeilCloisterLayout.*;

/**
 * The building of the Veil Cloister, block by block in its own coordinates ({@link VeilCloisterLayout}): a courtyard
 * paved as the first seal with the old river bed hollow under its middle strip, two storeys of arches round it, an outer wall with barred
 * windows and buttresses, corner turrets, the two gates and the bell tower with its soul crystal light. A pure function of
 * the position, so the same blocks come out every time. Stairs face in local directions; the placer rotates them.
 */
public final class VeilCloisterBlocks {
    private VeilCloisterBlocks() {
    }

    /** The block at a local position; air where the temple clears, null where the land (or the gully) stays. */
    @Nullable
    public static BlockState stateAt(int x, int y, int z) {
        if (y < MIN_Y || y > MAX_Y) {
            return null;
        }
        int slide = VeilOutworks.landslide(x, z);
        if (slide > 0 && y >= 0) {
            if (y < slide) {
                return VeilOutworks.earth(x, y, z, slide);
            }
            // The wall it came over is broken down to it.
            if (Math.max(Math.abs(x), Math.abs(z)) == WALL && slide > TRIBUNE) {
                return Blocks.AIR.defaultBlockState();
            }
        }
        BlockState tower = tower(x, y, z);
        if (tower != null) {
            return tower;
        }
        int ax = Math.abs(x);
        int az = Math.abs(z);
        int ring = Math.max(ax, az);
        if (ring > WALL) {
            BlockState wing = VeilOutworks.wing(x, y, z);
            return wing != null ? wing : outside(x, y, z);
        }
        if (y < 0) {
            return foundation(x, y, z);
        }
        if (ring == WALL) {
            return wall(x, y, z);
        }
        if (ring >= PILLARS) {
            return gallery(x, y, z);
        }
        // The plinth the statue sleeps on.
        if (y == 0 && onPlinth(x, z)) {
            return Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        }
        return y == 0 ? litter(x, z) : Blocks.AIR.defaultBlockState();
    }

    /** Dry brush on the earth that broke through the paving, and fallen stones along the edges of the court. */
    private static BlockState litter(int x, int z) {
        int ring = Math.max(Math.abs(x), Math.abs(z));
        if (ring >= COURT - 2 && !inCollapseStrip(x, z)) {
            BlockState below = floor(x, z);
            int noise = noise(x, 23, z);
            if (below.is(Blocks.COARSE_DIRT) && noise < 35) {
                return Blocks.DEAD_BUSH.defaultBlockState();
            }
            if (ring >= COURT - 1 && noise > 93) {
                return noise > 96 ? Blocks.COBBLESTONE_SLAB.defaultBlockState() : Blocks.DIORITE_SLAB.defaultBlockState();
            }
        }
        return Blocks.AIR.defaultBlockState();
    }

    /** Under the floor: solid masonry, and under the collapsing strip the hollow bed with its steps. */
    private static BlockState foundation(int x, int y, int z) {
        if (y == -1) {
            return floor(x, z);
        }
        if (inCollapseStrip(x, z)) {
            if (y > pitStepTop(z)) {
                return Blocks.AIR.defaultBlockState();
            }
            if (y > BED) {
                return masonry(x, y, z);
            }
            if (y == BED) {
                return bed(x, z);
            }
        }
        return onPlinth(x, z) ? masonry(x, y, z) : Blocks.STONE_BRICKS.defaultBlockState();
    }

    /**
     * The courtyard floor is the first seal itself: three rings, eight rays, rune stones in soul blue and a checked
     * cloister paving between them, worn and cracked.
     */
    private static BlockState floor(int x, int z) {
        int ax = Math.abs(x);
        int az = Math.abs(z);
        if (Math.max(ax, az) > COURT) {
            return Math.max(ax, az) == COURT + 1 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                    : Blocks.POLISHED_DIORITE.defaultBlockState();
        }
        int noise = noise(x, -1, z);
        BlockState rot = corruption(x, z);
        if (rot != null) {
            return rot;
        }
        // The withered earth pushes up through the paving along the edges.
        if (Math.max(ax, az) >= COURT - 2 && noise(x >> 1, 2, z >> 1) < 14) {
            return noise < 55 ? ModBlocks.WITHERED_DIRT.get().defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState();
        }
        double radius = Math.sqrt(x * x + z * z);
        double angle = Math.atan2(z, x);
        int fromPedestal = Math.max(Math.abs(ax - PEDESTAL), Math.abs(az - PEDESTAL));
        if (fromPedestal <= 2) {
            return fromPedestal == 2 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                    : Blocks.POLISHED_DIORITE.defaultBlockState();
        }
        double inner = COURT * 0.27;
        double runes = COURT - 2.4;
        // The outer double ring with its runes.
        if (radius > runes && radius <= runes + 1.0) {
            return Math.floorMod((int) Math.round(angle * 17.0), 5) < 2 ? Blocks.LIGHT_BLUE_TERRACOTTA.defaultBlockState()
                    : Blocks.POLISHED_DIORITE.defaultBlockState();
        }
        if (radius > COURT - 0.6 && radius <= COURT + 0.3 || radius > COURT * 0.55 && radius <= COURT * 0.55 + 1.0
                || radius > inner && radius <= inner + 1.0) {
            return noise < 12 ? Blocks.DIORITE.defaultBlockState() : Blocks.POLISHED_DIORITE.defaultBlockState();
        }
        // Eight rays from the plinth to the outer ring.
        double ray = Math.abs(Math.IEEEremainder(angle, Math.PI / 4.0)) * radius;
        if (radius > inner + 1.0 && radius <= runes && ray < 0.75) {
            return (int) radius % 4 == 0 ? Blocks.CYAN_TERRACOTTA.defaultBlockState()
                    : Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
        }
        // The star round the statue.
        if (radius <= inner && (ax == az || ax == 0 || az == 0)) {
            return Blocks.LIGHT_BLUE_TERRACOTTA.defaultBlockState();
        }
        if (inCollapseStrip(x, z) && noise < 16) {
            return Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
        }
        if (noise < 9) {
            return Blocks.DIORITE.defaultBlockState();
        }
        return ((x >> 1) + (z >> 1) & 1) == 0 ? Blocks.CALCITE.defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState();
    }

    /**
     * Where the corruption has broken through: a jagged black vein with white light in it, running from the front right
     * corner towards the statue, with side branches.
     */
    @Nullable
    private static BlockState corruption(int x, int z) {
        int along = (x + z) / 2;
        int across = x - z;
        if (x <= 2 || z <= 2 || along > WALL) {
            return null;
        }
        int wander = (int) Math.round(Math.sin(along * 0.9) * 1.6 + Math.sin(along * 0.31) * 2.2);
        boolean vein = Math.abs(across - wander) <= (along > COURT - 5 ? 1 : 0);
        boolean branch = along % 6 == 2 && across - wander > 0 && across - wander <= 5;
        if (!vein && !branch) {
            return null;
        }
        int noise = noise(x, 5, z);
        if (noise < 14) {
            return Blocks.PEARLESCENT_FROGLIGHT.defaultBlockState();
        }
        return noise < 55 ? Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS.defaultBlockState() : Blocks.BLACKSTONE.defaultBlockState();
    }

    /** The two storeys of arches round the courtyard: the cloister walk below, the tribune above, a dark roof over it. */
    private static BlockState gallery(int x, int y, int z) {
        int ax = Math.abs(x);
        int az = Math.abs(z);
        int ring = Math.max(ax, az);
        boolean eastWestSide = ax >= az;
        int along = eastWestSide ? z : x;
        BlockState ruin = ruin(x, y, z);
        if (ruin != null) {
            return ruin;
        }
        BlockState niche = niche(along, y, ring, eastWestSide);
        if (niche != null) {
            return niche;
        }
        if (ring == PILLARS) {
            if (y <= PILLAR_TOP) {
                return arcade(x, y, z, 0, PILLAR_TOP);
            }
            if (y == 5) {
                return isPillarSpot(along) ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : masonry(x, y, z);
            }
            if (y == TRIBUNE) {
                return Blocks.SMOOTH_SANDSTONE.defaultBlockState();
            }
            if (y > TRIBUNE && y < ROOF - 1) {
                // The upper arches, with a balustrade between their slender pillars.
                if (y == TRIBUNE + 1 && !isPillarSpot(along)) {
                    return wallPiece(eastWestSide);
                }
                return arcade(x, y, z, TRIBUNE + 1, ROOF - 2);
            }
            if (y == ROOF - 1) {
                return masonry(x, y, z);
            }
            return y == ROOF && bay(x, z) != Bay.OPEN ? VeilOutworks.slate(x, y, z) : Blocks.AIR.defaultBlockState();
        }
        if (y == TRIBUNE) {
            return Blocks.POLISHED_DIORITE.defaultBlockState();
        }
        // The roof climbs towards the outer wall.
        Bay bay = bay(x, z);
        int rise = ROOF + ring - PILLARS - 1 + (bay == Bay.HIGH ? 1 : 0);
        if (y == rise || y == rise + 1 && bay == Bay.HIGH) {
            if (bay != Bay.OPEN) {
                return VeilOutworks.slate(x, y, z);
            }
            return Math.floorMod(along, 3) == 0 ? ModBlocks.DEAD_LOG.get().defaultBlockState() : Blocks.AIR.defaultBlockState();
        }
        // Soul lanterns hang in both walks, every other bay; on the upper floor they hang on chains.
        if (ring == PILLARS + 1 && Math.floorMod(along + 2, 8) == 0) {
            if (y == TRIBUNE - 1) {
                return Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
            }
            if (y == ROOF - 1) {
                return Blocks.CHAIN.defaultBlockState();
            }
            if (y == ROOF - 2) {
                return Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true);
            }
        }
        // Cobwebs in the corners of the tribune.
        if (ax == WALL - 1 && az == WALL - 4 && y == ROOF - 1) {
            return Blocks.COBWEB.defaultBlockState();
        }
        return Blocks.AIR.defaultBlockState();
    }

    /**
     * The back left corner has fallen in: the upper arches and roof are gone in a ragged bite, their rubble lies in the
     * walk below and a few dead beams still reach out over the hole.
     */
    @Nullable
    private static BlockState ruin(int x, int y, int z) {
        int dx = x + WALL;
        int dz = z + WALL;
        if (dx > 13 || dz > 13) {
            return null;
        }
        int bite = dx + dz + noise(x >> 1, y >> 1, z >> 1) % 4;
        if (y >= TRIBUNE && bite < 17 - Math.max(0, TRIBUNE + 2 - y) * 3) {
            if (y == ROOF - 1 && (dx == 5 && dz < 11 || dz == 8 && dx < 7)) {
                return ModBlocks.DEAD_LOG.get().defaultBlockState();
            }
            return Blocks.AIR.defaultBlockState();
        }
        int heap = 3 - (dx + dz) / 4 + noise(x, 9, z) % 2;
        if (y < heap) {
            int kind = noise(x, y, z);
            return kind < 35 ? Blocks.COBBLESTONE.defaultBlockState() : kind < 60 ? Blocks.DIORITE.defaultBlockState()
                    : kind < 80 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState() : Blocks.COARSE_DIRT.defaultBlockState();
        }
        return null;
    }

    /**
     * Along the back wall of both walks, between the windows: a niche framed by two pilasters, holding the weathered
     * figure of an earlier keeper.
     */
    @Nullable
    private static BlockState niche(int along, int y, int ring, boolean eastWestSide) {
        if (ring != WALL - 1 || Math.abs(along) > PILLARS - 3 || along == 0) {
            return null;
        }
        int bay = Math.floorMod(along, 8);
        boolean frame = bay == 1 || bay == 7;
        if (bay != 0 && !frame) {
            return null;
        }
        for (int foot : new int[]{0, TRIBUNE + 1}) {
            int h = y - foot;
            if (h < 0 || h > 4) {
                continue;
            }
            if (frame) {
                return h == 0 || h == 4 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                        : Blocks.QUARTZ_PILLAR.defaultBlockState();
            }
            return switch (h) {
                case 0 -> Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
                case 1, 2 -> Blocks.DIORITE_WALL.defaultBlockState();
                case 3 -> Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState();
                default -> stair(eastWestSide ? Direction.EAST : Direction.SOUTH, true);
            };
        }
        return null;
    }

    private static BlockState wallPiece(boolean runsNorthSouth) {
        BlockState wall = Blocks.DIORITE_WALL.defaultBlockState().setValue(WallBlock.UP, false);
        return runsNorthSouth
                ? wall.setValue(WallBlock.NORTH_WALL, WallSide.LOW).setValue(WallBlock.SOUTH_WALL, WallSide.LOW)
                : wall.setValue(WallBlock.EAST_WALL, WallSide.LOW).setValue(WallBlock.WEST_WALL, WallSide.LOW);
    }

    /** The pillars with the springers of the arches between them, from {@code foot} up to the capital at {@code top}. */
    private static BlockState arcade(int x, int y, int z, int foot, int top) {
        boolean eastWestSide = Math.abs(x) >= Math.abs(z);
        int along = eastWestSide ? z : x;
        if (isPillarSpot(along)) {
            return y == foot || y == top ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                    : Blocks.QUARTZ_PILLAR.defaultBlockState();
        }
        if (y == top) {
            if (isPillarSpot(along + 1)) {
                return stair(eastWestSide ? Direction.SOUTH : Direction.EAST, true);
            }
            if (isPillarSpot(along - 1)) {
                return stair(eastWestSide ? Direction.NORTH : Direction.WEST, true);
            }
        }
        return Blocks.AIR.defaultBlockState();
    }

    private static BlockState wall(int x, int y, int z) {
        int ax = Math.abs(x);
        int az = Math.abs(z);
        boolean gateSide = az == WALL;
        if (gateSide && ax <= GATE_HALF && y < GATE_HEIGHT) {
            return Blocks.AIR.defaultBlockState();
        }
        if (gateSide && ax <= GATE_HALF + 1 && y <= GATE_HEIGHT) {
            return y == GATE_HEIGHT && ax <= 1 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState() : masonry(x, y, z);
        }
        int along = ax == WALL ? z : x;
        // Tall barred windows, two rows: nobody climbs through them.
        if (Math.abs(along) <= PILLARS && Math.floorMod(along, 8) == 4 && (y == 2 || y == 3 || y == 8 || y == 9 || y == 10)) {
            return bars(ax == WALL);
        }
        // The crown: every bay its own height, some gabled, some fallen far down, none low enough to walk in under.
        double bite = VeilGully.smooth(along, ax == WALL ? x : z * 3, 5) - 0.5;
        Bay bay = bay(x, z);
        int top = switch (bay) {
            case OPEN -> ROOF - 2;
            case LOW -> ROOF + 2;
            case MIDDLE -> ROOF + 4;
            case HIGH -> ROOF + 8 - Math.abs(Math.floorMod(along + 3, BAY) - BAY / 2) * 2;
        };
        top = Math.max(ROOF - 3, top + (int) Math.round(bite * 4.0) + noise(along, 29, ax - az) % 2);
        if (y <= top) {
            return y == TRIBUNE + 1 || y == ROOF + 2 && bay != Bay.LOW ? Blocks.SMOOTH_SANDSTONE.defaultBlockState()
                    : masonry(x, y, z);
        }
        return Blocks.AIR.defaultBlockState();
    }

    private static BlockState bars(boolean runsNorthSouth) {
        BlockState bars = Blocks.IRON_BARS.defaultBlockState();
        return runsNorthSouth
                ? bars.setValue(IronBarsBlock.NORTH, true).setValue(IronBarsBlock.SOUTH, true)
                : bars.setValue(IronBarsBlock.EAST, true).setValue(IronBarsBlock.WEST, true);
    }

    /** The buttresses every eighth block, of unequal depth and some broken off; they carry the rhythm. */
    @Nullable
    private static BlockState buttress(int x, int y, int z) {
        boolean eastWest = Math.abs(x) >= Math.abs(z);
        int along = eastWest ? z : x;
        int out = (eastWest ? Math.abs(x) : Math.abs(z)) - WALL;
        if (y < 0 || Math.abs(along) > WALL || Math.floorMod(along, 8) != 0 || !eastWest && Math.abs(along) < 8) {
            return null;
        }
        int kind = noise(along, 31, (eastWest ? x : z) > 0 ? 1 : 2);
        int depth = 1 + kind % 4;
        if (out < 1 || out > depth) {
            return null;
        }
        // Stepping back as it rises; the broken ones stop short.
        int top = (kind > 70 ? TRIBUNE : ROOF + 3) - (out - 1) * 3;
        if (y > top) {
            return null;
        }
        if (y == top) {
            Direction in = eastWest ? x > 0 ? Direction.WEST : Direction.EAST : z > 0 ? Direction.NORTH : Direction.SOUTH;
            return stair(in, false);
        }
        return masonry(x, y, z);
    }

    /** How a stretch of roof and wall has weathered the centuries. */
    private enum Bay {
        OPEN, LOW, MIDDLE, HIGH
    }

    private static final int BAY = 7;

    private static Bay bay(int x, int z) {
        boolean eastWest = Math.abs(x) >= Math.abs(z);
        int along = eastWest ? z : x;
        int side = eastWest ? x > 0 ? 1 : 2 : z > 0 ? 3 : 4;
        int roll = noise(Math.floorDiv(along + 3, BAY), 37, side * 7);
        return roll < 24 ? Bay.OPEN : roll < 48 ? Bay.LOW : roll < 76 ? Bay.MIDDLE : Bay.HIGH;
    }

    /** Outside the wall: buttresses, and the short forecourts before the two gates. */
    @Nullable
    private static BlockState outside(int x, int y, int z) {
        int ax = Math.abs(x);
        int az = Math.abs(z);
        BlockState buttress = buttress(x, y, z);
        if (buttress != null) {
            return buttress;
        }
        // Soul fires beside both gates.
        if (az == WALL + 2 && ax == GATE_HALF + 4) {
            if (y == 0) {
                return Blocks.CHISELED_STONE_BRICKS.defaultBlockState();
            }
            if (y == 1) {
                return Blocks.SOUL_CAMPFIRE.defaultBlockState();
            }
        }
        // Forecourt: a paved way 7 wide, with two lantern posts at its end.
        if (az > WALL && az <= WALL + 9 && ax <= 4) {
            if (y == -1) {
                return ax == 4 ? Blocks.CHISELED_STONE_BRICKS.defaultBlockState()
                        : noise(x, y, z) < 30 ? Blocks.GRAVEL.defaultBlockState() : Blocks.SMOOTH_SANDSTONE.defaultBlockState();
            }
            if (az == WALL + 8 && ax == 4) {
                if (y >= 0 && y <= 2) {
                    return Blocks.DIORITE_WALL.defaultBlockState();
                }
                if (y == 3) {
                    return Blocks.SOUL_LANTERN.defaultBlockState();
                }
            }
        }
        return null;
    }

    private static BlockState tower(int x, int y, int frontZ) {
        // Measured with the front towards -z below.
        int z = -frontZ;
        int ax = Math.abs(x);
        if (z < TOWER_FRONT - 1 || z > -WALL || ax > TOWER_HALF + 1 || y < 0) {
            return null;
        }
        // The passage of the north gate runs through the foot of the tower.
        if (ax <= GATE_HALF && y < GATE_HEIGHT && z >= TOWER_FRONT - 1) {
            return z == -WALL - 3 && y == 5 && ax == 0
                    ? Blocks.SOUL_LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, true)
                    : Blocks.AIR.defaultBlockState();
        }
        if (z < TOWER_FRONT || ax > TOWER_HALF) {
            // A projecting cornice under the spire.
            return y == TOWER_TOP ? Blocks.DEEPSLATE_TILE_SLAB.defaultBlockState() : null;
        }
        int centreZ = (TOWER_FRONT - WALL) / 2;
        int depth = Math.abs(z - centreZ);
        if (y > TOWER_TOP) {
            int roof = TOWER_HALF - (y - TOWER_TOP - 1) / 2;
            if (ax <= roof && depth <= Math.max(0, roof - 2)) {
                return Blocks.DEEPSLATE_TILES.defaultBlockState();
            }
            return ax == 0 && depth == 0 && y <= TOWER_TOP + 9 ? Blocks.DEEPSLATE_TILE_WALL.defaultBlockState() : null;
        }
        boolean shell = ax >= TOWER_HALF - 1 || z <= TOWER_FRONT + 1 || z >= -WALL;
        // The belfry: open on all four sides, the soul crystal burning inside.
        int belfry = TOWER_TOP - 8;
        if (y >= belfry && y <= belfry + 5) {
            boolean opening = shell && (ax <= 1 || depth == 0);
            if (opening) {
                return Blocks.AIR.defaultBlockState();
            }
            if (!shell) {
                boolean crystal = depth == 0 && (ax == 0 && y > belfry && y <= belfry + 4 || ax == 1 && (y == belfry + 2 || y == belfry + 3));
                if (crystal) {
                    return ModBlocks.SOUL_CRYSTAL_BLOCK.get().defaultBlockState();
                }
                return Blocks.AIR.defaultBlockState();
            }
            return masonry(x, y, z);
        }
        if (y == belfry - 1 || y == belfry + 6 || y == ROOF) {
            return Blocks.SMOOTH_SANDSTONE.defaultBlockState();
        }
        if (ax == 2 && z == TOWER_FRONT && (y >= 9 && y <= 10 || y >= 15 && y <= 16 || y >= 20 && y <= 21)) {
            return bars(false);
        }
        return masonry(x, y, z);
    }

    private static BlockState stair(Direction facing, boolean top) {
        return Blocks.STONE_BRICK_STAIRS.defaultBlockState().setValue(StairBlock.FACING, facing)
                .setValue(StairBlock.HALF, top ? Half.TOP : Half.BOTTOM);
    }

    /** The pale cloister stone, greyed and weathered, streaked in broad patches. */
    static BlockState masonry(int x, int y, int z) {
        int noise = noise(x, y, z);
        // The lower courses were quarried from the gully itself and took on its colour.
        if (y < 4 && noise(x, 19, z) % 5 + y < 4) {
            return noise < 40 ? Blocks.STONE.defaultBlockState() : noise < 65 ? Blocks.ANDESITE.defaultBlockState()
                    : noise < 85 ? Blocks.COBBLESTONE.defaultBlockState() : Blocks.PACKED_MUD.defaultBlockState();
        }
        // Damp has darkened whole patches; elsewhere the old lime wash still shows.
        double damp = VeilGully.smooth(x + z, y * 2, 7);
        if (damp > 0.62) {
            return noise < 45 ? Blocks.CRACKED_STONE_BRICKS.defaultBlockState()
                    : noise < 75 ? Blocks.STONE_BRICKS.defaultBlockState() : Blocks.ANDESITE.defaultBlockState();
        }
        if (damp < 0.34) {
            return noise < 55 ? Blocks.CALCITE.defaultBlockState()
                    : noise < 80 ? Blocks.DIORITE.defaultBlockState() : Blocks.STONE_BRICKS.defaultBlockState();
        }
        if (noise < 55) {
            return Blocks.STONE_BRICKS.defaultBlockState();
        }
        return noise < 80 ? Blocks.POLISHED_ANDESITE.defaultBlockState()
                : noise < 90 ? Blocks.CALCITE.defaultBlockState() : Blocks.CRACKED_STONE_BRICKS.defaultBlockState();
    }

    private static BlockState bed(int x, int z) {
        int noise = noise(x, BED, z);
        if (noise < 40) {
            return Blocks.GRAVEL.defaultBlockState();
        }
        return noise < 70 ? Blocks.COARSE_DIRT.defaultBlockState() : ModBlocks.WITHERED_DIRT.get().defaultBlockState();
    }

    /** A fixed 0-99 per position. */
    static int noise(int x, int y, int z) {
        int h = x * 374761393 + y * 668265263 + z * 1274126177;
        h = (h ^ (h >>> 13)) * 1103515245;
        return Math.floorMod(h ^ (h >>> 16), 100);
    }
}
