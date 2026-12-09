package nl.timtoys.corruptedadventure.datagen;

import net.minecraft.core.HolderLookup;
import net.minecraft.data.loot.LootTableSubProvider;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.storage.loot.LootPool;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.entries.LootItem;
import net.minecraft.world.level.storage.loot.functions.SetItemCountFunction;
import net.minecraft.world.level.storage.loot.providers.number.UniformGenerator;
import nl.timtoys.corruptedadventure.block.dungeon.DungeonLootTables;

import java.util.function.BiConsumer;

/**
 * The side loot of the seal dungeons (D5b, decision 32): a few placeholder consumables (torches, bread, arrows) until the
 * dungeon items are designed. Registered beside the block loot ({@link ModBlockLootProvider#create}).
 */
final class DungeonChestLoot implements LootTableSubProvider {
    DungeonChestLoot(HolderLookup.Provider registries) {
    }

    @Override
    public void generate(BiConsumer<ResourceKey<LootTable>, LootTable.Builder> output) {
        output.accept(DungeonLootTables.VEIL_OSSUARY, LootTable.lootTable().withPool(LootPool.lootPool()
                .setRolls(UniformGenerator.between(2.0F, 4.0F))
                .add(LootItem.lootTableItem(Items.TORCH).setWeight(10).apply(SetItemCountFunction.setCount(UniformGenerator.between(3.0F, 8.0F))))
                .add(LootItem.lootTableItem(Items.BREAD).setWeight(8).apply(SetItemCountFunction.setCount(UniformGenerator.between(1.0F, 3.0F))))
                .add(LootItem.lootTableItem(Items.ARROW).setWeight(8).apply(SetItemCountFunction.setCount(UniformGenerator.between(4.0F, 12.0F))))));
    }
}
