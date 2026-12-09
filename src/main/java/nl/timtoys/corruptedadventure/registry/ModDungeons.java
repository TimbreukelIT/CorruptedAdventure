package nl.timtoys.corruptedadventure.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.timtoys.corruptedadventure.CorruptedAdventure;

/** The registry entries of the dungeon engine (the dungeon piece type comes with the engine core, D1). */
public final class ModDungeons {
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, CorruptedAdventure.MOD_ID);

    private ModDungeons() {
    }

    public static void register(IEventBus modBus) {
        PIECES.register(modBus);
    }
}
