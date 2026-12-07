package nl.timtoys.corruptedadventure.registry;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType;
import net.minecraft.world.level.levelgen.structure.placement.StructurePlacementType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.entity.warden.SealPedestalBlock;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.dummy.DummyWarden;
import nl.timtoys.corruptedadventure.temple.structure.WardenSitePlacement;
import nl.timtoys.corruptedadventure.temple.structure.WardenTemplePiece;
import nl.timtoys.corruptedadventure.temple.structure.WardenTempleStructure;

/**
 * The shared registry entries of the seal wardens and their temples. Own registers, so the pedestal stays out of the
 * block datagen (it has no loot and cannot be broken). A warden stream registers its own entity and blocks itself.
 */
public final class ModWardens {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CorruptedAdventure.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(CorruptedAdventure.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, CorruptedAdventure.MOD_ID);
    private static final DeferredRegister<StructureType<?>> STRUCTURES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, CorruptedAdventure.MOD_ID);
    private static final DeferredRegister<StructurePieceType> PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, CorruptedAdventure.MOD_ID);
    private static final DeferredRegister<StructurePlacementType<?>> PLACEMENTS =
            DeferredRegister.create(Registries.STRUCTURE_PLACEMENT, CorruptedAdventure.MOD_ID);

    public static final DeferredBlock<SealPedestalBlock> SEAL_PEDESTAL =
            BLOCKS.registerBlock("seal_pedestal", SealPedestalBlock::new, pedestalProperties());
    public static final DeferredItem<BlockItem> SEAL_PEDESTAL_ITEM = ITEMS.registerSimpleBlockItem(SEAL_PEDESTAL);

    public static final DeferredHolder<EntityType<?>, EntityType<DummyWarden>> DUMMY_WARDEN = ENTITIES.register("warden_dummy",
            () -> EntityType.Builder.<DummyWarden>of(DummyWarden::new, MobCategory.MONSTER).fireImmune()
                    .sized(2.5F, 6.0F).clientTrackingRange(10).build("warden_dummy"));

    public static final DeferredHolder<StructureType<?>, StructureType<WardenTempleStructure>> TEMPLE_STRUCTURE =
            STRUCTURES.register("warden_temple", () -> () -> WardenTempleStructure.CODEC);
    public static final DeferredHolder<StructurePieceType, StructurePieceType> TEMPLE_PIECE =
            PIECES.register("warden_temple", () -> WardenTemplePiece::new);
    public static final DeferredHolder<StructurePlacementType<?>, StructurePlacementType<WardenSitePlacement>> SITE_PLACEMENT =
            PLACEMENTS.register("warden_site", () -> () -> WardenSitePlacement.CODEC);

    private ModWardens() {
    }

    /** Unbreakable in survival and unmoved by pistons; for a temple's own pedestal block too. */
    public static BlockBehaviour.Properties pedestalProperties() {
        return BlockBehaviour.Properties.of().mapColor(MapColor.DEEPSLATE).strength(-1.0F, 3600000.0F).noLootTable()
                .sound(SoundType.DEEPSLATE_BRICKS).pushReaction(PushReaction.BLOCK)
                .lightLevel(state -> state.getValue(SealPedestalBlock.FILLED) ? 12 : 0);
    }

    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        ENTITIES.register(modBus);
        STRUCTURES.register(modBus);
        PIECES.register(modBus);
        PLACEMENTS.register(modBus);
        modBus.addListener(ModWardens::onAttributes);
    }

    private static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(DUMMY_WARDEN.get(), SealWarden.wardenAttributes().build());
    }
}
