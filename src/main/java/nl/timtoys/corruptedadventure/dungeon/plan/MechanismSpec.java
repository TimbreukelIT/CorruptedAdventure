package nl.timtoys.corruptedadventure.dungeon.plan;

import net.minecraft.core.Direction;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

import java.util.List;
import java.util.Map;

/**
 * Something that opens and closes: a gate, a lever, a zone.
 *
 * @param type      the name of its {@code Mechanism} ({@code swap}, {@code lever}, {@code zone}, ...)
 * @param opensWhen open while all these flags are on; empty for a mechanism that sets flags itself
 * @param permanent once open, never closed again
 * @param args      what the type needs besides the box ({@code closed}, {@code open}, ...)
 */
public record MechanismSpec(String id, String type, String section, BoundingBox box, Direction facing,
                            List<String> opensWhen, boolean permanent, Map<String, String> args) {
    public MechanismSpec {
        opensWhen = List.copyOf(opensWhen);
        args = Map.copyOf(args);
    }
}
