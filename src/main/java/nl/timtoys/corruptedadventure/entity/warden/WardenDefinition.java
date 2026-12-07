package nl.timtoys.corruptedadventure.entity.warden;

import com.google.common.base.Suppliers;
import net.minecraft.world.entity.EntityType;
import nl.timtoys.corruptedadventure.registry.ModWardens;
import nl.timtoys.corruptedadventure.temple.TempleDesign;
import nl.timtoys.corruptedadventure.temple.placeholder.PlaceholderTemple;

import java.util.function.Supplier;

/**
 * What a warden stream plugs into its {@link WardenKind}: the entity and the temple. The temple supplier must give the
 * same instance every time ({@code Suppliers.memoize}); it is first asked after the registries are filled.
 */
public record WardenDefinition(Supplier<? extends EntityType<? extends SealWarden>> entity,
                               Supplier<? extends TempleDesign> temple) {
    static final WardenDefinition PLACEHOLDER = placeholder();

    private static WardenDefinition placeholder() {
        com.google.common.base.Supplier<PlaceholderTemple> temple = Suppliers.memoize(PlaceholderTemple::new);
        return new WardenDefinition(() -> ModWardens.DUMMY_WARDEN.get(), temple::get);
    }
}
