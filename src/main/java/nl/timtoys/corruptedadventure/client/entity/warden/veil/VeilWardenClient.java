package nl.timtoys.corruptedadventure.client.entity.warden.veil;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import nl.timtoys.corruptedadventure.registry.ModVeilWarden;

/** The client side of The Veil Warden: its renderer and the mist of phase 2. */
public final class VeilWardenClient {
    private VeilWardenClient() {
    }

    public static void register(IEventBus modBus, IEventBus gameBus) {
        modBus.addListener(EntityRenderersEvent.RegisterRenderers.class, event ->
                event.registerEntityRenderer(ModVeilWarden.THE_VEIL_WARDEN.get(), VeilWardenRenderer::new));
        VeilMistFog.register(gameBus);
    }
}
