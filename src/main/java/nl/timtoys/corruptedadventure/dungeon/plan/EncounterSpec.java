package nl.timtoys.corruptedadventure.dungeon.plan;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A fixed fight: starts when a player enters {@code trigger}, its mobs come from the {@code roster} at {@code spawns}.
 *
 * @param setsFlag the flag turned on when it is cleared, or null
 * @param once     never again once cleared (otherwise back with the section's reset)
 */
public record EncounterSpec(String id, String section, BoundingBox trigger, List<BlockPos> spawns, String roster,
                            int waves, @Nullable String setsFlag, boolean once) {
    public EncounterSpec {
        spawns = List.copyOf(spawns);
    }
}
