package nl.timtoys.corruptedadventure.dungeon.plan;

import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.List;

/**
 * The unit of reset: who is inside counts per section, and an empty section is put back.
 *
 * @param zone    where a player counts as inside
 * @param restore what is saved before anything can change and put back at the reset
 */
public record SectionSpec(String id, List<BoundingBox> zone, List<BoundingBox> restore) {
    public SectionSpec {
        zone = List.copyOf(zone);
        restore = List.copyOf(restore);
    }
}
