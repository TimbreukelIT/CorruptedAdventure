package nl.timtoys.corruptedadventure.entity.warden.sun;

import com.google.common.base.Suppliers;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.block.SnowLayerBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.WardenDefinition;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.temple.sun.SunTemple;

/**
 * The Sun Warden's registry entries and its plug into {@link WardenKind#SUN}. Own registers: the dune sand only exists
 * in its arena (no item, no loot).
 */
public final class SunWardenContent {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(CorruptedAdventure.MOD_ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, CorruptedAdventure.MOD_ID);

    /** Phase 2's sliding sand, in snow-like layers; it drags at the feet. */
    public static final DeferredBlock<SnowLayerBlock> DUNE_SAND = BLOCKS.register("dune_sand",
            () -> new SnowLayerBlock(BlockBehaviour.Properties.of().mapColor(MapColor.SAND).replaceable().forceSolidOff()
                    .strength(0.1F).speedFactor(0.65F).noLootTable().sound(SoundType.SAND).pushReaction(PushReaction.DESTROY)
                    .isViewBlocking((state, level, pos) -> false)));

    public static final DeferredHolder<EntityType<?>, EntityType<SunWarden>> SUN_WARDEN = ENTITIES.register("sun_warden",
            () -> EntityType.Builder.<SunWarden>of(SunWarden::new, MobCategory.MONSTER).fireImmune()
                    .sized(3.0F, 11.0F).eyeHeight(9.8F).clientTrackingRange(10).updateInterval(2).build("sun_warden"));

    private SunWardenContent() {
    }

    /** Called from the mod constructor. */
    public static void register(IEventBus modBus) {
        BLOCKS.register(modBus);
        ENTITIES.register(modBus);
        modBus.addListener(SunWardenContent::onAttributes);
        com.google.common.base.Supplier<SunTemple> temple = Suppliers.memoize(SunTemple::new);
        WardenKind.SUN.define(new WardenDefinition(SUN_WARDEN::get, temple::get));
    }

    private static void onAttributes(EntityAttributeCreationEvent event) {
        event.put(SUN_WARDEN.get(), SealWarden.wardenAttributes().build());
    }
}
