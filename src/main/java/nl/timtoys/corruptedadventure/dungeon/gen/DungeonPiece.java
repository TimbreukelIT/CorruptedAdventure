package nl.timtoys.corruptedadventure.dungeon.gen;

import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlans;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.registry.ModDungeons;
import nl.timtoys.corruptedadventure.temple.HeightContext;
import nl.timtoys.corruptedadventure.temple.SiteSpot;
import nl.timtoys.corruptedadventure.temple.TempleCanvas;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import org.slf4j.Logger;

import java.util.Optional;

/**
 * A whole dungeon as one structure piece next to its temple's (after it in the start, so it writes last). It keeps only
 * the kind, the blueprint version and the site: the plan comes from {@link DungeonPlans}. A chunk whose plan has
 * another version or site (a blueprint changed under a half generated world) is left alone.
 */
public final class DungeonPiece extends StructurePiece {
    private static final Logger LOGGER = LogUtils.getLogger();

    private final WardenKind kind;
    private final int version;
    private final WardenSite site;

    public DungeonPiece(DungeonPlan plan) {
        super(ModDungeons.DUNGEON_PIECE.get(), 0, plan.site().world(plan.bounds()));
        this.kind = plan.kind();
        this.version = plan.version();
        this.site = plan.site();
    }

    public DungeonPiece(StructurePieceSerializationContext context, CompoundTag tag) {
        super(ModDungeons.DUNGEON_PIECE.get(), tag);
        this.kind = WardenKind.byName(tag.getString("warden"));
        this.version = tag.getInt("version");
        this.site = WardenSite.load(tag.getCompound("site"));
    }

    public WardenKind kind() {
        return kind;
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString("warden", kind.getSerializedName());
        tag.putInt("version", version);
        tag.put("site", site.save());
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structureManager, ChunkGenerator generator,
                            RandomSource random, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        long start = System.nanoTime();
        RandomState randomState = level.getLevel().getChunkSource().randomState();
        SiteSpot spot = new SiteSpot(site.origin().getX(), site.origin().getZ(), site.facing());
        Optional<DungeonPlan> plan = DungeonPlans.plan(kind, level.getSeed(), new HeightContext(spot, generator, randomState, level));
        if (plan.isEmpty() || plan.get().version() != version || !plan.get().site().equals(site)) {
            LOGGER.warn("{} dungeon, chunk {}: no plan of version {} at {}; left alone", kind.getSerializedName(), chunk,
                    version, site.origin());
            return;
        }
        DungeonPlan dungeon = plan.get();
        TempleCanvas canvas = new TempleCanvas(level, site, dungeon.bounds(), box, generator, randomState);
        DungeonBuilder.build(dungeon, canvas, DungeonPlans.style(kind));
        DungeonPlans.blueprint(kind).ifPresent(blueprint -> blueprint.furnish(dungeon, canvas));
        LOGGER.debug("{} dungeon, chunk {}: {} us", kind.getSerializedName(), chunk, (System.nanoTime() - start) / 1000);
    }
}
