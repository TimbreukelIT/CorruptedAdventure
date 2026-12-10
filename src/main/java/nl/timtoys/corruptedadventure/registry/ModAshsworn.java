package nl.timtoys.corruptedadventure.registry;

import com.google.common.base.Suppliers;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.entity.warden.WardenDefinition;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.ashsworn.AshswornWarden;
import nl.timtoys.corruptedadventure.entity.warden.ashsworn.WetBasaltBlock;
import nl.timtoys.corruptedadventure.temple.ashsworn.AshswornTemple;

/** The registrations of the Ashsworn (seal warden of border 3→4) and its plug into {@link WardenKind#ASH}. */
public final class ModAshsworn {
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, CorruptedAdventure.MOD_ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CorruptedAdventure.MOD_ID);

    /** The plate's hitbox: 3.5 × 11. Tracked from far. */
    public static final DeferredHolder<EntityType<?>, EntityType<AshswornWarden>> ASHSWORN = ENTITY_TYPES.register("ashsworn",
            () -> EntityType.Builder.<AshswornWarden>of(AshswornWarden::new, MobCategory.MONSTER).fireImmune()
                    .sized(3.5F, 11.0F).eyeHeight(10.0F).clientTrackingRange(10).updateInterval(2).build("ashsworn"));
    /**
     * The flooded floor of the Temple of the Broken Spring: basalt under a film of water, slick as ice. Only the fight
     * places it (and takes it away again), so it has no item. The warden himself keeps his grip on it.
     */
    public static final DeferredBlock<Block> WET_BASALT = BLOCKS.register("wet_basalt",
            () -> new WetBasaltBlock(BlockBehaviour.Properties.ofFullCopy(Blocks.SMOOTH_BASALT).friction(0.95F).noLootTable()));

    private ModAshsworn() {
    }

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        BLOCKS.register(modBus);
        modBus.addListener(ModAshsworn::onAttributes);
        com.google.common.base.Supplier<AshswornTemple> temple = Suppliers.memoize(AshswornTemple::new);
        WardenKind.ASH.define(new WardenDefinition(ASHSWORN, temple::get));
    }

    private static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(ASHSWORN.get(), AshswornWarden.createAttributes().build());
    }
}
