package nl.timtoys.corruptedadventure.client.entity.warden.unbound;

import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.entity.warden.unbound.UnboundPlate;
import nl.timtoys.corruptedadventure.registry.ModUnboundWarden;
import software.bernie.geckolib.model.DefaultedEntityGeoModel;
import software.bernie.geckolib.renderer.GeoEntityRenderer;
import software.bernie.geckolib.renderer.layer.AutoGlowingGeoLayer;

/** The client side of The Unbound Warden: its renderers, the green fog of the fight and the mist in the pit. */
public final class UnboundWardenClient {
    private UnboundWardenClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) -> {
            event.registerEntityRenderer(ModUnboundWarden.UNBOUND_WARDEN.get(), UnboundWardenRenderer::new);
            event.registerEntityRenderer(ModUnboundWarden.UNBOUND_PLATE.get(), UnboundWardenClient::plateRenderer);
        });
        UnboundPitAtmosphere.register(NeoForge.EVENT_BUS);
    }

    private static GeoEntityRenderer<UnboundPlate> plateRenderer(EntityRendererProvider.Context context) {
        GeoEntityRenderer<UnboundPlate> renderer =
                new GeoEntityRenderer<>(context, new DefaultedEntityGeoModel<>(CorruptedAdventure.id("unbound_plate")));
        renderer.addRenderLayer(new AutoGlowingGeoLayer<>(renderer));
        return renderer;
    }
}
