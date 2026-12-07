package nl.timtoys.corruptedadventure.temple.blend;

import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;

import java.util.List;

/**
 * Melts a temple into its land: slopes and ledges from the natural ground to the temple in the land's own blocks, a
 * ragged edge, rubble and low growth, and a mask for ruined walls. Make one per {@code build} call and {@link #apply}
 * it; it only touches columns outside the {@link Footprint}, which stay the design's own.
 * <p>
 * The layout's {@code bounds} must hold the whole skirt (at most {@link BlendStyle#maxWidth} plus a third of it for
 * rubble, in x/z, and the land's heights in y); give {@code protect} the temple itself, so the skirt can be dug, and
 * let {@code treeClearance()} reach no further than part of the skirt. Everything is a pure function of seed, position
 * and the column's own natural blocks.
 */
public final class TempleBlend {
    private static final int RUBBLE_CELL = 6;
    private static final int CLEAR_ABOVE = 16;

    /** The temple's height at its edge, as the first free local y, per column (a rim or a raised terrace is fine). */
    @FunctionalInterface
    public interface Edge {
        int height(int x, int z);

        static Edge level(int height) {
            return (x, z) -> height;
        }
    }

    private final TempleCanvas canvas;
    private final Footprint footprint;
    private final Edge edge;
    private final BlendStyle style;
    private final BlendNoise noise;
    private Footprint open = (x, z) -> Double.MAX_VALUE;

    public TempleBlend(TempleCanvas canvas, Footprint footprint, Edge edge, BlendStyle style) {
        this.canvas = canvas;
        this.footprint = footprint;
        this.edge = edge;
        this.style = style;
        this.noise = new BlendNoise(canvas.seed() ^ canvas.site().origin().asLong());
    }

    /** Keeps a way (to a gate) free of drifts, rubble and growth; the slope itself stays. */
    public TempleBlend open(Footprint way) {
        this.open = open.or(way);
        return this;
    }

    /** Shapes, scatters and plants every writable column outside the footprint. */
    public void apply() {
        canvas.columns(this::column);
    }

    /**
     * Carries a temple column down into the ground: from below {@code fromY} until two blocks of ground, at most
     * {@code depth} blocks, so nothing hangs in the air.
     */
    public void foundation(int x, int z, int fromY, int depth, BlockState state) {
        int solid = 0;
        for (int y = fromY - 1; y >= Math.max(canvas.minY(), fromY - depth) && solid < 2; y--) {
            if (TempleCanvas.isGround(canvas.get(x, y, z))) {
                solid++;
            } else {
                solid = 0;
                canvas.set(x, y, z, state);
            }
        }
    }

    /**
     * Takes away all land above a temple column, from {@code fromY} to the sky, so no shelf of a hill hangs over the
     * temple. Ask before writing higher in the column.
     */
    public void clearAbove(int x, int z, int fromY) {
        for (int y = Math.min(canvas.maxY(), canvas.ground(x, z) + CLEAR_ABOVE); y >= fromY; y--) {
            if (!canvas.get(x, y, z).isAir()) {
                canvas.place(x, y, z, Blocks.AIR.defaultBlockState());
            }
        }
    }

    /**
     * The decay mask for outer walls: whether the block at {@code y} of a wall whose top is {@code top} has fallen.
     * Whole breaches and a ragged crown; {@code share} (0 to 1) is how much of the height may be gone.
     */
    public boolean crumbled(int x, int y, int z, int top, int height, double share) {
        double breach = Math.max(0.0, noise.at(x, z, 7.0, 11) * 1.8 - 0.8);
        double ragged = noise.at(x, z, 2.5, 12) * 0.35;
        return top - y < height * share * Math.min(1.0, breach + ragged);
    }

    private void column(int x, int z) {
        double outside = footprint.distance(x, z);
        if (outside <= 0.0) {
            return;
        }
        int natural = canvas.ground(x, z);
        if (natural == Integer.MIN_VALUE || natural - 1 > canvas.maxY() || natural <= canvas.minY()) {
            return;
        }
        boolean way = open.distance(x, z) <= 0.0;
        double drift = way ? 0.0 : noise.at(x, z, 9.0, 1) * (style.bank() + 1) - 0.5;
        int against = edge.height(x, z) + Math.max(0, (int) Math.round(drift));
        double width = BlendProfile.width(style.width(), style.maxWidth(), natural - against, noise.at(x, z, 17.0, 2));
        // A ragged distance, so neither the foot of the slope nor its ledges follow the footprint.
        double distance = BlendProfile.ragged(outside, noise.at(x, z, 11.0, 3), noise.at(x, z, 3.5, 4), natural - against);

        int height = natural;
        if (distance < width) {
            int terrace = noise.at(x, z, 23.0, 5) > 0.35 ? style.terrace() : 1;
            height = BlendProfile.height(distance, width, against, natural, terrace, noise.at(x, z, 13.0, 6));
            if (height - natural > style.maxFill()) {
                return;
            }
            reshape(x, z, natural, height);
            double show = Math.max(0.0, 1.0 - distance / (width * 0.5));
            if (!style.temple().isEmpty() && noise.at(x, z, 3.0, 7) < show * show) {
                canvas.set(x, height - 1, z, pick(style.temple(), x, z, 8));
            }
        }
        if (!way) {
            double fade = Math.max(0.0, 1.0 - outside / (width * 1.3));
            int top = rubble(x, z, height, fade);
            if (top == height) {
                grow(x, z, height, outside, width);
            }
        }
    }

    /** Moves the column's ground from {@code natural} to {@code height}, in its own blocks. */
    private void reshape(int x, int z, int natural, int height) {
        if (height == natural) {
            return;
        }
        BlockState surface = canvas.get(x, natural - 1, z);
        BlockState under = canvas.get(x, natural - 2, z);
        if (!TempleCanvas.isGround(under)) {
            under = surface;
        }
        // Sampled before writing: the rock's own bands, repeated upwards where the column grows. Kept by height, so
        // neighbouring columns of different heights show the same band at the same level.
        BlockState[] bands = new BlockState[8];
        for (int y = natural - 4; y > natural - 4 - bands.length; y--) {
            BlockState found = canvas.get(x, y, z);
            bands[Math.floorMod(y, bands.length)] = TempleCanvas.isGround(found) ? found : under;
        }
        if (height < natural) {
            for (int y = height; y <= Math.min(canvas.maxY(), natural + CLEAR_ABOVE); y++) {
                if (!canvas.get(x, y, z).isAir()) {
                    canvas.place(x, y, z, Blocks.AIR.defaultBlockState());
                }
            }
        } else {
            for (int y = natural - 1; y < height - 1; y++) {
                canvas.place(x, y, z, y >= height - 3 ? under : bands[Math.floorMod(y, bands.length)]);
            }
            for (int y = height; y <= Math.min(canvas.maxY(), height + CLEAR_ABOVE); y++) {
                if (!canvas.get(x, y, z).isAir()) {
                    canvas.place(x, y, z, Blocks.AIR.defaultBlockState());
                }
            }
            // Down into whatever lies hollow under the old surface.
            for (int y = natural - 2; y >= Math.max(canvas.minY(), natural - 6)
                    && !TempleCanvas.isGround(canvas.get(x, y, z)); y--) {
                canvas.place(x, y, z, under);
            }
        }
        canvas.place(x, height - 1, z, surface);
    }

    /** Boulders (a few blocks across, sunk in) and single pieces; returns the first free y above them. */
    private int rubble(int x, int z, int height, double fade) {
        if (style.rubble().isEmpty() || fade <= 0.0) {
            return height;
        }
        int top = height;
        int cellX = Math.floorDiv(x, RUBBLE_CELL);
        int cellZ = Math.floorDiv(z, RUBBLE_CELL);
        for (int i = cellX - 1; i <= cellX + 1; i++) {
            for (int j = cellZ - 1; j <= cellZ + 1; j++) {
                int atX = i * RUBBLE_CELL + (int) (noise.hash(i, j, 20) * RUBBLE_CELL);
                int atZ = j * RUBBLE_CELL + (int) (noise.hash(i, j, 21) * RUBBLE_CELL);
                double near = Math.max(0.0, 1.0 - footprint.distance(atX, atZ) / (style.width() * 1.3));
                if (footprint.distance(atX, atZ) <= 1.0 || noise.hash(i, j, 22) >= style.rubbleDensity() * near) {
                    continue;
                }
                double radius = 0.8 + noise.hash(i, j, 23) * 1.8 * near;
                double inside = radius * radius - (x - atX) * (x - atX) - (z - atZ) * (z - atZ);
                if (inside > 0.0) {
                    int tall = height + Math.max(1, (int) Math.round(Math.sqrt(inside) * 0.8));
                    for (int y = top; y < tall; y++) {
                        canvas.set(x, y, z, style.rubble().get(0));
                    }
                    top = Math.max(top, tall);
                }
            }
        }
        if (top == height && noise.hash(x, z, 24) < style.rubbleDensity() * fade * fade * 0.4) {
            canvas.set(x, height, z, pick(style.rubble(), x, z, 25));
            top = height + 1;
        }
        return top;
    }

    private void grow(int x, int z, int height, double outside, double width) {
        if (outside > width * 1.3) {
            return;
        }
        if (style.snag() != null && noise.hash(x, z, 30) < 0.006) {
            int tall = 1 + (int) (noise.hash(x, z, 31) * 4);
            for (int y = height; y < height + tall; y++) {
                canvas.set(x, y, z, style.snag());
            }
            return;
        }
        // In patches, thickest in the lee of the walls.
        double patch = noise.at(x, z, 6.0, 32) * 2.0 - 0.6 + (outside < 4.0 ? 0.4 : 0.0);
        if (!style.plants().isEmpty() && noise.hash(x, z, 33) < style.plantDensity() * 2.0 * patch) {
            BlockState plant = pick(style.plants(), x, z, 34);
            if (canvas.get(x, height, z).isAir() && canvas.canSurvive(x, height, z, plant)) {
                canvas.set(x, height, z, plant);
            }
        }
    }

    private BlockState pick(List<BlockState> states, int x, int z, int salt) {
        return states.get((int) (noise.hash(x, z, salt) * states.size()));
    }
}
