package nl.timtoys.corruptedadventure.temple.structure;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.SectionPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.chunk.ChunkGeneratorStructureState;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacement;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.registry.ModWardens;
import nl.timtoys.corruptedadventure.temple.SiteSpot;
import nl.timtoys.corruptedadventure.temple.WardenSites;

import java.util.Optional;

/** Exactly one temple per world: the chunk of {@link WardenSites#spot}. */
public final class WardenSitePlacement extends StructurePlacement {
    public static final MapCodec<WardenSitePlacement> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            WardenKind.CODEC.fieldOf("warden").forGetter(placement -> placement.kind)
    ).apply(instance, WardenSitePlacement::new));

    private final WardenKind kind;

    public WardenSitePlacement(WardenKind kind) {
        super(Vec3i.ZERO, FrequencyReductionMethod.DEFAULT, 1.0F, 0, Optional.empty());
        this.kind = kind;
    }

    @Override
    protected boolean isPlacementChunk(ChunkGeneratorStructureState state, int x, int z) {
        SiteSpot spot = WardenSites.spot(kind, state.getLevelSeed());
        return x == SectionPos.blockToSectionCoord(spot.x()) && z == SectionPos.blockToSectionCoord(spot.z());
    }

    @Override
    public StructurePlacementType<?> type() {
        return ModWardens.SITE_PLACEMENT.get();
    }
}
