package nl.timtoys.corruptedadventure.dungeon.runtime;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

/**
 * The seal hearth a player last lit (attachment {@code corruptedadventure:dungeon_checkpoint}, kept on death).
 *
 * @param dungeon the dungeon's id (a natural dungeon: its warden kind's name)
 * @param hearth  the {@code HearthSpec} id
 */
public record DungeonCheckpoint(String dungeon, String hearth) {
    public static final DungeonCheckpoint NONE = new DungeonCheckpoint("", "");
    public static final Codec<DungeonCheckpoint> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.STRING.fieldOf("dungeon").forGetter(DungeonCheckpoint::dungeon),
            Codec.STRING.fieldOf("hearth").forGetter(DungeonCheckpoint::hearth)
    ).apply(instance, DungeonCheckpoint::new));

    public boolean isNone() {
        return dungeon.isEmpty();
    }
}
