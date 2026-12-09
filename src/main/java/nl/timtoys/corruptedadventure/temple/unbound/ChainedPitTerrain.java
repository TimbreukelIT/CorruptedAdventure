package nl.timtoys.corruptedadventure.temple.unbound;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.registries.DeferredBlock;
import nl.timtoys.corruptedadventure.registry.ModBlocks;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;

import java.util.List;

/**
 * The break in the land that is The Chained Pit, cut out of whatever lies there: a jagged pit down to the void whose
 * walls are the land's own layers, cracks running out into the country, pieces of the ground that came loose and float
 * above the drop, the land turning corrupt towards the edge, growth hanging over the lip and ruins sunk into the soil.
 * Everything is a function of the position and the column's own natural blocks.
 */
final class ChainedPitTerrain {
    /** How far above the surface a cut also clears what grew or stood there. */
    private static final int CLEAR_ABOVE = 24;
    /** A column with its ground this far down has none: the land is broken open here already. */
    private static final int NO_GROUND = -40;
    private static final double CORRUPTION_REACH = 16.0;
    private static final int DEBRIS_CELL = 7;
    /** Angles (radians) of the ruins round the edge, and how far beyond it they stand. */
    private static final double[][] RUINS = {{-1.25, 4}, {-0.62, 7}, {0.12, 3}, {0.75, 6}, {2.45, 4}, {3.05, 8},
            {-2.50, 5}, {-1.85, 9}};

    private final TempleCanvas canvas;

    ChainedPitTerrain(TempleCanvas canvas) {
        this.canvas = canvas;
    }

    void apply() {
        canvas.columns(this::column);
    }

    private void column(int x, int z) {
        double r = Math.hypot(x, z);
        if (r > ChainedPitLayout.FISSURE_REACH || underBuilding(x, z)) {
            return;
        }
        double edge = ChainedPitLayout.pitEdge(x, z);
        int ground = canvas.ground(x, z);
        if (ground == Integer.MIN_VALUE) {
            return;
        }
        if (r <= edge) {
            cut(x, z, r, edge, ground);
        } else if (ground > NO_GROUND) {
            rim(x, z, r - edge, ground);
        }
    }

    private static boolean underBuilding(int x, int z) {
        return Math.abs(x) <= 10 && z >= ChainedPitLayout.GATE_Z && z < ChainedPitLayout.COURTYARD_FROM_Z
                || Math.abs(x) <= ChainedPitLayout.COURTYARD_HALF_WIDTH && z >= ChainedPitLayout.COURTYARD_FROM_Z
                && z <= ChainedPitLayout.COURTYARD_TO_Z;
    }

    /** A column of the pit: its own blocks are remembered, everything goes, and some of it stays hanging in the air. */
    private void cut(int x, int z, double r, double edge, int ground) {
        boolean land = ground > NO_GROUND;
        BlockState surface = land ? canvas.get(x, ground - 1, z) : of(ModBlocks.CORRUPTED_GRASS_BLOCK);
        BlockState under = land ? solid(x, ground - 3, z, of(ModBlocks.CORRUPTED_DIRT)) : of(ModBlocks.CORRUPTED_DIRT);
        BlockState rock = land ? solid(x, ground - 9, z, under) : of(ModBlocks.CORRUPTED_STONE);
        int top = Math.min(canvas.maxY(), land ? ground + CLEAR_ABOVE : CLEAR_ABOVE);
        for (int y = top; y >= canvas.minY(); y--) {
            if (!canvas.get(x, y, z).isAir()) {
                canvas.air(x, y, z);
            }
        }
        double in = edge - r;
        // The overhanging lip: the top of the land juts out a little, roots and vines under it.
        if (land && in <= 2.5 && ChainedPitLayout.noise(x, z, 4.0, 8) > 0.35 + in * 0.12) {
            int lip = Math.min(ground, ChainedPitLayout.RIM_Y);
            int thick = in < 1.2 ? 3 : 2;
            canvas.place(x, lip - 1, z, corrupted(x, z, surface, 0.75));
            for (int y = lip - 2; y >= lip - thick; y--) {
                canvas.place(x, y, z, under);
            }
            hang(x, lip - thick - 1, z);
        }
        if (in <= 2.8) {
            ledges(x, z, in, under, rock);
            return;
        }
        debris(x, z, r, surface, under, rock);
    }

    /** Shelves of rock left standing out of the wall at a few depths, overgrown, so no face runs straight down. */
    private void ledges(int x, int z, double in, BlockState under, BlockState rock) {
        for (int level = 0; level < 4; level++) {
            double stands = ChainedPitLayout.noise(x + level * 37, z - level * 53, 5.0, 14);
            if (stands < 0.42 + in * 0.14) {
                continue;
            }
            int y = -4 - level * 11 - (int) (ChainedPitLayout.noise(x, z, 9.0, 15 + level) * 6.0);
            int thick = 1 + (int) ((stands - 0.42 - in * 0.14) * 9.0);
            canvas.place(x, y, z, ChainedPitLayout.hash(x, y, z) % 4 == 0 ? of(ModBlocks.CORRUPTED_GRASS_BLOCK) : under);
            for (int n = 1; n < thick; n++) {
                canvas.place(x, y - n, z, rock);
            }
            if (ChainedPitLayout.hash(x, 67 + level, z) % 3 == 0) {
                hang(x, y - thick, z);
            }
        }
    }

    /**
     * The wall's upper part breaks down in ragged steps: the nearer the edge, the lower the ground. Returns the new
     * ground of the column; the cut faces keep the land's own layers.
     */
    private int terrace(int x, int z, double beyond, int ground) {
        double at = beyond + (ChainedPitLayout.noise(x, z, 4.0, 19) - 0.5) * 5.0;
        int drop = at < 1.5 ? 9 : at < 3.5 ? 6 : at < 5.5 ? 3 : at < 7.0 ? 1 : 0;
        if (drop == 0) {
            return ground;
        }
        drop += (int) (ChainedPitLayout.noise(x, z, 3.0, 20) * 3.0) - 1;
        if (drop <= 0) {
            return ground;
        }
        BlockState surface = canvas.get(x, ground - 1, z);
        for (int y = Math.min(canvas.maxY(), ground + CLEAR_ABOVE); y >= ground - drop; y--) {
            if (!canvas.get(x, y, z).isAir()) {
                canvas.air(x, y, z);
            }
        }
        int lower = ground - drop;
        if (TempleCanvas.isGround(canvas.get(x, lower - 1, z))) {
            canvas.place(x, lower - 1, z, corrupted(x, z, surface, 0.7));
        }
        return lower;
    }

    /** Bands of earth and rubble through the wall, tilted and broken, so the rock reads as layers. */
    private void strata(int x, int z, int ground) {
        int wobble = (int) (ChainedPitLayout.noise(x, z, 8.0, 21) * 5.0);
        for (int y = Math.min(ground - 3, canvas.maxY()); y >= Math.max(canvas.minY(), -64); y--) {
            int band = Math.floorMod(y + wobble, 13);
            if ((band <= 1 || band == 6) && TempleCanvas.isGround(canvas.get(x, y, z))) {
                canvas.place(x, y, z, band == 6 ? of(ModBlocks.COBBLED_TIDESTONE) : of(ModBlocks.CORRUPTED_DIRT));
            }
        }
    }

    /** Broken-off pieces: big and level with the land near the edge, smaller and sunk further out over the drop. */
    private void debris(int x, int z, double r, BlockState surface, BlockState under, BlockState rock) {
        double clear = ChainedPitLayout.ARENA_RADIUS + 2.5;
        if (r < clear) {
            return;
        }
        int cellX = Math.floorDiv(x, DEBRIS_CELL);
        int cellZ = Math.floorDiv(z, DEBRIS_CELL);
        for (int i = cellX - 1; i <= cellX + 1; i++) {
            for (int j = cellZ - 1; j <= cellZ + 1; j++) {
                int roll = ChainedPitLayout.hash(i, 41, j);
                if (roll % 100 >= 48) {
                    continue;
                }
                int atX = i * DEBRIS_CELL + roll / 100 % DEBRIS_CELL;
                int atZ = j * DEBRIS_CELL + roll / 700 % DEBRIS_CELL;
                // How near the edge: 1 against the wall, 0 at the arena.
                double near = Math.max(0.0, Math.min(1.0,
                        (Math.hypot(atX, atZ) - clear) / (ChainedPitLayout.pitEdge(atX, atZ) - clear)));
                double radius = 1.2 + near * 2.4 + roll / 4900 % 10 / 10.0;
                double d = Math.hypot(x - atX, z - atZ) + (ChainedPitLayout.noise(x, z, 2.0, 9) - 0.5) * 1.5;
                if (d > radius) {
                    continue;
                }
                int head = (int) Math.round(ChainedPitLayout.RIM_Y - 2 - (1.0 - near) * 14.0 - roll / 49000 % 6);
                int depth = 1 + (int) ((radius - d) * 1.6);
                canvas.place(x, head, z, corrupted(x, z, surface, 1.0 - near));
                for (int n = 1; n <= depth; n++) {
                    canvas.place(x, head - n, z, n <= 2 ? under : n >= 4 ? of(ModBlocks.VOIDSTONE) : rock);
                }
                if (ChainedPitLayout.hash(x, 43, z) % 5 == 0) {
                    hang(x, head - depth - 1, z);
                }
                return;
            }
        }
    }

    /** Under a block: glowing roots, or a vine of the water ring trailing over the drop. */
    private void hang(int x, int from, int z) {
        int roll = ChainedPitLayout.hash(x, 47, z);
        if (roll % 3 == 0) {
            canvas.set(x, from, z, of(ModBlocks.GLOWING_HANGING_ROOTS));
        } else if (roll % 3 == 1) {
            int length = 1 + roll / 3 % 7;
            for (int n = 0; n < length; n++) {
                canvas.set(x, from - n, z, n < length - 1 ? of(ModBlocks.VERDANT_VINE_PLANT) : of(ModBlocks.VERDANT_VINE));
            }
        }
    }

    /** Land beyond the edge: cracks, corruption fading outwards, corrupted rock deep in the wall and the ruins. */
    private void rim(int x, int z, double beyond, int ground) {
        int crack = ChainedPitLayout.fissureDepth(x, z);
        if (crack > 0) {
            for (int y = Math.min(canvas.maxY(), ground + 6); y >= ground - crack; y--) {
                if (!canvas.get(x, y, z).isAir()) {
                    canvas.air(x, y, z);
                }
            }
            int roll = ChainedPitLayout.hash(x, 53, z) % 23;
            canvas.set(x, ground - crack - 1, z, roll == 0 ? of(ModBlocks.STILL_LIGHT)
                    : roll <= 4 ? of(ModBlocks.GLITCH_BLOCK) : of(ModBlocks.VOIDSTONE));
            return;
        }
        ground = terrace(x, z, beyond, ground);
        double near = 1.0 - beyond / CORRUPTION_REACH;
        if (near > 0.0) {
            canvas.place(x, ground - 1, z, corrupted(x, z, canvas.get(x, ground - 1, z), near));
        }
        // Deep in the wall the rock itself has turned.
        if (beyond <= 2.5) {
            strata(x, z, ground);
            for (int y = Math.min(ground - 12, -8); y >= Math.max(canvas.minY(), -64); y--) {
                double deep = Math.min(0.6, (-8 - y) / 60.0);
                if (ChainedPitLayout.noise(x + y * 3, z - y * 2, 4.0, 10) < deep && TempleCanvas.isGround(canvas.get(x, y, z))) {
                    canvas.place(x, y, z, ChainedPitLayout.hash(x, y, z) % 4 == 0 ? of(ModBlocks.VOIDSTONE)
                            : of(ModBlocks.CORRUPTED_STONE));
                }
            }
        }
        ruin(x, z, ground);
    }

    private void ruin(int x, int z, int ground) {
        for (int i = 0; i < RUINS.length; i++) {
            double reach = ChainedPitLayout.PIT_RADIUS + ChainedPitLayout.EDGE_RAGGED * 0.5 + RUINS[i][1];
            int dx = x - (int) Math.round(Math.cos(RUINS[i][0]) * reach);
            int dz = z - (int) Math.round(Math.sin(RUINS[i][0]) * reach);
            if (Math.abs(dx) > 5 || Math.abs(dz) > 5) {
                continue;
            }
            int height = 0;
            if (dx >= 0 && dx <= 1 && dz >= 0 && dz <= 1) {
                // A broken column.
                height = 3 + i % 3 * 2 + ChainedPitLayout.hash(x, 59, z) % 3;
            } else if (i % 2 == 0 && dz == 0 && dx >= -5 && dx < -1) {
                // The drum of it, lying where it fell.
                height = 1;
            } else if (i % 3 == 1 && dx == 4 && dz >= -4 && dz <= 4) {
                // A stub of wall.
                height = (int) (ChainedPitLayout.noise(x, z, 2.0, 11) * 4.0);
            }
            if (height > 0) {
                List<DeferredBlock<?>> stones = List.of(ModBlocks.TIDESTONE_BRICKS, ModBlocks.MOSSY_TIDESTONE,
                        ModBlocks.TIDESTONE_BRICKS, ModBlocks.COBBLED_TIDESTONE);
                for (int y = ground - 2; y < ground + height; y++) {
                    canvas.set(x, y, z, of(stones.get(ChainedPitLayout.hash(x, y, z) % stones.size())));
                }
            }
        }
    }

    /** The land's surface block, or its corrupted self, in patches that grow towards the break. */
    private static BlockState corrupted(int x, int z, BlockState surface, double near) {
        double patch = ChainedPitLayout.noise(x, z, 5.0, 12) * 0.7 + ChainedPitLayout.noise(x, z, 2.0, 13) * 0.3;
        if (patch > near * 0.9) {
            return surface;
        }
        int roll = ChainedPitLayout.hash(x, 61, z) % 17;
        if (near > 0.8 && roll == 0) {
            return of(ModBlocks.GLITCH_BLOCK);
        }
        return roll < 5 ? of(ModBlocks.CORRUPTED_DIRT) : roll < 7 ? of(ModBlocks.CORRUPTED_STONE)
                : of(ModBlocks.CORRUPTED_GRASS_BLOCK);
    }

    private BlockState solid(int x, int y, int z, BlockState otherwise) {
        BlockState found = canvas.get(x, y, z);
        return TempleCanvas.isGround(found) && !found.is(Blocks.BEDROCK) ? found : otherwise;
    }

    private static BlockState of(DeferredBlock<?> block) {
        return block.get().defaultBlockState();
    }
}
