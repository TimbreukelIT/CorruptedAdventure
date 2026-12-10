package nl.timtoys.corruptedadventure.registry;

import com.google.common.base.Suppliers;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.WardenDefinition;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.unbound.UnboundPitRules;
import nl.timtoys.corruptedadventure.entity.warden.unbound.UnboundPlate;
import nl.timtoys.corruptedadventure.entity.warden.unbound.UnboundWarden;
import nl.timtoys.corruptedadventure.temple.unbound.ChainedPitTemple;

import java.util.function.Supplier;

/** The Unbound Warden (boundary 4-5): its entities, and its place as the warden and temple of its kind. */
public final class ModUnboundWarden {
    private static final DeferredRegister<EntityType<?>> ENTITIES =
            DeferredRegister.create(Registries.ENTITY_TYPE, CorruptedAdventure.MOD_ID);

    /** About eleven blocks; the seal lock on its chest is a part of its own. */
    public static final DeferredHolder<EntityType<?>, EntityType<UnboundWarden>> UNBOUND_WARDEN = ENTITIES.register(
            "unbound_warden", () -> EntityType.Builder.<UnboundWarden>of(UnboundWarden::new, MobCategory.MONSTER)
                    .sized(3.0F, 11.0F).eyeHeight(9.8F).fireImmune().clientTrackingRange(10).updateInterval(2)
                    .build("unbound_warden"));
    public static final DeferredHolder<EntityType<?>, EntityType<UnboundPlate>> UNBOUND_PLATE = ENTITIES.register(
            "unbound_plate", () -> EntityType.Builder.<UnboundPlate>of(UnboundPlate::new, MobCategory.MISC)
                    .sized(1.2F, 1.0F).noSave().noSummon().fireImmune().clientTrackingRange(8).updateInterval(2).build("unbound_plate"));

    private ModUnboundWarden() {
    }

    public static void register(IEventBus modBus) {
        ENTITIES.register(modBus);
        // No blast (TNT, a wind charge) carries him off: he hangs without gravity, so nothing would bring him back.
        modBus.addListener((EntityAttributeCreationEvent event) -> event.put(UNBOUND_WARDEN.get(),
                SealWarden.wardenAttributes().add(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE, 1.0).build()));
        Supplier<ChainedPitTemple> temple = Suppliers.memoize(ChainedPitTemple::new)::get;
        WardenKind.UNBOUND.define(new WardenDefinition(UNBOUND_WARDEN, temple));
        UnboundPitRules.register(NeoForge.EVENT_BUS);
    }
}
