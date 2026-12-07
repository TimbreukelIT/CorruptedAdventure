package nl.timtoys.corruptedadventure.client.warden;

import net.minecraft.client.renderer.entity.NoopRenderer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.timtoys.corruptedadventure.network.ClientboundHandlers;
import nl.timtoys.corruptedadventure.network.WardenArenaPayload;
import nl.timtoys.corruptedadventure.registry.ModWardens;

/** The client side of the shared warden base; warden streams register their own renderers next to it. */
public final class ClientWardens {
    private ClientWardens() {
    }

    public static void register(IEventBus modEventBus) {
        ClientboundHandlers.set(WardenArenaPayload.TYPE, ClientWardenArenas::handle);
        NeoForge.EVENT_BUS.addListener(ClientWardenArenas::onLoggingOut);
        modEventBus.addListener((EntityRenderersEvent.RegisterRenderers event) ->
                event.registerEntityRenderer(ModWardens.DUMMY_WARDEN.get(), NoopRenderer::new));
    }
}
