package nl.timtoys.corruptedadventure.dungeon.plan;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.temple.WardenSite;

import java.util.List;
import java.util.Map;

/**
 * One dungeon as it stands in one world: immutable, so worldgen threads, the runtime and tests share it. Every box and
 * position is LOCAL to the temple's {@code site} (as in {@code TempleLayout}); {@code site().world(..)} turns it into
 * world coordinates.
 *
 * @param version      the blueprint's version
 * @param bounds       everything the generator may write, shell included
 * @param protect      nobody breaks or builds here (survival)
 * @param catchVolumes a player falling in here is caught and put back at the last hearth
 * @param marks        named positions: {@code node.<id>} where a node is stood in, ports, spawns of the blueprint
 */
public record DungeonPlan(int version, WardenKind kind, WardenSite site, BoundingBox bounds, List<Element> elements,
                          List<SectionSpec> sections, List<MechanismSpec> mechanisms, List<EncounterSpec> encounters,
                          List<RegionSpec> regions, List<HearthSpec> hearths, List<BoundingBox> protect,
                          List<BoundingBox> catchVolumes, Map<String, BlockPos> marks) {
    public DungeonPlan {
        elements = List.copyOf(elements);
        sections = List.copyOf(sections);
        mechanisms = List.copyOf(mechanisms);
        encounters = List.copyOf(encounters);
        regions = List.copyOf(regions);
        hearths = List.copyOf(hearths);
        protect = List.copyOf(protect);
        catchVolumes = List.copyOf(catchVolumes);
        marks = Map.copyOf(marks);
    }
}
