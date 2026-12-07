package nl.timtoys.corruptedadventure.temple.ashsworn;

import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.BubbleColumnBlock;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.LanternBlock;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import nl.timtoys.corruptedadventure.registry.ModBlocks;

import static nl.timtoys.corruptedadventure.temple.ashsworn.AshswornArenaPlan.*;

/**
 * Builds the Temple of the Broken Spring column by column in its own frame ({@link AshswornArenaPlan}): an open-roofed
 * amphitheatre of cold lava brick and blackened bronze. The floor carries the seal in copper inlay; round it the podium
 * wall with its glowing niches, three ash-strewn tiers of stands and an arcade with a bronze cornice and braziers. The
 * main gate lies between two towers behind a forecourt with a hot spring (ring 3 side); the water gate holds back the
 * weir basin that hangs over the gorge. Deterministic: the same salt gives the same cracks and crumbled stretches.
 */
public final class AshswornTempleShape {
    /** Where the blocks of one column go, in the temple's frame. */
    public interface Sink {
        void set(int u, int y, int w, BlockState state);

        int NO_GROUND = Integer.MIN_VALUE;

        /** The first free y above the natural ground of a column not yet written, or {@link #NO_GROUND}. */
        int ground(int u, int w);

        /** Carries the column from {@code fromY} down to the natural ground. */
        void support(int u, int fromY, int w, BlockState state);
    }

    private static final double SIXTEENTH = Math.PI / 8.0;
    /** Where the colossal kings stand (degrees; the gates are at ±90). */
    private static final double[] COLOSSI = {0.0, 180.0, 45.0, 135.0, 225.0, 315.0};
    private static final int TOWER_INNER = MAIN_GATE_HALF + 2;
    private static final int TOWER_OUTER = MAIN_GATE_HALF + 7;
    private static final int TOWER_HEIGHT = 26;

    private final Sink sink;
    private final AshswornNoise noise;
    private final AshswornSurroundings surroundings;

    public AshswornTempleShape(Sink sink, long salt) {
        this.sink = sink;
        this.noise = new AshswornNoise(salt);
        this.surroundings = new AshswornSurroundings(sink, noise);
    }

    /** Everything the temple has in one column; a pure function of the column and the salt. */
    public void column(int u, int w) {
        double d = Math.sqrt((double) u * u + (double) w * w);
        boolean footprint = true;
        if (d <= RADIUS) {
            floor(u, w, d);
        } else if (w > 0 && Math.abs(u) <= BASIN_HALF && w <= BASIN_END + 1 && d > PODIUM_OUTER) {
            basin(u, w);
        } else if (isTower(u, w)) {
            tower(u, w);
        } else if (d <= WALL_OUTER) {
            surround(u, w, d);
            colossus(u, w);
        } else if (w < 0 && w >= COURT_END && Math.abs(u) <= COURT_HALF) {
            court(u, w);
        } else {
            footprint = false;
            if (Math.hypot(Math.abs(u) - Math.abs(SPRING_U), w - SPRING_W) <= 5.2) {
                hotSpring(u, w);
                drySpring(u, w);
            } else {
                surroundings.column(u, w);
            }
        }
        if (footprint && w <= BASIN_END) {
            for (int y = CLEAR_HEIGHT + 1; y <= CANOPY_HEIGHT; y++) {
                if (!(isTower(u, w) && y <= TOWER_HEIGHT + 5)) {
                    air(u, y, w);
                }
            }
        }
    }

    // ------------------------------------------------------------------------------------------------ floor

    private void floor(int u, int w, double d) {
        sink.set(u, 0, w, paving(u, w, d));
        sink.set(u, -1, w, of(Blocks.BLACKSTONE));
        sink.support(u, -2, w, of(Blocks.BLACKSTONE));
        for (int y = 1; y <= CLEAR_HEIGHT; y++) {
            air(u, y, w);
        }
        if (isPillar(u, w)) {
            pillar(u, w);
        }
    }

    /** The floor's seal: copper rings and eight rays round the dais, a circle round each pedestal, bands of stone. */
    private BlockState paving(int u, int w, double d) {
        if (isDais(u, w)) {
            int ring = Math.max(Math.abs(u), Math.abs(w));
            if (ring == DAIS_HALF) {
                return of(Blocks.WAXED_EXPOSED_CUT_COPPER);
            }
            return of(u == 0 && w == 0 ? Blocks.CHISELED_POLISHED_BLACKSTONE
                    : u == 0 || w == 0 || Math.abs(u) == Math.abs(w) ? Blocks.WAXED_WEATHERED_CUT_COPPER
                    : Blocks.POLISHED_BLACKSTONE);
        }
        if (isChannel(u, w, 2, 1)) {
            // Where the floor will break open: cracked, a faint warning from the start.
            return of(chance(u, 0, w, 0.3) ? Blocks.CRACKED_DEEPSLATE_TILES : Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS);
        }
        for (Cell pedestal : pedestals()) {
            double p = Math.hypot(u - pedestal.u(), w - pedestal.w());
            if (p >= 3.5 && p < 4.5) {
                return of(Blocks.WAXED_WEATHERED_CUT_COPPER);
            }
        }
        if (ring(d, 8.0) || ring(d, RADIUS - 2.0)) {
            return of(chance(u, 0, w, 0.2) ? Blocks.WAXED_WEATHERED_CUT_COPPER : Blocks.WAXED_EXPOSED_CUT_COPPER);
        }
        double angle = Math.atan2(w, u);
        double offRay = Math.abs(Math.IEEEremainder(angle - SIXTEENTH, 2.0 * SIXTEENTH)) * d;
        // A white vein of the corruption has crept in from the broken spring.
        double vein = u - 5.0 - 3.0 * Math.sin(w * 0.45) - 1.5 * Math.sin(w * 1.3);
        if (w > 9 && Math.abs(vein) < 0.6 && !chance(u, 5, w, 0.25)) {
            return of(Blocks.PEARLESCENT_FROGLIGHT);
        }
        if (d > 8.0 && d < RADIUS - 2.0 && offRay < 0.8) {
            return of(Blocks.WAXED_OXIDIZED_CUT_COPPER);
        }
        // Runes on the inner circle.
        if (ring(d, 11.0) && Math.abs(Math.IEEEremainder(angle, SIXTEENTH)) * d < 0.8) {
            return of(Blocks.CHISELED_POLISHED_BLACKSTONE);
        }
        double roll = roll(u, 0, w);
        if (d < 8.0 || d > RADIUS - 6.0) {
            return roll < 0.75 ? mod(ModBlocks.POLISHED_COLD_LAVA.get()) : of(Blocks.POLISHED_BLACKSTONE);
        }
        return roll < 0.55 ? of(Blocks.SMOOTH_BASALT) : roll < 0.85 ? of(Blocks.POLISHED_BASALT) : of(Blocks.BLACKSTONE);
    }

    private static boolean ring(double d, double radius) {
        return d >= radius - 0.5 && d < radius + 0.5;
    }

    private void pillar(int u, int w) {
        Cell middle = null;
        for (Cell p : pillars()) {
            if (Math.abs(u - p.u()) <= 1 && Math.abs(w - p.w()) <= 1) {
                middle = p;
            }
        }
        if (middle == null) {
            return;
        }
        boolean corner = u != middle.u() && w != middle.w();
        boolean centre = u == middle.u() && w == middle.w();
        // Two of the eight have lost their heads.
        double broken = roll(middle.u(), 91, middle.w());
        int height = broken < 0.25 ? PILLAR_HEIGHT - 4 - (int) (broken * 12) - (corner ? 1 : 0) : PILLAR_HEIGHT;
        for (int y = 1; y <= height; y++) {
            BlockState state;
            if (y <= 2 || y >= PILLAR_HEIGHT - 1) {
                state = of(y == 1 || y == PILLAR_HEIGHT ? Blocks.WAXED_EXPOSED_CUT_COPPER : Blocks.WAXED_COPPER_BLOCK);
            } else if (corner) {
                state = mod(ModBlocks.COLD_LAVA_BRICK_WALL.get());
            } else if (y == 8) {
                state = of(Blocks.MAGMA_BLOCK);
            } else {
                state = of(Blocks.POLISHED_BASALT);
            }
            sink.set(u, y, w, state);
        }
        if (centre && height == PILLAR_HEIGHT) {
            sink.set(u, height + 1, w, campfire());
        }
    }

    // ------------------------------------------------------------------------------------------------ surround

    /** Podium wall, the three tiers and the arcade; the two gates and the entrance passage cut through them. */
    private void surround(int u, int w, double d) {
        sink.set(u, 0, w, d > STANDS_OUTER && noise.collapse(u, w) > 0.55 ? brick(u, 0, w) : of(Blocks.POLISHED_BLACKSTONE));
        sink.set(u, -1, w, of(Blocks.BLACKSTONE));
        sink.support(u, -2, w, of(Blocks.BLACKSTONE));
        double angle = Math.atan2(w, u);
        boolean mainPassage = w < 0 && Math.abs(u) <= MAIN_GATE_HALF;
        boolean waterGate = w > 0 && Math.abs(u) <= WATER_GATE_HALF && d <= PODIUM_OUTER;
        boolean jamb = d <= PODIUM_OUTER && (w < 0 && Math.abs(u) <= MAIN_GATE_HALF + 1 && !mainPassage
                || w > 0 && Math.abs(u) <= WATER_GATE_HALF + 1 && !waterGate);
        // The sides of the basin's breach stand just above its water.
        boolean breach = w > 0 && Math.abs(u) <= BASIN_HALF + 1 && d > PODIUM_OUTER;
        int height = surroundHeight(u, w, d, angle);
        if (breach) {
            height = Math.min(height, BASIN_LEVEL + 2);
        }
        for (int y = 1; y <= CLEAR_HEIGHT; y++) {
            BlockState state = null;
            if (mainPassage && y <= MAIN_GATE_HEIGHT - (Math.abs(u) == MAIN_GATE_HALF ? 1 : 0)) {
                state = null;
            } else if (waterGate && y <= WATER_GATE_HEIGHT) {
                state = waterGateBlock(u, y);
            } else if (jamb && y <= WATER_GATE_HEIGHT + 1 || mainPassage && y == MAIN_GATE_HEIGHT + 1
                    || waterGate && y == WATER_GATE_HEIGHT + 1) {
                state = of(y % 3 == 0 ? Blocks.WAXED_COPPER_BLOCK : Blocks.WAXED_EXPOSED_CUT_COPPER);
            } else if (y <= height) {
                state = surroundBlock(u, y, w, d, angle, height);
            } else if (y == height + 1) {
                state = surroundTop(u, w, d, angle, height, breach);
            }
            if (state == null) {
                air(u, y, w);
            } else {
                sink.set(u, y, w, state);
            }
        }
    }

    private int surroundHeight(int u, int w, double d, double angle) {
        if (d <= PODIUM_OUTER) {
            return PODIUM_HEIGHT;
        }
        // The outer ring has fallen in whole stretches; in their heart it is gone, with the upper seats.
        double fall = noise.collapse(u, w);
        if (fall > 0.55 && d > STANDS_OUTER - (fall - 0.55) * 11.0 + 2.0 * (noise.smooth(u, w, 3.0, 87) - 0.5)) {
            // Only jagged stumps of rubble are left, running out to nothing: the ring's outline is bitten open.
            double inward = Math.clamp((WALL_OUTER - d) / 7.0, 0.0, 1.0);
            return (int) (noise.smooth(u, w, 2.5, 88) * 8.0 * inward);
        }
        if (d <= STANDS_OUTER) {
            return PODIUM_HEIGHT + 2 * (1 + (int) ((d - PODIUM_OUTER - 0.01) / 2.0));
        }
        if (fall <= 0.0) {
            return WALL_HEIGHT;
        }
        return WALL_HEIGHT - 1 - (int) Math.round(fall * 10.0 + 2.0 * noise.roll(u, 78, w));
    }

    private BlockState surroundBlock(int u, int y, int w, double d, double angle, int height) {
        // How far (blocks) from the nearest bay's middle, 16 bays round.
        double bay = Math.abs(Math.IEEEremainder(angle - SIXTEENTH / 2.0, SIXTEENTH)) * d;
        if (d <= PODIUM_OUTER) {
            if (y == PODIUM_HEIGHT) {
                return of(Blocks.WAXED_EXPOSED_CUT_COPPER);
            }
            if (d <= RADIUS + 1.0 && bay < 1.2 && (y == 2 || y == 3)) {
                // A glowing niche.
                return of(bay < 0.6 ? Blocks.SHROOMLIGHT : Blocks.MAGMA_BLOCK);
            }
            return crackedBrick(u, y, w, angle, d);
        }
        if (d > STANDS_OUTER) {
            BlockState grown = overgrown(u, y, w);
            if (grown != null) {
                return grown;
            }
        }
        if (d <= STANDS_OUTER) {
            // Seats of polished stone on a body of rubble.
            return y == height ? mod(ModBlocks.POLISHED_COLD_LAVA.get()) : brick(u, y, w);
        }
        boolean pier = Math.abs(Math.IEEEremainder(angle - SIXTEENTH / 2.0, SIXTEENTH)) > SIXTEENTH / 2.0 - 1.1 / d;
        if (y >= WALL_HEIGHT - 1) {
            return of(chance(u, y, w, 0.2) ? Blocks.WAXED_WEATHERED_CUT_COPPER : Blocks.WAXED_EXPOSED_CUT_COPPER);
        }
        if (y == WALL_HEIGHT - 2) {
            return of(chance(u, y, w, 0.5) ? Blocks.MAGMA_BLOCK : Blocks.WAXED_COPPER_BLOCK);
        }
        // Arched openings above the highest tier.
        if (!pier && y >= 13 && y <= 16 - (bay > 1.6 ? 1 : 0) && bay < 2.4) {
            return of(Blocks.AIR);
        }
        if (pier) {
            return y % 6 == 0 ? of(Blocks.WAXED_EXPOSED_CUT_COPPER) : of(Blocks.POLISHED_BASALT);
        }
        return crackedBrick(u, y, w, angle, d);
    }

    /** Moss climbing the outer ring from the gorge, drifts of dead lava from ring 3; null where the stone shows. */
    private BlockState overgrown(int u, int y, int w) {
        boolean green = noise.green(u, w);
        double reach = (green ? 17.0 : 8.0) * noise.smooth(u, w, 6.0, 84) + 2.0;
        if (y > reach + 2.0 * noise.roll(u, y, w)) {
            return null;
        }
        if (!green) {
            return noise.chance(u, y, w, 0.6) ? mod(ModBlocks.COLD_LAVA.get()) : of(Blocks.BASALT);
        }
        return chance(u, y, w, 0.5) ? of(Blocks.MOSS_BLOCK) : mod(ModBlocks.MOSSY_TIDESTONE.get());
    }

    /** What lies or stands on top: ash on the seats, braziers on the piers, lanterns on the podium. */
    private BlockState surroundTop(int u, int w, double d, double angle, int height, boolean breach) {
        if (breach) {
            return null;
        }
        if (d <= PODIUM_OUTER) {
            double lamp = Math.abs(Math.IEEEremainder(angle, SIXTEENTH)) * d;
            return d > PODIUM_OUTER - 1.0 && lamp < 0.5
                    ? Blocks.LANTERN.defaultBlockState().setValue(LanternBlock.HANGING, false) : null;
        }
        if (d <= STANDS_OUTER) {
            if (noise.collapse(u, w) > 0.4 && chance(u, 66, w, 0.45)) {
                // Rubble of the fallen arcade.
                return chance(u, 67, w, 0.5) ? of(Blocks.BASALT) : mod(ModBlocks.COLD_LAVA.get());
            }
            // Fallen stone and drifts of ash on the seats.
            return chance(u, 64, w, 0.03) ? mod(ModBlocks.COLD_LAVA_BRICK_SLAB.get())
                    : chance(u, 61, w, 0.22) ? mod(ModBlocks.ASH_LAYER.get()) : null;
        }
        double brazier = Math.abs(Math.IEEEremainder(angle - SIXTEENTH, 2.0 * SIXTEENTH)) * d;
        if (height == WALL_HEIGHT && brazier < 0.7 && d > STANDS_OUTER + 0.8) {
            return campfire();
        }
        return height < WALL_HEIGHT && chance(u, 62, w, 0.35) ? mod(ModBlocks.ASH_LAYER.get()) : null;
    }

    /** Brick with the fire of the ring showing through: jagged glowing cracks that climb the stone. */
    private BlockState crackedBrick(int u, int y, int w, double angle, double d) {
        double along = angle * d + 2.2 * Math.sin(y * 0.7) + Math.sin(y * 1.9);
        if (Math.abs(Math.IEEEremainder(along, 17.0)) < 0.55 && y > 0 && chance(u, y, w, 0.7)) {
            return of(Blocks.MAGMA_BLOCK);
        }
        return brick(u, y, w);
    }

    /**
     * Six colossal kings of stone stand on the tiers, hands on their swords, looking down at the floor: the wardens who
     * were before. One has lost his head; in the eyes of another the corruption shines white.
     */
    private void colossus(int u, int w) {
        for (int i = 0; i < COLOSSI.length; i++) {
            double angle = COLOSSI[i] * Math.PI / 180.0;
            double r = u * Math.cos(angle) + w * Math.sin(angle);
            int t = (int) Math.round(-u * Math.sin(angle) + w * Math.cos(angle));
            int depth = (int) Math.floor(r - PODIUM_OUTER);
            if (depth < 0 || depth > 4 || Math.abs(t) > 4) {
                continue;
            }
            boolean headless = i == Math.floorMod((int) noise.salt(), COLOSSI.length);
            boolean corrupted = !headless && i == Math.floorMod((int) (noise.salt() >>> 8), COLOSSI.length);
            for (int y = PODIUM_HEIGHT + 1; y <= PODIUM_HEIGHT + 20; y++) {
                BlockState state = colossusBlock(depth, t, y - PODIUM_HEIGHT, headless, corrupted);
                if (state != null) {
                    sink.set(u, y, w, state);
                }
            }
        }
    }

    /** One block of a colossus: {@code depth} from the podium's back (0 faces the arena), {@code t} across, h up. */
    private static BlockState colossusBlock(int depth, int t, int h, boolean headless, boolean corrupted) {
        int a = Math.abs(t);
        BlockState stone = of(Blocks.SMOOTH_BASALT);
        BlockState bronze = of(Blocks.WAXED_EXPOSED_CUT_COPPER);
        if (h <= 3) {
            return h == 3 ? bronze : of(Blocks.POLISHED_BLACKSTONE_BRICKS);
        }
        // The sword, point down before him.
        if (depth == 0) {
            if (h <= 11) {
                return a == 0 ? of(Blocks.POLISHED_DEEPSLATE) : null;
            }
            return h == 12 && a <= 2 || h <= 14 && a == 0 ? bronze : h == 13 && a == 1 ? stone : null;
        }
        if (h <= 9) {
            return depth >= 2 && a >= 1 && a <= 2 ? of(Blocks.POLISHED_BASALT) : null;
        }
        if (h <= 11) {
            return depth >= 2 && a <= 2 ? h == 11 ? bronze : stone : null;
        }
        if (h <= 14) {
            // Chest, with the arms reaching forward to the hilt.
            return depth >= 2 && a <= 2 || a == 3 && (depth >= 1 && h == 13 || depth == 3) ? stone : null;
        }
        if (h <= 16) {
            return depth >= 1 && depth <= 4 && a <= (h == 15 ? 4 : 3) ? h == 15 && a == 4 ? bronze : stone : null;
        }
        if (headless) {
            return h == 17 && depth >= 2 && depth <= 3 && t <= 0 ? stone : null;
        }
        if (h <= 18) {
            if (depth == 2 && h == 18 && a == 1) {
                return of(corrupted ? Blocks.PEARLESCENT_FROGLIGHT : Blocks.SHROOMLIGHT);
            }
            return depth >= 2 && depth <= 3 && a <= 1 ? of(Blocks.POLISHED_BLACKSTONE) : null;
        }
        return h == 19 && depth >= 2 && depth <= 3 && a <= 1 || h == 20 && depth == 2 && a != 0 ? bronze : null;
    }

    /** The water gate: bronze gone green, banded; it holds the basin until it breaks in the third phase. */
    public static BlockState waterGateBlock(int u, int y) {
        if (y % 4 == 0) {
            return of(Blocks.WAXED_WEATHERED_COPPER);
        }
        return of(Math.abs(u) % 3 == 0 ? Blocks.WAXED_WEATHERED_CUT_COPPER : Blocks.WAXED_OXIDIZED_CUT_COPPER);
    }

    // ------------------------------------------------------------------------------------------------ outside

    private static boolean isTower(int u, int w) {
        return w <= -(int) PODIUM_OUTER - 4 && w >= -(int) WALL_OUTER - 2
                && Math.abs(u) >= TOWER_INNER && Math.abs(u) <= TOWER_OUTER;
    }

    /** The two gate towers: bronze bands, a glowing slit to the court, a brazier crown. */
    private void tower(int u, int w) {
        int a = Math.abs(u);
        int front = -(int) WALL_OUTER - 2;
        boolean edge = a == TOWER_INNER || a == TOWER_OUTER || w == front || w == -(int) PODIUM_OUTER - 4;
        boolean corner = (a == TOWER_INNER || a == TOWER_OUTER) && (w == front || w == -(int) PODIUM_OUTER - 4);
        sink.set(u, 0, w, of(Blocks.POLISHED_BLACKSTONE));
        sink.set(u, -1, w, of(Blocks.BLACKSTONE));
        sink.support(u, -2, w, of(Blocks.BLACKSTONE));
        for (int y = 1; y <= TOWER_HEIGHT; y++) {
            BlockState state;
            if (y % 8 == 0 || y == TOWER_HEIGHT) {
                state = of(Blocks.WAXED_EXPOSED_CUT_COPPER);
            } else if (corner) {
                state = of(Blocks.POLISHED_BASALT);
            } else if (w == front && a == (TOWER_INNER + TOWER_OUTER) / 2 && y % 8 >= 2 && y % 8 <= 5) {
                state = of(Blocks.SHROOMLIGHT);
            } else {
                state = brick(u, y, w);
            }
            sink.set(u, y, w, state);
        }
        // The crown: points on the corners and between them, as on the king's helm.
        boolean point = edge && (corner || (a + w & 1) == 0);
        for (int y = TOWER_HEIGHT + 1; y <= TOWER_HEIGHT + 5; y++) {
            int rise = y - TOWER_HEIGHT;
            if (point && rise <= (corner ? 4 : 1)) {
                sink.set(u, y, w, of(corner && rise == 4 ? Blocks.WAXED_COPPER_BLOCK : Blocks.WAXED_EXPOSED_CUT_COPPER));
            } else if (a == (TOWER_INNER + TOWER_OUTER) / 2 && w == front + 3 && rise == 1) {
                sink.set(u, y, w, campfire());
            } else {
                air(u, y, w);
            }
        }
    }

    private void court(int u, int w) {
        boolean edge = Math.abs(u) == COURT_HALF || w == COURT_END && Math.abs(u) > 4;
        BlockState paving = Math.abs(u) <= 2 ? of(Blocks.POLISHED_BLACKSTONE)
                : Math.abs(u) == 3 ? of(Blocks.WAXED_WEATHERED_CUT_COPPER)
                : chance(u, 0, w, 0.25) ? of(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS) : mod(ModBlocks.COLD_LAVA_BRICKS.get());
        sink.set(u, 0, w, paving);
        sink.set(u, -1, w, of(Blocks.BLACKSTONE));
        sink.support(u, -2, w, of(Blocks.BLACKSTONE));
        int low = chance(u, 93, w, 0.3) ? 1 : 2;
        for (int y = 1; y <= CLEAR_HEIGHT; y++) {
            if (edge && y <= low) {
                sink.set(u, y, w, brick(u, y, w));
            } else if (y == 1 && Math.abs(u) > 5 && chance(u, 63, w, 0.12)) {
                sink.set(u, y, w, mod(ModBlocks.ASH_LAYER.get()));
            } else {
                air(u, y, w);
            }
        }
        // Two rows of braziers flank the way in.
        if (Math.abs(u) == 6 && (w == COURT_END + 6 || w == COURT_END + 1)) {
            for (int y = 1; y <= 4; y++) {
                sink.set(u, y, w, of(y == 4 ? Blocks.WAXED_COPPER_BLOCK : Blocks.POLISHED_BASALT));
            }
            sink.set(u, 5, w, campfire());
        }
    }

    private void basin(int u, int w) {
        boolean spill = Math.floorMod(u, 4) == 0 && Math.abs(u) < BASIN_HALF;
        // The blocks are set without updates, so the falling water is placed as it flows.
        BlockState falling = Blocks.WATER.defaultBlockState().setValue(LiquidBlock.LEVEL, 8);
        if (w > BASIN_END) {
            if (spill) {
                for (int y = BASIN_LEVEL; y >= -FALL_DEPTH; y--) {
                    sink.set(u, y, w, falling);
                }
            }
            return;
        }
        boolean side = Math.abs(u) == BASIN_HALF;
        boolean lip = w == BASIN_END;
        sink.set(u, 0, w, of(Blocks.DEEPSLATE_TILES));
        sink.set(u, -1, w, of(Blocks.POLISHED_BLACKSTONE_BRICKS));
        sink.set(u, -2, w, of(Blocks.BLACKSTONE));
        // The basin hangs over the gorge: only a few piers reach down.
        if ((side || Math.abs(u) == 3) && (w == (int) WALL_OUTER || w == BASIN_END - 1)) {
            sink.support(u, -3, w, of(Blocks.POLISHED_BLACKSTONE_BRICKS));
        }
        for (int y = 1; y <= CLEAR_HEIGHT; y++) {
            if (side && y <= BASIN_LEVEL + 2) {
                sink.set(u, y, w, y == BASIN_LEVEL + 2 ? of(Blocks.WAXED_WEATHERED_CUT_COPPER) : brick(u, y, w));
            } else if (y <= BASIN_LEVEL) {
                // Gaps in the lip: the basin spills into the gorge.
                sink.set(u, y, w, lip && !(spill && y == BASIN_LEVEL) ? brick(u, y, w) : of(Blocks.WATER));
            } else {
                air(u, y, w);
            }
        }
    }

    /** The spring he kept, run dry: a cracked basin of pale stone across the court from the hot one. */
    private void drySpring(int u, int w) {
        double d = Math.hypot(u + SPRING_U, w - SPRING_W);
        if (d > 5.2) {
            return;
        }
        sink.support(u, -2, w, of(Blocks.BLACKSTONE));
        boolean rim = d > 3.6;
        sink.set(u, -1, w, of(chance(u, -1, w, 0.4) ? Blocks.CALCITE : Blocks.TUFF));
        sink.set(u, 0, w, rim ? of(Blocks.CALCITE) : of(Blocks.AIR));
        boolean spout = d < 0.8;
        for (int y = 1; y <= 10; y++) {
            if (rim && y == 1 && d < 4.5 && chance(u, 65, w, 0.75)) {
                sink.set(u, y, w, of(Blocks.DIORITE_WALL));
            } else if (spout && y <= 3) {
                sink.set(u, y, w, of(y == 3 ? Blocks.WAXED_WEATHERED_COPPER : Blocks.CALCITE));
            } else {
                air(u, y, w);
            }
        }
        if (spout) {
            sink.set(u, 0, w, of(Blocks.CALCITE));
        }
    }

    /** The hot spring beside the way in: water over magma, bubbling and steaming. */
    private void hotSpring(int u, int w) {
        double d = Math.hypot(u - SPRING_U, w - SPRING_W);
        if (d > 5.2) {
            return;
        }
        boolean pool = d <= 3.4;
        boolean vent = pool && chance(u, -1, w, 0.35);
        sink.set(u, -1, w, of(vent ? Blocks.MAGMA_BLOCK : Blocks.BLACKSTONE));
        sink.support(u, -2, w, of(Blocks.BLACKSTONE));
        sink.set(u, 0, w, !pool ? of(Blocks.CALCITE)
                : vent ? Blocks.BUBBLE_COLUMN.defaultBlockState().setValue(BubbleColumnBlock.DRAG_DOWN, true) : of(Blocks.WATER));
        for (int y = 1; y <= 10; y++) {
            air(u, y, w);
        }
    }

    // ------------------------------------------------------------------------------------------------ blocks

    private void air(int u, int y, int w) {
        sink.set(u, y, w, of(Blocks.AIR));
    }

    private BlockState brick(int u, int y, int w) {
        double roll = roll(u, y, w);
        return roll < 0.6 ? mod(ModBlocks.COLD_LAVA_BRICKS.get())
                : roll < 0.78 ? of(Blocks.POLISHED_BLACKSTONE_BRICKS)
                : roll < 0.9 ? of(Blocks.CRACKED_POLISHED_BLACKSTONE_BRICKS) : mod(ModBlocks.COLD_LAVA.get());
    }

    private static BlockState campfire() {
        return Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true);
    }

    private static BlockState mod(Block block) {
        return block.defaultBlockState();
    }

    private static BlockState of(Block block) {
        return block.defaultBlockState();
    }

    private boolean chance(int u, int y, int w, double chance) {
        return noise.chance(u, y, w, chance);
    }

    private double roll(int u, int y, int w) {
        return noise.roll(u, y, w);
    }
}
