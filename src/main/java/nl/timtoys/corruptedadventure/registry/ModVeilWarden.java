package nl.timtoys.corruptedadventure.registry;

import com.google.common.base.Suppliers;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityAttributeCreationEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.dungeon.veil.VeilDungeon;
import nl.timtoys.corruptedadventure.entity.warden.SealWarden;
import nl.timtoys.corruptedadventure.entity.warden.WardenDefinition;
import nl.timtoys.corruptedadventure.entity.warden.WardenKind;
import nl.timtoys.corruptedadventure.entity.warden.veil.TheVeilWarden;
import nl.timtoys.corruptedadventure.temple.veil.VeilCloisterDesign;

/** The Veil Warden's entity type, and what plugs it and its temple into {@link WardenKind#VEIL}. */
public final class ModVeilWarden {
    private static final DeferredRegister<EntityType<?>> ENTITY_TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, CorruptedAdventure.MOD_ID);

    public static final DeferredHolder<EntityType<?>, EntityType<TheVeilWarden>> THE_VEIL_WARDEN =
            ENTITY_TYPES.register("the_veil_warden", () -> EntityType.Builder.<TheVeilWarden>of(TheVeilWarden::new, MobCategory.MONSTER)
                    .sized(2.5F, 9.0F).eyeHeight(8.0F).clientTrackingRange(10).updateInterval(1).fireImmune()
                    .build("the_veil_warden"));

    private ModVeilWarden() {
    }

    public static void register(IEventBus modBus) {
        ENTITY_TYPES.register(modBus);
        modBus.addListener(EntityAttributeCreationEvent.class,
                event -> event.put(THE_VEIL_WARDEN.get(), SealWarden.wardenAttributes().build()));
        com.google.common.base.Supplier<VeilCloisterDesign> temple = Suppliers.memoize(VeilCloisterDesign::new);
        WardenKind.VEIL.define(new WardenDefinition(THE_VEIL_WARDEN::get, temple::get));
        // D5: De Onderkerk, the dungeon under the cloister.
        VeilDungeon.register();
    }
}
