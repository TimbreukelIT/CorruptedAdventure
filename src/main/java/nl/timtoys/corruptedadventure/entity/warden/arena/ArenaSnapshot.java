package nl.timtoys.corruptedadventure.entity.warden.arena;

import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderGetter;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.AABB;
import nl.timtoys.corruptedadventure.entity.warden.SealPedestalBlock;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Every block of an arena's restore boxes as it was at the awakening, put back exactly after the fight: whatever changed
 * it (the warden, flowing water and lava, falling sand, explosions). Saved with the level, so a restart mid-fight loses
 * nothing.
 */
public final class ArenaSnapshot {
    /** No neighbour updates: fluids and sand stay as they are put. */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** Entities with this tag (a warden's blocks in flight, hazards) are removed at the restore. */
    public static final String TEMPORARY_TAG = "corruptedadventure.warden_temp";

    private record Region(BoundingBox box, List<BlockState> palette, int[] states, Map<BlockPos, CompoundTag> blockEntities) {
    }

    private static final int SCANS_PER_CHANGE = 20;

    private final List<Region> regions;
    // How far a running restore is; not saved: after a restart it starts over, which changes nothing twice.
    private int done;
    private int next;

    private ArenaSnapshot(List<Region> regions) {
        this.regions = regions;
    }

    public static ArenaSnapshot capture(ServerLevel level, List<BoundingBox> boxes) {
        List<Region> regions = new ArrayList<>();
        for (BoundingBox box : boxes) {
            List<BlockState> palette = new ArrayList<>();
            Map<BlockState, Integer> ids = new IdentityHashMap<>();
            int[] states = new int[box.getXSpan() * box.getYSpan() * box.getZSpan()];
            Map<BlockPos, CompoundTag> blockEntities = new LinkedHashMap<>();
            int i = 0;
            for (BlockPos pos : positions(box)) {
                BlockState state = level.getBlockState(pos);
                states[i++] = ids.computeIfAbsent(state, added -> {
                    palette.add(added);
                    return palette.size() - 1;
                });
                if (state.hasBlockEntity()) {
                    BlockEntity blockEntity = level.getBlockEntity(pos);
                    if (blockEntity != null) {
                        blockEntities.put(pos.immutable(), blockEntity.saveWithFullMetadata(level.registryAccess()));
                    }
                }
            }
            regions.add(new Region(box, palette, states, blockEntities));
        }
        return new ArenaSnapshot(regions);
    }

    private static Iterable<BlockPos> positions(BoundingBox box) {
        return BlockPos.betweenClosed(box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ());
    }

    /**
     * Puts blocks back (loading chunks if needed), at most {@code maxChanges} of them and looking at no more than
     * {@code maxChanges * SCANS_PER_CHANGE} positions per call, and removes what the fight left flying. The last boxes (the
     * gates) go first, each box bottom up. True once everything is back; a pedestal comes back empty.
     */
    public boolean restore(ServerLevel level, int maxChanges) {
        int changes = 0;
        long scans = (long) maxChanges * SCANS_PER_CHANGE;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        while (done < regions.size()) {
            Region region = regions.get(regions.size() - 1 - done);
            BoundingBox box = region.box();
            if (next == 0) {
                for (Entity entity : level.getEntitiesOfClass(Entity.class, AABB.of(box),
                        e -> e instanceof FallingBlockEntity || e.getTags().contains(TEMPORARY_TAG))) {
                    entity.discard();
                }
            }
            int width = box.getXSpan();
            int layer = width * box.getZSpan();
            while (next < region.states().length) {
                if (changes >= maxChanges || scans-- <= 0) {
                    return false;
                }
                int x = next % width;
                int z = next % layer / width;
                int y = next / layer;
                next++;
                pos.set(box.minX() + x, box.minY() + y, box.minZ() + z);
                // Captured with x running fastest, then y, then z.
                BlockState saved = region.palette().get(region.states()[x + width * (y + box.getYSpan() * z)]);
                if (saved.getBlock() instanceof SealPedestalBlock) {
                    saved = saved.setValue(SealPedestalBlock.FILLED, false);
                }
                if (level.getBlockState(pos) != saved) {
                    level.setBlock(pos, saved, FLAGS);
                    changes++;
                }
            }
            region.blockEntities().forEach((at, tag) -> {
                BlockEntity blockEntity = level.getBlockEntity(at);
                if (blockEntity != null) {
                    blockEntity.loadWithComponents(tag, level.registryAccess());
                    blockEntity.setChanged();
                }
            });
            done++;
            next = 0;
        }
        done = 0;
        return true;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        ListTag list = new ListTag();
        for (Region region : regions) {
            CompoundTag saved = new CompoundTag();
            BoundingBox box = region.box();
            saved.putIntArray("box", new int[]{box.minX(), box.minY(), box.minZ(), box.maxX(), box.maxY(), box.maxZ()});
            ListTag palette = new ListTag();
            region.palette().forEach(state -> palette.add(NbtUtils.writeBlockState(state)));
            saved.put("palette", palette);
            saved.putIntArray("states", region.states());
            ListTag blockEntities = new ListTag();
            region.blockEntities().forEach((pos, data) -> {
                CompoundTag entry = new CompoundTag();
                entry.putLong("pos", pos.asLong());
                entry.put("data", data);
                blockEntities.add(entry);
            });
            saved.put("blockEntities", blockEntities);
            list.add(saved);
        }
        tag.put("regions", list);
        return tag;
    }

    public static ArenaSnapshot load(CompoundTag tag, HolderLookup.Provider registries) {
        HolderGetter<Block> blocks = registries.lookupOrThrow(Registries.BLOCK);
        List<Region> regions = new ArrayList<>();
        for (Tag element : tag.getList("regions", Tag.TAG_COMPOUND)) {
            CompoundTag saved = (CompoundTag) element;
            int[] box = saved.getIntArray("box");
            List<BlockState> palette = new ArrayList<>();
            for (Tag state : saved.getList("palette", Tag.TAG_COMPOUND)) {
                palette.add(NbtUtils.readBlockState(blocks, (CompoundTag) state));
            }
            Map<BlockPos, CompoundTag> blockEntities = new LinkedHashMap<>();
            for (Tag entry : saved.getList("blockEntities", Tag.TAG_COMPOUND)) {
                CompoundTag data = (CompoundTag) entry;
                blockEntities.put(BlockPos.of(data.getLong("pos")), data.getCompound("data"));
            }
            regions.add(new Region(new BoundingBox(box[0], box[1], box[2], box[3], box[4], box[5]), palette,
                    saved.getIntArray("states"), blockEntities));
        }
        return new ArenaSnapshot(regions);
    }
}
