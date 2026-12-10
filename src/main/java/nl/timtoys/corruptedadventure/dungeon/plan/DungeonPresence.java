package nl.timtoys.corruptedadventure.dungeon.plan;

import net.minecraft.core.SectionPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import nl.timtoys.corruptedadventure.dungeon.gen.DungeonPiece;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.temple.SiteSpot;
import nl.timtoys.corruptedadventure.temple.WardenSites;
import nl.timtoys.corruptedadventure.temple.structure.WardenTempleStructure;

/**
 * Whether this world's temple of a kind was generated with its dungeon: an older world, or one generated before the
 * blueprint existed, has none, and then the dungeon runtime stays off. Looks in the temple's structure start (and makes
 * that start if the chunk was never generated, as worldgen would). Server thread.
 */
public final class DungeonPresence {
    private DungeonPresence() {
    }

    public static boolean isGenerated(ServerLevel overworld, WardenKind kind) {
        SiteSpot spot = WardenSites.spot(kind, overworld.getSeed());
        for (Structure structure : overworld.registryAccess().registryOrThrow(Registries.STRUCTURE)) {
            if (structure instanceof WardenTempleStructure temple && temple.kind() == kind) {
                ChunkAccess chunk = overworld.getChunk(SectionPos.blockToSectionCoord(spot.x()),
                        SectionPos.blockToSectionCoord(spot.z()), ChunkStatus.STRUCTURE_STARTS);
                StructureStart start = chunk.getStartForStructure(structure);
                return start != null && start.isValid()
                        && start.getPieces().stream().anyMatch(piece -> piece instanceof DungeonPiece);
            }
        }
        return false;
    }
}
