package nl.timtoys.corruptedadventure.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.dungeon.gen.DungeonPiece;

/** The registry entries of the dungeon engine. */
public final class ModDungeons {
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, CorruptedAdventure.MOD_ID);

    /** A whole dungeon next to its temple's piece (D1). */
    public static final DeferredHolder<StructurePieceType, StructurePieceType> DUNGEON_PIECE =
            PIECES.register("dungeon", () -> DungeonPiece::new);

    private ModDungeons() {
    }

    public static void register(IEventBus modBus) {
        PIECES.register(modBus);
    }
}
