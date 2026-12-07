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
final class ArenaSnapshot {
    /** No neighbour updates: fluids and sand stay as they are put. */
    private static final int FLAGS = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
    /** Entities with this tag (a warden's blocks in flight, hazards) are removed at the restore. */
    static final String TEMPORARY_TAG = "corruptedadventure.warden_temp";

    private record Region(BoundingBox box, List<BlockState> palette, int[] states, Map<BlockPos, CompoundTag> blockEntities) {
    }

    private final List<Region> regions;

    private ArenaSnapshot(List<Region> regions) {
        this.regions = regions;
    }

    static ArenaSnapshot capture(ServerLevel level, List<BoundingBox> boxes) {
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

    /** Puts every block back (loading chunks if needed) and removes what the fight left flying. */
    void restore(ServerLevel level) {
        for (Region region : regions) {
            AABB area = AABB.of(region.box());
            for (Entity entity : level.getEntitiesOfClass(Entity.class, area,
                    e -> e instanceof FallingBlockEntity || e.getTags().contains(TEMPORARY_TAG))) {
                entity.discard();
            }
            int i = 0;
            for (BlockPos pos : positions(region.box())) {
                BlockState saved = region.palette().get(region.states()[i++]);
                if (level.getBlockState(pos) != saved) {
                    level.setBlock(pos, saved, FLAGS);
                }
            }
            region.blockEntities().forEach((pos, tag) -> {
                BlockEntity blockEntity = level.getBlockEntity(pos);
                if (blockEntity != null) {
                    blockEntity.loadWithComponents(tag, level.registryAccess());
                    blockEntity.setChanged();
                }
            });
        }
    }

    CompoundTag save() {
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

    static ArenaSnapshot load(CompoundTag tag, HolderLookup.Provider registries) {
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
