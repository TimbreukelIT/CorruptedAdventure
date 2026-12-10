package nl.timtoys.corruptedadventure;

import com.mojang.logging.LogUtils;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import nl.timtoys.corruptedadventure.block.LooseSandTrigger;
import nl.timtoys.corruptedadventure.block.ModFlammables;
import nl.timtoys.corruptedadventure.block.ModFlowerPots;
import nl.timtoys.corruptedadventure.block.ModSigns;
import nl.timtoys.corruptedadventure.block.SuckingMudSuffocation;
import nl.timtoys.corruptedadventure.block.SwampGasIgnition;
import nl.timtoys.corruptedadventure.command.CaCommand;
import nl.timtoys.corruptedadventure.condition.ConditionTicker;
import nl.timtoys.corruptedadventure.condition.DebugConditionDriver;
import nl.timtoys.corruptedadventure.condition.PlayerConditions;
import nl.timtoys.corruptedadventure.condition.WaterBottleDrink;
import nl.timtoys.corruptedadventure.config.CommonConfig;
import nl.timtoys.corruptedadventure.config.RingSettingsSnapshot;
import nl.timtoys.corruptedadventure.config.ServerConfig;
import nl.timtoys.corruptedadventure.datagen.DataGenerators;
import nl.timtoys.corruptedadventure.dungeon.plan.DungeonPlans;
import nl.timtoys.corruptedadventure.effect.WeakenedTargeting;
import nl.timtoys.corruptedadventure.entity.hollow.HollowArrival;
import nl.timtoys.corruptedadventure.entity.layered.LayeredArrival;
import nl.timtoys.corruptedadventure.entity.layered.LayeredGrip;
import nl.timtoys.corruptedadventure.entity.lostkeeper.KeeperArrival;
import nl.timtoys.corruptedadventure.entity.lostkeeper.KeeperHoldRules;
import nl.timtoys.corruptedadventure.entity.lostkeeper.KeeperMistTraces;
import nl.timtoys.corruptedadventure.entity.nightmare.NightmareKind;
import nl.timtoys.corruptedadventure.entity.nightmare.director.NightmareDirector;
import nl.timtoys.corruptedadventure.entity.unfinished.UnfinishedArrival;
import nl.timtoys.corruptedadventure.entity.unfinished.UnfinishedTempBlocks;
import nl.timtoys.corruptedadventure.entity.risen.RisenArrival;
import nl.timtoys.corruptedadventure.entity.unfinished.UnfinishedTraces;
import nl.timtoys.corruptedadventure.entity.warden.arena.WardenArenas;
import nl.timtoys.corruptedadventure.entity.warden.sun.SunWardenContent;
import nl.timtoys.corruptedadventure.registry.ModVeilWarden;
import nl.timtoys.corruptedadventure.registry.ModWardens;
import nl.timtoys.corruptedadventure.registry.ModAshsworn;
import nl.timtoys.corruptedadventure.registry.ModUnboundWarden;
import nl.timtoys.corruptedadventure.temple.TempleProtection;
import nl.timtoys.corruptedadventure.temple.WardenSites;
import nl.timtoys.corruptedadventure.entity.risen.RisenAshRain;
import nl.timtoys.corruptedadventure.fluid.ToxicPoolInteractions;
import nl.timtoys.corruptedadventure.item.EffectArrowItem;
import nl.timtoys.corruptedadventure.item.lens.LensWatch;
import nl.timtoys.corruptedadventure.network.ModNetwork;
import nl.timtoys.corruptedadventure.network.RingLayoutSync;
import nl.timtoys.corruptedadventure.registry.ModArmorMaterials;
import nl.timtoys.corruptedadventure.registry.ModAttachments;
import nl.timtoys.corruptedadventure.registry.ModBiomeSources;
import nl.timtoys.corruptedadventure.registry.ModBlocks;
import nl.timtoys.corruptedadventure.registry.ModChunkGenerators;
import nl.timtoys.corruptedadventure.registry.ModCreativeTabs;
import nl.timtoys.corruptedadventure.registry.ModDataComponents;
import nl.timtoys.corruptedadventure.registry.ModDataMaps;
import nl.timtoys.corruptedadventure.registry.ModDensityFunctionTypes;
import nl.timtoys.corruptedadventure.registry.ModDungeonBlocks;
import nl.timtoys.corruptedadventure.registry.ModDungeons;
import nl.timtoys.corruptedadventure.dungeon.runtime.Dungeons;
import nl.timtoys.corruptedadventure.dungeon.encounter.DungeonEncounters;
import nl.timtoys.corruptedadventure.registry.ModEntityTypes;
import nl.timtoys.corruptedadventure.registry.ModCarverTypes;
import nl.timtoys.corruptedadventure.registry.ModFeatures;
import nl.timtoys.corruptedadventure.registry.ModFluidTypes;
import nl.timtoys.corruptedadventure.registry.ModFluids;
import nl.timtoys.corruptedadventure.registry.ModFoliagePlacerTypes;
import nl.timtoys.corruptedadventure.registry.ModItems;
import nl.timtoys.corruptedadventure.registry.ModMobEffects;
import nl.timtoys.corruptedadventure.registry.ModParticleTypes;
import nl.timtoys.corruptedadventure.registry.ModPlacementModifierTypes;
import nl.timtoys.corruptedadventure.registry.ModSoundEvents;
import nl.timtoys.corruptedadventure.registry.ModSurfaceConditions;
import nl.timtoys.corruptedadventure.registry.ModSurfaceRules;
import nl.timtoys.corruptedadventure.registry.ModTreeDecoratorTypes;
import nl.timtoys.corruptedadventure.registry.ModTrunkPlacerTypes;
import nl.timtoys.corruptedadventure.ring.RingLayout;
import nl.timtoys.corruptedadventure.weather.RingWeather;
import nl.timtoys.corruptedadventure.worldgen.biome.BiomeSpawnPlacements;
import nl.timtoys.corruptedadventure.worldgen.biome.Ring3StriderSpawns;
import nl.timtoys.corruptedadventure.worldgen.border.RingWorldBorder;
import nl.timtoys.corruptedadventure.worldgen.chunk.IslandFields;
import nl.timtoys.corruptedadventure.worldgen.chunk.Ring5Fields;
import nl.timtoys.corruptedadventure.worldgen.chunk.WorldgenWarmup;
import nl.timtoys.corruptedadventure.worldgen.densityfunction.Ring4Tunnels;
import org.slf4j.Logger;

/**
 * Common entrypoint. Loaded on both the client and the dedicated server,
 * so it must never reference client-only classes.
 */
@Mod(CorruptedAdventure.MOD_ID)
public final class CorruptedAdventure {
    public static final String MOD_ID = "corruptedadventure";
    public static final Logger LOGGER = LogUtils.getLogger();

    public CorruptedAdventure(IEventBus modEventBus, ModContainer modContainer) {
        // DeferredRegisters and network registration are added per change (see CODEBASE.md).
        LOGGER.info("The Corrupted Adventure is loading");
        modContainer.registerConfig(ModConfig.Type.COMMON, CommonConfig.SPEC);
        modContainer.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        CommonConfig.register(modEventBus);
        ServerConfig.register(modEventBus);
        ModBlocks.register(modEventBus);
        ModItems.register(modEventBus);
        ModEntityTypes.register(modEventBus);
        EffectArrowItem.register(modEventBus);
        ModDataComponents.register(modEventBus);
        ModMobEffects.register(modEventBus);
        ModArmorMaterials.register(modEventBus);
        ModFluidTypes.register(modEventBus);
        ModFluids.register(modEventBus);
        ToxicPoolInteractions.register(modEventBus);
        ModCreativeTabs.register(modEventBus);
        ModFlammables.register(modEventBus);
        ModFlowerPots.register(modEventBus);
        ModSigns.register(modEventBus);
        ModBiomeSources.register(modEventBus);
        BiomeSpawnPlacements.register(modEventBus);
        ModDensityFunctionTypes.register(modEventBus);
        ModChunkGenerators.register(modEventBus);
        ModPlacementModifierTypes.register(modEventBus);
        ModFeatures.register(modEventBus);
        ModCarverTypes.register(modEventBus);
        ModSurfaceConditions.register(modEventBus);
        ModSurfaceRules.register(modEventBus);
        ModTrunkPlacerTypes.register(modEventBus);
        ModFoliagePlacerTypes.register(modEventBus);
        ModTreeDecoratorTypes.register(modEventBus);
        ModSoundEvents.register(modEventBus);
        ModParticleTypes.register(modEventBus);
        ModAttachments.register(modEventBus);
        ModDataMaps.register(modEventBus);
        DataGenerators.register(modEventBus);
        ModNetwork.register(modEventBus);
        RingSettingsSnapshot.register(NeoForge.EVENT_BUS);
        RingLayout.register(NeoForge.EVENT_BUS);
        IslandFields.register(NeoForge.EVENT_BUS);
        Ring5Fields.register(NeoForge.EVENT_BUS);
        WorldgenWarmup.register(NeoForge.EVENT_BUS);
        Ring4Tunnels.register(NeoForge.EVENT_BUS);
        RingWorldBorder.register(NeoForge.EVENT_BUS);
        RingLayoutSync.register(NeoForge.EVENT_BUS);
        CaCommand.register(NeoForge.EVENT_BUS);
        ConditionTicker.register(NeoForge.EVENT_BUS);
        PlayerConditions.register(NeoForge.EVENT_BUS);
        DebugConditionDriver.register(NeoForge.EVENT_BUS);
        WaterBottleDrink.register(NeoForge.EVENT_BUS);
        RingWeather.register(NeoForge.EVENT_BUS);
        LooseSandTrigger.register(NeoForge.EVENT_BUS);
        SwampGasIgnition.register(NeoForge.EVENT_BUS);
        SuckingMudSuffocation.register(NeoForge.EVENT_BUS);
        Ring3StriderSpawns.register(NeoForge.EVENT_BUS);
        // Phase 4 (R3): The Risen's ash layers fall off, break and are knocked off.
        RisenAshRain.register(NeoForge.EVENT_BUS);
        // Phase 2 golf 5 (L): the sky glass lens's scan round a looking player.
        LensWatch.register(NeoForge.EVENT_BUS);
        // Phase 4 (D): the Nightmare director (threat, roaming, arrival, return). Ring streams sign up their arrival here:
        // NightmareKind.X.arrival(new XArrival());
        NightmareDirector.register(NeoForge.EVENT_BUS);
        // Phase 4 step 2 (H1): The Hollow comes through its rift.
        NightmareKind.HOLLOW.arrival(new HollowArrival());
        // Phase 4 step 2 (A2): The Layered comes loose from a canyon wall, or bursts up out of the ground.
        NightmareKind.LAYERED.arrival(new LayeredArrival());
        // Phase 4 step 2 (A3): The Risen dives out of the sky or rises from molten ground.
        NightmareKind.RISEN.arrival(new RisenArrival());
        // Phase 4 step 2 (A4): The Lost Keeper comes out of its mist and leaves wisps of it while it roams.
        NightmareKind.LOST_KEEPER.arrival(new KeeperArrival());
        KeeperMistTraces.register(NeoForge.EVENT_BUS);
        // Phase 4 step 2 (A5): The Unfinished comes with the standstill and climbs out of the torn ground.
        NightmareKind.UNFINISHED.arrival(new UnfinishedArrival());
        // Phase 4 (I): dazzled and stunned mobs take no target.
        WeakenedTargeting.register(NeoForge.EVENT_BUS);
        // Phase 4: a fighter The Lost Keeper holds cannot sneak off.
        KeeperHoldRules.register(NeoForge.EVENT_BUS);
        // Phase 4 (R2): a player in The Layered's beak cannot sneak off.
        LayeredGrip.register(NeoForge.EVENT_BUS);
        // Phase 4 (L5): what The Unfinished unloads or lets lie comes back exactly.
        UnfinishedTempBlocks.register(NeoForge.EVENT_BUS);
        // Phase 4 step 2 (A5): the rain hangs still where The Unfinished roamed.
        UnfinishedTraces.register(NeoForge.EVENT_BUS);
        // Phase 4 seal wardens (shared base): the temples, their arenas and their protection. Each warden stream signs up
        // here: WardenKind.X.define(new WardenDefinition(...));
        ModWardens.register(modEventBus);
        ModAshsworn.register(modEventBus);
        WardenSites.register(NeoForge.EVENT_BUS);
        WardenArenas.register(NeoForge.EVENT_BUS);
        TempleProtection.register(NeoForge.EVENT_BUS);
        // Phase 4 (W2): the Sun Warden and its temple (seal 2).
        SunWardenContent.register(modEventBus);
        // W4: The Unbound Warden and The Chained Pit (boundary 4-5).
        ModUnboundWarden.register(modEventBus);
        // Seal warden of ring 1 to 2 (W1): entity, config-driven fight and the Veil Cloister.
        ModVeilWarden.register(modEventBus);
        // dungeons: the seal dungeon engine (docs/plans/dungeons/D-overzicht.md); one line per stream.
        ModDungeons.register(modEventBus);
        DungeonPlans.register(NeoForge.EVENT_BUS);
        // dungeons (D4): the runtime (state, mechanisms, hearths, protection, sync).
        Dungeons.register(modEventBus, NeoForge.EVENT_BUS);
        // dungeons (D5b): seal hearth, veil lamp, veil mist.
        ModDungeonBlocks.register(modEventBus);
        // dungeons (D7): encounters, rosters, the mistborn rule.
        DungeonEncounters.register(NeoForge.EVENT_BUS);
    }

    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
