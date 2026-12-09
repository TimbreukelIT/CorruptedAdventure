package nl.timtoys.corruptedadventure.temple.structure;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureType;
import nl.timtoys.corruptedadventure.dungeon.gen.DungeonPiece;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlan;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlans;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.registry.ModWardens;
import nl.timtoys.corruptedadventure.temple.HeightContext;
import nl.timtoys.corruptedadventure.temple.WardenSite;
import nl.timtoys.corruptedadventure.temple.WardenSites;
import nl.timtoys.corruptedadventure.worldgen.chunk.RingChunkGenerator;

import java.util.Optional;

/**
 * The temple of one seal warden ({@code data/corruptedadventure/worldgen/structure/}): one piece that asks the kind's
 * {@code TempleDesign} to build. Placed after all features ({@code top_layer_modification}), so nothing grows into it;
 * only in the overworld of a ring world.
 */
public final class WardenTempleStructure extends Structure {
    public static final MapCodec<WardenTempleStructure> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            settingsCodec(instance),
            WardenKind.CODEC.fieldOf("warden").forGetter(structure -> structure.kind)
    ).apply(instance, WardenTempleStructure::new));

    private final WardenKind kind;

    public WardenTempleStructure(StructureSettings settings, WardenKind kind) {
        super(settings);
        this.kind = kind;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (!(context.chunkGenerator() instanceof RingChunkGenerator generator) || !Level.OVERWORLD.equals(generator.dimension())) {
            return Optional.empty();
        }
        WardenSite site = WardenSites.site(kind, context.seed(), generator, context.randomState(), context.heightAccessor());
        // dungeons: the temple's dungeon, when its boundary has a blueprint; it builds after the temple
        Optional<DungeonPlan> dungeon = DungeonPlans.plan(kind, context.seed(), new HeightContext(
                WardenSites.spot(kind, context.seed()), generator, context.randomState(), context.heightAccessor()));
        return Optional.of(new GenerationStub(site.origin(), builder -> {
            builder.addPiece(new WardenTemplePiece(kind, site));
            dungeon.ifPresent(plan -> builder.addPiece(new DungeonPiece(plan)));
        }));
    }

    public WardenKind kind() {
        return kind;
    }

    @Override
    public StructureType<?> type() {
        return ModWardens.TEMPLE_STRUCTURE.get();
    }
}
