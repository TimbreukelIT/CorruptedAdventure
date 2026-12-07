package nl.timtoys.corruptedadventure.entity.warden;

import com.mojang.serialization.Codec;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.BossEvent;
import net.minecraft.world.item.Item;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.config.WardenConfig;
import nl.timtoys.corruptedadventure.registry.ModBlocks;
import nl.timtoys.corruptedadventure.registry.ModItems;
import nl.timtoys.corruptedadventure.temple.TempleDesign;

/**
 * The four seal wardens, one per ring boundary (fase-4-zegelwachters-concept.md). A stream plugs its warden and temple
 * in with {@link #define} from the mod constructor; until then the kind runs on the placeholder.
 */
public enum WardenKind implements StringRepresentable {
    VEIL("the_veil_warden", BossEvent.BossBarColor.WHITE),
    SUN("sun_warden", BossEvent.BossBarColor.YELLOW),
    ASH("ashsworn", BossEvent.BossBarColor.RED),
    UNBOUND("unbound_warden", BossEvent.BossBarColor.GREEN);

    public static final Codec<WardenKind> CODEC = StringRepresentable.fromEnum(WardenKind::values);

    private final String name;
    private final BossEvent.BossBarColor barColor;
    private volatile WardenDefinition definition = WardenDefinition.PLACEHOLDER;

    WardenKind(String name, BossEvent.BossBarColor barColor) {
        this.name = name;
        this.barColor = barColor;
    }

    /** The seal it keeps, 1 (ring 1 to 2) to 4 (ring 4 to 5). */
    public int seal() {
        return ordinal() + 1;
    }

    /** The registry name of its entity: {@code the_veil_warden} and so on. */
    @Override
    public String getSerializedName() {
        return name;
    }

    public static WardenKind byName(String name) {
        for (WardenKind kind : values()) {
            if (kind.name.equals(name)) {
                return kind;
            }
        }
        throw new IllegalArgumentException("Unknown seal warden: " + name);
    }

    public Component title() {
        return Component.translatable("entity.corruptedadventure." + name);
    }

    public BossEvent.BossBarColor barColor() {
        return barColor;
    }

    /** What one pedestal takes: the key material of the Nether ring of its own ring. */
    public Item keyItem() {
        return switch (this) {
            case VEIL -> ModItems.SOUL_CRYSTAL.get();
            case SUN -> ModItems.DEW_CRYSTAL.get();
            case ASH -> ModBlocks.PRIMORDIAL_ICE.get().asItem();
            case UNBOUND -> ModBlocks.SKY_GLASS.get().asItem();
        };
    }

    public WardenConfig config() {
        return ServerConfig.WARDENS.of(this);
    }

    public void define(WardenDefinition definition) {
        this.definition = definition;
    }

    public WardenDefinition definition() {
        return definition;
    }

    public TempleDesign temple() {
        return definition.temple().get();
    }
}
