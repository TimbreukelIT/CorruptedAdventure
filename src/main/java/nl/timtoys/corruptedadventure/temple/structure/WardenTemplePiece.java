package nl.timtoys.corruptedadventure.temple.structure;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.registry.ModWardens;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import org.slf4j.Logger;

/** A whole temple as one structure piece; each chunk it touches asks the design to draw that chunk's part. */
public final class WardenTemplePiece extends StructurePiece {
    private static final Logger LOGGER = LogUtils.getLogger();

    private final WardenKind kind;
    private final WardenSite site;

    public WardenTemplePiece(WardenKind kind, WardenSite site) {
        super(ModWardens.TEMPLE_PIECE.get(), 0, site.world(kind.temple().layout().bounds()));
        this.kind = kind;
        this.site = site;
    }

    public WardenTemplePiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModWardens.TEMPLE_PIECE.get(), tag);
        this.kind = WardenKind.byName(tag.getString("warden"));
        this.site = WardenSite.load(tag.getCompound("site"));
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("warden", kind.getSerializedName());
        tag.put("site", site.save());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        long start = System.nanoTime();
        kind.temple().build(new TempleCanvas(level, site, kind.temple().layout(), box, generator,
                level.getLevel().getChunkSource().randomState()));
        LOGGER.debug("{} temple, chunk {}: {} us", kind.getSerializedName(), chunk, (System.nanoTime() - start) / 1000);
    }
}
