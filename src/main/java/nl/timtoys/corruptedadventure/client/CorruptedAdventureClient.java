package nl.timtoys.corruptedadventure.client;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.common.NeoForge;
import nl.timtoys.corruptedadventure.CorruptedAdventure;
import nl.timtoys.corruptedadventure.client.effect.DazzleOverlay;
import nl.timtoys.corruptedadventure.client.ambient.SingingSandAmbience;
import nl.timtoys.corruptedadventure.client.block.SignMaterials;
import nl.timtoys.corruptedadventure.client.dungeon.ClientDungeons;
import nl.timtoys.corruptedadventure.client.entity.EffectArrowRenderer;
import nl.timtoys.corruptedadventure.client.entity.hollow.RiftOmenFlicker;
import nl.timtoys.corruptedadventure.client.entity.hollow.TheHollowRenderer;
import nl.timtoys.corruptedadventure.client.entity.layered.TheLayeredRenderer;
import nl.timtoys.corruptedadventure.client.entity.lostkeeper.KeeperCurrentHandler;
import nl.timtoys.corruptedadventure.client.entity.lostkeeper.KeeperMistFog;
import nl.timtoys.corruptedadventure.client.entity.lostkeeper.TheLostKeeperRenderer;
import nl.timtoys.corruptedadventure.client.entity.risen.TheRisenRenderer;
import nl.timtoys.corruptedadventure.client.entity.unfinished.MemoryShardRenderer;
import nl.timtoys.corruptedadventure.client.entity.unfinished.TheUnfinishedRenderer;
import nl.timtoys.corruptedadventure.client.fluid.ToxicPoolClientExtensions;
import nl.timtoys.corruptedadventure.client.hud.ConditionHudLayer;
import nl.timtoys.corruptedadventure.client.item.ConsumableItemProperties;
import nl.timtoys.corruptedadventure.client.item.LensView;
import nl.timtoys.corruptedadventure.client.network.ConditionSyncHandler;
import nl.timtoys.corruptedadventure.client.network.LensScanHandler;
import nl.timtoys.corruptedadventure.client.network.RingLayoutHandler;
import nl.timtoys.corruptedadventure.client.network.RingWeatherHandler;
import nl.timtoys.corruptedadventure.client.network.VolcanoPlumesHandler;
import nl.timtoys.corruptedadventure.client.network.WindGustHandler;
import nl.timtoys.corruptedadventure.client.particle.AshFlakeParticle;
import nl.timtoys.corruptedadventure.client.particle.BlossomParticle;
import nl.timtoys.corruptedadventure.client.particle.DriftingHazeParticle;
import nl.timtoys.corruptedadventure.client.particle.EmberParticle;
import nl.timtoys.corruptedadventure.client.particle.GlitchSpeckParticle;
import nl.timtoys.corruptedadventure.client.particle.GlowMoteParticle;
import nl.timtoys.corruptedadventure.client.particle.IceGlintParticle;
import nl.timtoys.corruptedadventure.client.particle.RisingBubbleParticle;
import nl.timtoys.corruptedadventure.client.particle.SandGustParticle;
import nl.timtoys.corruptedadventure.client.particle.SteamPuffParticle;
import nl.timtoys.corruptedadventure.client.particle.StillRaindropParticle;
import nl.timtoys.corruptedadventure.client.particle.WaterfallMistParticle;
import nl.timtoys.corruptedadventure.client.weather.ColdBreath;
import nl.timtoys.corruptedadventure.client.weather.LocalStandstill;
import nl.timtoys.corruptedadventure.client.weather.NetherRing4Fog;
import nl.timtoys.corruptedadventure.client.weather.Ring3Ambience;
import nl.timtoys.corruptedadventure.client.weather.Ring4Ambience;
import nl.timtoys.corruptedadventure.client.weather.Ring4Fog;
import nl.timtoys.corruptedadventure.client.weather.Ring4SkyState;
import nl.timtoys.corruptedadventure.client.weather.Ring5ClientAtmosphere;
import nl.timtoys.corruptedadventure.client.weather.RingWeatherClientHooks;
import nl.timtoys.corruptedadventure.client.weather.SunderedFade;
import nl.timtoys.corruptedadventure.client.weather.VolcanoPlumeRenderer;
import nl.timtoys.corruptedadventure.network.ClientboundHandlers;
import nl.timtoys.corruptedadventure.network.ConditionSyncPayload;
import nl.timtoys.corruptedadventure.network.KeeperCurrentPayload;
import nl.timtoys.corruptedadventure.network.KeeperMistPayload;
import nl.timtoys.corruptedadventure.network.LensScanPayload;
import nl.timtoys.corruptedadventure.network.RingLayoutPayload;
import nl.timtoys.corruptedadventure.network.RingWeatherPayload;
import nl.timtoys.corruptedadventure.network.UnfinishedStandstillPayload;
import nl.timtoys.corruptedadventure.client.entity.warden.unbound.UnboundWardenClient;
import nl.timtoys.corruptedadventure.client.warden.ClientWardens;
import nl.timtoys.corruptedadventure.client.entity.warden.ashsworn.AshswornFog;
import nl.timtoys.corruptedadventure.client.entity.warden.ashsworn.AshswornRenderer;
import nl.timtoys.corruptedadventure.client.entity.warden.sun.SunWardenRenderer;
import nl.timtoys.corruptedadventure.client.entity.warden.veil.VeilWardenClient;
import nl.timtoys.corruptedadventure.client.entity.warden.WardenMotionClient;
import nl.timtoys.corruptedadventure.entity.warden.motion.WardenFx;
import nl.timtoys.corruptedadventure.network.VolcanoPlumesPayload;
import nl.timtoys.corruptedadventure.network.WindGustPayload;
import nl.timtoys.corruptedadventure.registry.ModParticleTypes;

/**
 * Client-only entrypoint. Never loaded on a dedicated server.
 * All client code (renderers, fog, sky, weather rendering, particles, screens) lives in this package.
 * Clientbound payload handlers are linked here through {@link ClientboundHandlers}, before any connection exists.
 */
@Mod(value = CorruptedAdventure.MOD_ID, dist = Dist.CLIENT)
public final class CorruptedAdventureClient {
    public CorruptedAdventureClient(IEventBus modEventBus, ModContainer modContainer) {
        CorruptedAdventure.LOGGER.info("The Corrupted Adventure client is loading");
        ClientboundHandlers.set(RingLayoutPayload.TYPE, RingLayoutHandler::handle);
        ClientboundHandlers.set(ConditionSyncPayload.TYPE, ConditionSyncHandler::handle);
        ClientboundHandlers.set(RingWeatherPayload.TYPE, RingWeatherHandler::handle);
        ClientboundHandlers.set(WindGustPayload.TYPE, WindGustHandler::handle);
        ClientboundHandlers.set(VolcanoPlumesPayload.TYPE, VolcanoPlumesHandler::handle);
        ClientboundHandlers.set(LensScanPayload.TYPE, LensScanHandler::handle);
        modEventBus.addListener(ConditionHudLayer::onRegisterGuiLayers);
        modEventBus.addListener(CorruptedAdventureClient::onRegisterParticleProviders);
        modEventBus.addListener(ToxicPoolClientExtensions::onRegisterClientExtensions);
        // ring 5 — B (88): the corrupted signs' materials.
        modEventBus.addListener(SignMaterials::onClientSetup);
        // Phase 2 golf 2 (V): the canteen's sips for its model.
        modEventBus.addListener(ConsumableItemProperties::onClientSetup);
        // Phase 2 golf 3 + 4 and 5 (A): the fire, poison and glitch arrows.
        modEventBus.addListener(EffectArrowRenderer::onRegisterRenderers);
        // Phase 4: The Hollow (GeckoLib).
        modEventBus.addListener(TheHollowRenderer::onRegisterRenderers);
        // Phase 4: The Lost Keeper (GeckoLib) and its mist bank.
        modEventBus.addListener(TheLostKeeperRenderer::onRegisterRenderers);
        ClientboundHandlers.set(KeeperMistPayload.TYPE, KeeperMistFog::handle);
        ClientboundHandlers.set(KeeperCurrentPayload.TYPE, KeeperCurrentHandler::handle);
        // Phase 4 step 2 (A5): the standstill round The Unfinished's arrival.
        ClientboundHandlers.set(UnfinishedStandstillPayload.TYPE, LocalStandstill::handle);
        // Phase 4: The Layered (GeckoLib).
        modEventBus.addListener(TheLayeredRenderer::onRegisterRenderers);
        // Phase 4 step 2: torches gutter near the omen of The Hollow's arrival.
        RiftOmenFlicker.register(NeoForge.EVENT_BUS);
        // Phase 4 (R3): The Risen and its ash walkers.
        modEventBus.addListener(TheRisenRenderer::onRegisterRenderers);
        // Phase 4: The Unfinished (GeckoLib).
        modEventBus.addListener(TheUnfinishedRenderer::onRegisterRenderers);
        modEventBus.addListener(MemoryShardRenderer::onRegisterRenderers);
        // Phase 2 golf 5 (L): the sky glass lens's scope, outlines and damping.
        LensView.register(modEventBus, NeoForge.EVENT_BUS);
        // Phase 4 (I): the white-out of "dazzled".
        DazzleOverlay.register(modEventBus);
        // Phase 4: the shared base of the seal wardens (arena state, placeholder renderer).
        ClientWardens.register(modEventBus);
        modEventBus.addListener(AshswornRenderer::onRegisterRenderers);
        AshswornFog.register(NeoForge.EVENT_BUS);
        // Phase 4 (W2): the Sun Warden.
        modEventBus.addListener(SunWardenRenderer::onRegisterRenderers);
        // W4: The Unbound Warden.
        UnboundWardenClient.register(modEventBus);
        // Seal warden of ring 1 to 2 (W1): its renderer and the mist of phase 2.
        VeilWardenClient.register(modEventBus, NeoForge.EVENT_BUS);
        // Warden motion (MOTION MB-C): keyframe events to shake, dust and particles; head, springs and flinch per pose.
        WardenFx.set(WardenMotionClient.register(NeoForge.EVENT_BUS));
        NeoForge.EVENT_BUS.addListener(ClientRingLayout::onLoggingOut);
        NeoForge.EVENT_BUS.addListener(RingDebugOverlay::onDebugText);
        NeoForge.EVENT_BUS.addListener(SingingSandAmbience::onClientTick);
        // Weather renderers (changes 28, 45, 66, 85): RingWeatherRenderers.register(type, renderer) here.
        RingWeatherClientHooks.registerRing2(modEventBus, NeoForge.EVENT_BUS);
        RingWeatherClientHooks.registerRing3();
        RingWeatherClientHooks.registerRing4();
        RingWeatherClientHooks.registerRing5(modEventBus, NeoForge.EVENT_BUS);
        RingWeatherClientHooks.register(NeoForge.EVENT_BUS);
        // Ring 3 ambience outside the weather (package 50): rumble with camera shake, sparks on the peaks.
        Ring3Ambience.register(NeoForge.EVENT_BUS);
        // Breath in the cold of Nether ring 3 (package 56).
        ColdBreath.register(NeoForge.EVENT_BUS);
        // Smoke plumes above the ring 3 volcanoes the server sends (package 50b).
        VolcanoPlumeRenderer.register(NeoForge.EVENT_BUS);
        // Ring 4 (change 80): day and night, reeds, the silhouette, glitch specks; zone 4→5 to grey after the weather's
        // fog colour; the pulsing fog of Nether ring 4.
        Ring4Ambience.register(NeoForge.EVENT_BUS);
        SunderedFade.register(NeoForge.EVENT_BUS);
        NetherRing4Fog.register(NeoForge.EVENT_BUS);
        // Ring 4 sky and mist (sparring 2026-10-20): camera state per tick, then the fog listeners; dusk, clouds and the
        // sky tint come in through the client mixins.
        Ring4SkyState.register(NeoForge.EVENT_BUS);
        Ring4Fog.register(NeoForge.EVENT_BUS);
        // ring 5 — A (98): sky and fog per band, the glitch fog, echo footsteps, Nether-5's white fog, the silence's and
        // the void meter's client effects.
        Ring5ClientAtmosphere.register(NeoForge.EVENT_BUS);
        // The Lost Keeper's mist (phase 4): registered after the ring fogs, so at the same priority it runs after them.
        KeeperMistFog.register(NeoForge.EVENT_BUS);
        // dungeons (D6): the fog, ambience and mist of the seal dungeons' regions the server sends.
        ClientDungeons.register(NeoForge.EVENT_BUS);
    }

    private static void onRegisterParticleProviders(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(ModParticleTypes.SAND_GUST.get(), SandGustParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.ASH_FLAKE.get(), sprites -> new AshFlakeParticle.Provider(sprites, false));
        event.registerSpriteSet(ModParticleTypes.EMBER.get(), sprites -> new EmberParticle.Provider(sprites, false));
        event.registerSpriteSet(ModParticleTypes.STEAM_PUFF.get(), sprites -> {
            // The volcano plumes (package 50b) share these sprites; the particle engine rebinds them on every reload.
            VolcanoPlumeRenderer.useSprites(sprites);
            return new SteamPuffParticle.Provider(sprites, SteamPuffParticle.STEAM);
        });
        event.registerSpriteSet(ModParticleTypes.DRIFTING_ASH.get(), sprites -> new AshFlakeParticle.Provider(sprites, true));
        event.registerSpriteSet(ModParticleTypes.RISING_EMBER.get(), sprites -> new EmberParticle.Provider(sprites, true));
        event.registerSpriteSet(ModParticleTypes.SULFUR_STEAM.get(),
                sprites -> new SteamPuffParticle.Provider(sprites, SteamPuffParticle.SULFUR_STEAM));
        event.registerSpriteSet(ModParticleTypes.ICE_GLINT.get(), IceGlintParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.WATERFALL_MIST.get(), WaterfallMistParticle.Provider::new);
        // Ring 4 and Nether ring 4 (package 80-0).
        event.registerSpriteSet(ModParticleTypes.WILL_O_WISP.get(),
                sprites -> new GlowMoteParticle.Provider(sprites, GlowMoteParticle.WILL_O_WISP));
        event.registerSpriteSet(ModParticleTypes.FIREFLY.get(),
                sprites -> new GlowMoteParticle.Provider(sprites, GlowMoteParticle.FIREFLY));
        event.registerSpriteSet(ModParticleTypes.BLOSSOM.get(), BlossomParticle.Provider::new);
        event.registerSpriteSet(ModParticleTypes.SWAMP_GAS.get(),
                sprites -> new DriftingHazeParticle.Provider(sprites, DriftingHazeParticle.SWAMP_GAS));
        event.registerSpriteSet(ModParticleTypes.BONE_DUST.get(),
                sprites -> new DriftingHazeParticle.Provider(sprites, DriftingHazeParticle.BONE_DUST));
        event.registerSpriteSet(ModParticleTypes.TOXIC_BUBBLE.get(),
                sprites -> new RisingBubbleParticle.Provider(sprites, RisingBubbleParticle.TOXIC));
        event.registerSpriteSet(ModParticleTypes.UPDRAFT_BUBBLE.get(),
                sprites -> new RisingBubbleParticle.Provider(sprites, RisingBubbleParticle.UPDRAFT));
        event.registerSpriteSet(ModParticleTypes.GLITCH_SPECK.get(),
                sprites -> new GlitchSpeckParticle.Provider(sprites, GlitchSpeckParticle.SPECK));
        // ring 5 — A (98)
        event.registerSpriteSet(ModParticleTypes.VOID_MOTE.get(),
                sprites -> new DriftingHazeParticle.Provider(sprites, DriftingHazeParticle.VOID_MOTE));
        event.registerSpriteSet(ModParticleTypes.GLITCH_PIXEL.get(),
                sprites -> new GlitchSpeckParticle.Provider(sprites, GlitchSpeckParticle.PIXEL));
        event.registerSpriteSet(ModParticleTypes.REVERSE_RAINDROP.get(),
                sprites -> new RisingBubbleParticle.Provider(sprites, RisingBubbleParticle.REVERSE_RAINDROP));
        // Phase 4 step 2 (A5): rain hanging still where The Unfinished passed.
        event.registerSpriteSet(ModParticleTypes.STILL_RAINDROP.get(), StillRaindropParticle.Provider::new);
    }
}
