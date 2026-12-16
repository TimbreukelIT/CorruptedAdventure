package nl.timtoys.corruptedadventure.temple;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.RandomizableContainer;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.CarvingMask;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.ImposterProtoChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.XoroshiroRandomSource;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.loot.LootTable;
import org.jetbrains.annotations.Nullable;

/**
 * What a temple generator draws on, in local coordinates: writes outside the clip (the chunk being generated) are
 * dropped, block states turn with the site. Blocks are set without neighbour updates, so what is written stays: give
 * panes, walls and stairs their connections yourself.
 */
public final class TempleCanvas {
    private static final int SURFACE_STEP = 8;
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;

    private final WorldGenLevel level;
    private final WardenSite site;
    private final HeightContext heights;
    private final long seed;
    @Nullable
    private final BoundingBox clip;
    private final BoundingBox localClip;

    /**
     * @param clip world box that may be written (a chunk during worldgen, the whole temple from the command)
     */
    public TempleCanvas(WorldGenLevel level, WardenSite site, TempleLayout layout, BoundingBox clip,
                        ChunkGenerator generator, RandomState random) {
        this(level, site, layout.bounds(), clip, generator, random);
    }

    /**
     * @param localBounds local box that may ever be written (a dungeon's bounds)
     * @param clip        world box that may be written now
     */
    public TempleCanvas(WorldGenLevel level, WardenSite site, BoundingBox localBounds, BoundingBox clip,
                        ChunkGenerator generator, RandomState random) {
        this.level = level;
        this.site = site;
        this.seed = level.getSeed();
        this.heights = new HeightContext(new SiteSpot(site.origin().getX(), site.origin().getZ(), site.facing()),
                generator, random, level);
        BoundingBox bounds = site.world(localBounds);
        int minY = Math.max(Math.max(clip.minY(), bounds.minY()), level.getMinBuildHeight());
        int maxY = Math.min(Math.min(clip.maxY(), bounds.maxY()), level.getMaxBuildHeight() - 1);
        if (clip.intersects(bounds) && minY <= maxY) {
            this.clip = new BoundingBox(Math.max(clip.minX(), bounds.minX()), minY, Math.max(clip.minZ(), bounds.minZ()),
                    Math.min(clip.maxX(), bounds.maxX()), maxY, Math.min(clip.maxZ(), bounds.maxZ()));
            this.localClip = site.local(this.clip);
        } else {
            this.clip = null;
            this.localClip = new BoundingBox(BlockPos.ZERO);
        }
    }

    private TempleCanvas(TempleCanvas whole, @Nullable BoundingBox clip) {
        this.level = whole.level;
        this.site = whole.site;
        this.seed = whole.seed;
        this.heights = whole.heights;
        this.clip = clip;
        this.localClip = clip == null ? new BoundingBox(BlockPos.ZERO) : site.local(clip);
    }

    /**
     * This canvas, writing only where {@code worldBox} overlaps it: one chunk of a build that covers several, so a
     * pass that walks {@link #columns} (a blend) touches each column once, as in worldgen.
     */
    public TempleCanvas within(BoundingBox worldBox) {
        if (clip == null || !clip.intersects(worldBox)) {
            return new TempleCanvas(this, null);
        }
        return new TempleCanvas(this, new BoundingBox(Math.max(clip.minX(), worldBox.minX()),
                Math.max(clip.minY(), worldBox.minY()), Math.max(clip.minZ(), worldBox.minZ()),
                Math.min(clip.maxX(), worldBox.maxX()), Math.min(clip.maxY(), worldBox.maxY()),
                Math.min(clip.maxZ(), worldBox.maxZ())));
    }

    /** One local column. */
    @FunctionalInterface
    public interface Column {
        void accept(int x, int z);
    }

    /** Every local column that may be written now. */
    public void columns(Column column) {
        if (clip == null) {
            return;
        }
        for (int x = localClip.minX(); x <= localClip.maxX(); x++) {
            for (int z = localClip.minZ(); z <= localClip.maxZ(); z++) {
                column.accept(x, z);
            }
        }
    }

    /** The lowest local y that may be written now. */
    public int minY() {
        return localClip.minY();
    }

    public int maxY() {
        return localClip.maxY();
    }

    public void set(int x, int y, int z, BlockState state) {
        BlockPos pos = at(x, y, z);
        if (pos != null) {
            level.setBlock(pos, state.rotate(level, pos, site.rotation()), FLAGS);
        }
    }

    public void air(int x, int y, int z) {
        set(x, y, z, Blocks.AIR.defaultBlockState());
    }

    /** The block there now, as the world has it (not turned back); air outside the clip. */
    public BlockState get(int x, int y, int z) {
        BlockPos pos = at(x, y, z);
        return pos == null ? Blocks.AIR.defaultBlockState() : level.getBlockState(pos);
    }

    /** Fills an inclusive local box. */
    public void fill(int x0, int y0, int z0, int x1, int y1, int z1, BlockState state) {
        if (clip == null) {
            return;
        }
        for (int x = Math.max(Math.min(x0, x1), localClip.minX()); x <= Math.min(Math.max(x0, x1), localClip.maxX()); x++) {
            for (int z = Math.max(Math.min(z0, z1), localClip.minZ()); z <= Math.min(Math.max(z0, z1), localClip.maxZ()); z++) {
                for (int y = Math.max(Math.min(y0, y1), localClip.minY()); y <= Math.min(Math.max(y0, y1), localClip.maxY()); y++) {
                    set(x, y, z, state);
                }
            }
        }
    }

    /** As {@link #set} without turning the state: for blocks taken from the world itself. */
    public void place(int x, int y, int z, BlockState state) {
        BlockPos pos = at(x, y, z);
        if (pos != null) {
            level.setBlock(pos, state, FLAGS);
        }
    }

    /**
     * A container (a chest, a barrel) that fills itself from {@code lootTable} when first opened, its seed from this
     * position of this temple: the same loot in every world of the seed.
     */
    public void lootChest(int x, int y, int z, BlockState state, ResourceKey<LootTable> lootTable) {
        BlockPos pos = at(x, y, z);
        if (pos != null) {
            set(x, y, z, state);
            RandomizableContainer.setBlockEntityLootTable(level, random(x, y, z), pos, lootTable);
        }
    }

    /** The world box that may be written now, or null when nothing may. */
    @Nullable
    public BoundingBox clip() {
        return clip;
    }

    /** Whether a plant or the like can stand there now; false outside the clip. */
    public boolean canSurvive(int x, int y, int z, BlockState state) {
        BlockPos pos = at(x, y, z);
        return pos != null && state.canSurvive(level, pos);
    }

    /**
     * The ground of a local column as it lies in the world now (surface blocks included; trees, plants and fluids do
     * not count), as the first free local y. Cheap, unlike {@link #surface}, but only for a column of this chunk:
     * {@link Integer#MIN_VALUE} outside the clip. Ask before writing in the column.
     */
    public int ground(int x, int z) {
        BlockPos column = site.world(x, 0, z);
        if (clip == null || column.getX() < clip.minX() || column.getX() > clip.maxX()
                || column.getZ() < clip.minZ() || column.getZ() > clip.maxZ()) {
            return Integer.MIN_VALUE;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(column.getX(),
                level.getHeight(Heightmap.Types.OCEAN_FLOOR, column.getX(), column.getZ()) - 1, column.getZ());
        while (pos.getY() > level.getMinBuildHeight() && !isGround(level.getBlockState(pos))) {
            pos.move(Direction.DOWN);
        }
        return pos.getY() + 1 - site.origin().getY();
    }

    /** Whether a local position of a column of this chunk is solid ground ({@link #isGround}), at any height. */
    public boolean groundAt(int x, int y, int z) {
        return isGround(level.getBlockState(site.world(x, y, z)));
    }

    /** Solid terrain: not air, a plant, a fluid, a trunk or a crown. */
    public static boolean isGround(BlockState state) {
        return state.blocksMotion() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES);
    }

    /**
     * About the natural surface of a local column as a local y (the first free one), before anything was built, also
     * outside the chunk being drawn. The generator only answers slowly, so it is asked every {@value #SURFACE_STEP}
     * blocks (remembered for the whole temple) and the rest is interpolated: a block or two off on rough ground. For a
     * column of this chunk use {@link #ground}: exact and cheap.
     */
    public int surface(int x, int z) {
        BlockPos world = site.world(x, 0, z);
        int x0 = Math.floorDiv(world.getX(), SURFACE_STEP) * SURFACE_STEP;
        int z0 = Math.floorDiv(world.getZ(), SURFACE_STEP) * SURFACE_STEP;
        double height = Mth.lerp2((world.getX() - x0) / (double) SURFACE_STEP, (world.getZ() - z0) / (double) SURFACE_STEP,
                sample(x0, z0), sample(x0 + SURFACE_STEP, z0), sample(x0, z0 + SURFACE_STEP),
                sample(x0 + SURFACE_STEP, z0 + SURFACE_STEP));
        return (int) Math.round(height) - site.origin().getY();
    }

    /**
     * The natural floor of a local column of this chunk as a local y (the first free one above solid ground, under water
     * too), from the chunk's worldgen heightmap: the terrain as the noise left it, before features and structures,
     * which no longer update it. Unlike {@link #ground} it does not see a temple's walls or eaves. The carvers still
     * update that heightmap, so where one broke through the surface of the column the floor is unknown, as on a
     * finished chunk, which keeps no such heightmap: {@link Integer#MAX_VALUE}.
     */
    public int naturalFloor(int x, int z) {
        BlockPos world = site.world(x, 0, z);
        ChunkAccess chunk = level.getChunk(world);
        if (!(chunk instanceof ProtoChunk proto) || chunk instanceof ImposterProtoChunk) {
            return Integer.MAX_VALUE;
        }
        int floor = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, world.getX(), world.getZ()) + 1;
        if (floor < chunk.getMinBuildHeight() || floor >= chunk.getMaxBuildHeight()) {
            return Integer.MAX_VALUE;
        }
        for (GenerationStep.Carving step : GenerationStep.Carving.values()) {
            CarvingMask carved = proto.getCarvingMask(step);
            if (carved != null && carved.get(world.getX(), floor, world.getZ())) {
                return Integer.MAX_VALUE;
            }
        }
        return floor - site.origin().getY();
    }

    private int sample(int x, int z) {
        return WardenSites.sampled(heights.random(), Heightmap.Types.WORLD_SURFACE_WG, x, z, () -> heights.surface(x, z));
    }

    /** A random of this position of this temple: the same in every call and every chunk. */
    public RandomSource random(int x, int y, int z) {
        BlockPos world = site.world(x, y, z);
        return new XoroshiroRandomSource(Mth.getSeed(world.getX(), world.getY(), world.getZ()) ^ seed);
    }

    public long seed() {
        return seed;
    }

    public WardenSite site() {
        return site;
    }

    @Nullable
    private BlockPos at(int x, int y, int z) {
        if (clip == null) {
            return null;
        }
        BlockPos world = site.world(x, y, z);
        return clip.isInside(world) ? world : null;
    }
}
