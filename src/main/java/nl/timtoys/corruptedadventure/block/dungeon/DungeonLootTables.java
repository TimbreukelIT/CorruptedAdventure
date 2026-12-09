package nl.timtoys.corruptedadventure.block.dungeon;

import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.storage.loot.LootTable;
import nl.timtoys.corruptedadventure.CorruptedAdventure;

/** The chest loot of the seal dungeons (decision 32: small consumables in optional side rooms, from the temple). */
public final class DungeonLootTables {
    /**
     * {@code chests/veil_ossuary}: the chest in the Onderkerk's ossuary. An ordinary chest, rolled once when first opened,
     * so once per world as long as the dungeon reset leaves the chest alone (D5).
     */
    public static final ResourceKey<LootTable> VEIL_OSSUARY =
            ResourceKey.create(Registries.LOOT_TABLE, CorruptedAdventure.id("chests/veil_ossuary"));

    private DungeonLootTables() {
    }
}
