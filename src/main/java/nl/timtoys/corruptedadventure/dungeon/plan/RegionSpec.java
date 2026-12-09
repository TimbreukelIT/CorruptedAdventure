package nl.timtoys.corruptedadventure.dungeon.plan;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import org.jetbrains.annotations.Nullable;

/** A box with its own fog and ambient sound, synced to the clients nearby. */
public record RegionSpec(String id, BoundingBox box, String fog, float density, @Nullable ResourceLocation ambient) {
}
