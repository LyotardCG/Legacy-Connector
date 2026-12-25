package org.kylepitcock.legacyconnector.forge;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.packs.PackType;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.common.extensions.IForgeMenuType;
import net.minecraftforge.eventbus.api.EventPriority;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.registries.RegistryObject;
import org.kylepitcock.legacyconnector.core.LegacyLifecycle;
import org.kylepitcock.legacyconnector.core.LegacyMods;
import org.kylepitcock.legacyconnector.core.flags.Flags;
import org.kylepitcock.legacyconnector.core.pack.GeneratedPack;
import org.kylepitcock.legacyconnector.forge.compat.capabilities.RegisterCapabilitiesEvent;
import org.slf4j.Logger;

/**
 * Forge 1.20.1 entry point: the wiring of the NeoForge {@code LegacyConnector} class, minus the parts not ported yet
 * (Beta 1.7.3, translated 1.16.5-1.20.1 mods, Create/Sable/Biolith compat, the dimension tour and the
 * autostop sprint, which needs 1.20.3's tick rate manager).
 */
@Mod(LegacyConnectorForge.MOD_ID)
public final class LegacyConnectorForge {
    public static final String MOD_ID = "legacyconnector";
    private static final Logger LOG = LogUtils.getLogger();

    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(Registries.FEATURE, MOD_ID);
    static {
        FEATURES.register("legacy_worldgen", () -> new org.kylepitcock.legacyconnector.core.worldgen.LegacyWorldGenFeature(NoneFeatureConfiguration.CODEC));
        FEATURES.register("legacy_biome", () -> new org.kylepitcock.legacyconnector.core.worldgen.LegacyBiomeFeature(NoneFeatureConfiguration.CODEC));
        FEATURES.register("legacy_generator", org.kylepitcock.legacyconnector.core.worldgen.LegacyGeneratorFeature::new);
        FEATURES.register("legacy_generator_deep", org.kylepitcock.legacyconnector.core.worldgen.LegacyGeneratorDeepFeature::new);
        FEATURES.register("legacy_worldgen_deep", org.kylepitcock.legacyconnector.v1_7_10.bridge.LegacyDeepWorldGenFeature::new);
    }
    // Mod dimensions (v1_7_10 and v1_12_2 dimension packages) and what legacy generators build, as in the NeoForge entry point. 1.20.1 registries hold Codecs.
    private static final DeferredRegister<com.mojang.serialization.Codec<? extends net.minecraft.world.level.chunk.ChunkGenerator>> CHUNK_GENERATORS =
            DeferredRegister.create(Registries.CHUNK_GENERATOR, MOD_ID);
    private static final DeferredRegister<com.mojang.serialization.Codec<? extends net.minecraft.world.level.biome.BiomeSource>> BIOME_SOURCES =
            DeferredRegister.create(Registries.BIOME_SOURCE, MOD_ID);
    private static final DeferredRegister<net.minecraft.world.level.levelgen.structure.StructureType<?>> STRUCTURE_TYPES =
            DeferredRegister.create(Registries.STRUCTURE_TYPE, MOD_ID);
    private static final DeferredRegister<net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType> STRUCTURE_PIECES =
            DeferredRegister.create(Registries.STRUCTURE_PIECE, MOD_ID);
    static {
        CHUNK_GENERATORS.register("legacy", () -> org.kylepitcock.legacyconnector.v1_7_10.dimension.LegacyChunkGenerator.REGISTERED_CODEC);
        CHUNK_GENERATORS.register("legacy_end", () -> org.kylepitcock.legacyconnector.v1_7_10.dimension.LegacyEndChunkGenerator.REGISTERED_CODEC);
        CHUNK_GENERATORS.register("legacy_1122", () -> org.kylepitcock.legacyconnector.v1_12_2.dimension.LegacyChunkGenerator1122.REGISTERED_CODEC);
        CHUNK_GENERATORS.register("legacy_1122_switch", () -> org.kylepitcock.legacyconnector.v1_12_2.dimension.SwitchGenerator1122.REGISTERED_CODEC);
        BIOME_SOURCES.register("legacy", () -> org.kylepitcock.legacyconnector.v1_7_10.dimension.LegacyBiomeSource.REGISTERED_CODEC);
        BIOME_SOURCES.register("legacy_1122_switch", () -> org.kylepitcock.legacyconnector.v1_12_2.dimension.SwitchBiomeSource1122.REGISTERED_CODEC);
        BIOME_SOURCES.register("legacy_1122", () -> org.kylepitcock.legacyconnector.v1_12_2.dimension.LegacyBiomeSource1122.REGISTERED_CODEC);
        BIOME_SOURCES.register("legacy_layers", () -> org.kylepitcock.legacyconnector.v1_7_10.bridge.LegacyLayeredBiomeSource.REGISTERED_CODEC);
        STRUCTURE_TYPES.register("legacy_generator_structure", () -> {
            net.minecraft.world.level.levelgen.structure.StructureType<org.kylepitcock.legacyconnector.core.worldgen.LegacyGeneratorStructure> t =
                    () -> org.kylepitcock.legacyconnector.core.worldgen.LegacyGeneratorStructure.CODEC;
            org.kylepitcock.legacyconnector.core.worldgen.LegacyGeneratorStructure.TYPE = t;
            return t;
        });
        STRUCTURE_PIECES.register("legacy_marker", () -> {
            net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType.ContextlessType t =
                    org.kylepitcock.legacyconnector.core.worldgen.LegacyMarkerPiece::new;
            org.kylepitcock.legacyconnector.core.worldgen.LegacyMarkerPiece.TYPE = t;
            return t;
        });
    }

    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MOD_ID);
    public static final RegistryObject<MenuType<org.kylepitcock.legacyconnector.v1_7_10.gui.LegacyMenu>> LEGACY_MENU_1_7_10 =
            MENUS.register("legacy_1_7_10", () -> IForgeMenuType.create(org.kylepitcock.legacyconnector.v1_7_10.bridge.GuiBridge::clientMenu));
    public static final RegistryObject<MenuType<org.kylepitcock.legacyconnector.v1_12_2.gui.LegacyMenu1122>> LEGACY_MENU_1_12_2 =
            MENUS.register("legacy_1_12_2", () -> IForgeMenuType.create(org.kylepitcock.legacyconnector.v1_12_2.bridge.GuiBridge1122::clientMenu));

    public LegacyConnectorForge() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        IEventBus game = MinecraftForge.EVENT_BUS;
        LOG.info("Legacy Connector (Forge 1.20.1 port) runtime loaded");
        String switches = Flags.nonDefaultSummary();
        if (!switches.isEmpty()) LOG.info("Legacy Connector switches set to a non-default value: {}", switches);
        org.kylepitcock.legacyconnector.forge.compat.event.TickEvents.install();
        RegisterCapabilitiesEvent.install();
        org.kylepitcock.legacyconnector.core.network.LegacyNetwork.register();
        org.kylepitcock.legacyconnector.forge.compat.event.BlockDropsEvent.install(modBus);
        // what the mixin plugin found during class transforms (it must not load the report classes there)
        org.kylepitcock.legacyconnector.mixinplugin.LegacyMixinPlugin.recordDroppedInjections();
        modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent e) -> org.kylepitcock.legacyconnector.mixinplugin.LegacyMixinPlugin.recordDroppedInjections());
        org.kylepitcock.legacyconnector.v1_7_10.bridge.BreakingTool.register(); // LegacyItems.breakingTool for every block break
        org.kylepitcock.legacyconnector.core.ExitWatchdog.install();
        org.kylepitcock.legacyconnector.core.scripts.LegacyScripts.register(); // legacy pack scripts as data pack recipes and tags

        org.kylepitcock.legacyconnector.core.DirectMemoryGuard.start();
        org.kylepitcock.legacyconnector.core.LegacyLogFilter.install();
        org.kylepitcock.legacyconnector.core.EntityCensus.register();
        org.kylepitcock.legacyconnector.core.RecipeSyncGuard.register();
        org.kylepitcock.legacyconnector.core.problems.LegacyProblems.register(modBus);
        org.kylepitcock.legacyconnector.core.LegacyCrashInfo.register();
        org.kylepitcock.legacyconnector.core.SelfTestWatchdogGuard.register();
        LegacyMods.registerPlatform(new org.kylepitcock.legacyconnector.v1_7_10.Platform1710());
        LegacyMods.registerPlatform(new org.kylepitcock.legacyconnector.v1_12_2.Platform1122());
        org.kylepitcock.legacyconnector.v1_12_2.bridge.ChunkCapabilities1122.register(modBus);

        org.kylepitcock.legacyconnector.core.recipe.OversizedCraftingRecipe.REGISTER.register(modBus);
        org.kylepitcock.legacyconnector.core.recipe.StrictShapedRecipe.REGISTER.register(modBus);
        org.kylepitcock.legacyconnector.v1_7_10.adapter.LegacyCraftingRecipe.REGISTER.register(modBus);
        org.kylepitcock.legacyconnector.v1_12_2.adapter.LegacyRecipes1122.register(modBus);
        org.kylepitcock.legacyconnector.v1_7_10.adapter.LegacyShapedCraftingRecipe.SERIALIZER.getId(); // class init registers the serializer
        org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodChestLoot.SERIALIZER.getId(); // class init adds the serializer to the register
        org.kylepitcock.legacyconnector.v1_7_10.bridge.LegacyFishingLoot.REGISTER.register(modBus);
        org.kylepitcock.legacyconnector.core.emulation.LegacyEmulationLoot.REGISTER.register(modBus);
        // legacy scripts (MineTweaker / CraftTweaker through KubeJS): recipes with remainders, script ingredients, loot, item properties,
        // entity drops and tooltips
        org.kylepitcock.legacyconnector.core.scripts.ScriptCraftingRecipe.register(modBus);
        modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent e) -> e.enqueueWork(org.kylepitcock.legacyconnector.core.scripts.ScriptItemProperties::apply));
        game.addListener(org.kylepitcock.legacyconnector.core.scripts.ScriptEntityDrops::onLivingDrops);
        game.addListener(org.kylepitcock.legacyconnector.core.scripts.ScriptTooltips::onDatapackSync);
        if (FMLEnvironment.dist.isClient()) org.kylepitcock.legacyconnector.core.client.ScriptTooltipsClient.register();
        modBus.addListener(org.kylepitcock.legacyconnector.core.emulation.LegacyEmulation::onBuildTab);
        // messages Forge 1.20.1 mods send to legacy mods, delivered at Forge's IMC phase
        modBus.addListener(org.kylepitcock.legacyconnector.core.crossversion.CrossImc::deliverModern);
        org.kylepitcock.legacyconnector.core.emulation.LegacyEmulation.init();
        // legacy chunk loader tickets (ForgeChunkManager, all versions) are forced chunks of Forge's own manager
        org.kylepitcock.legacyconnector.core.LegacyChunkLoading.init();
        FEATURES.register(modBus);
        CHUNK_GENERATORS.register(modBus);
        BIOME_SOURCES.register(modBus);
        STRUCTURE_TYPES.register(modBus);
        STRUCTURE_PIECES.register(modBus);
        // vanilla's trigger map is a plain registry on 1.20.1 (no TRIGGER_TYPE registry)
        net.minecraft.advancements.CriteriaTriggers.register(org.kylepitcock.legacyconnector.v1_12_2.advancement.LegacyTrigger1122.INSTANCE);
        modBus.addListener(org.kylepitcock.legacyconnector.core.worldgen.BiomePlacement::onCommonSetup);
        modBus.addListener(org.kylepitcock.legacyconnector.v1_7_10.entity.LegacyHosts::onAttributeCreation);
        modBus.addListener(org.kylepitcock.legacyconnector.v1_12_2.entity.Hosts1122::onAttributeCreation);
        modBus.addListener(org.kylepitcock.legacyconnector.v1_7_10.entity.LegacyHosts::onSpawnPlacements);
        modBus.addListener(org.kylepitcock.legacyconnector.v1_12_2.entity.Hosts1122::onSpawnPlacements);
        MENUS.register(modBus);
        modBus.addListener((RegisterEvent e) -> {
            if (e.getRegistryKey().equals(Registries.MENU)) {
                org.kylepitcock.legacyconnector.v1_7_10.bridge.GuiBridge.setMenuType(LEGACY_MENU_1_7_10.get());
                org.kylepitcock.legacyconnector.v1_12_2.bridge.GuiBridge1122.setMenuType(LEGACY_MENU_1_12_2.get());
            }
        });
        // block entity types exist by common setup; the providers attach to block entities created afterwards
        modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent e) -> e.enqueueWork(LegacyConnectorForge::registerCapabilities));
        // 1.21: ItemBridge::onModifyDefaultComponents (mod bus); Forge 1.20.1 sets the fields once registration is over
        modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent e) -> e.enqueueWork(org.kylepitcock.legacyconnector.v1_7_10.bridge.ItemBridge::lateDurability));
        // shortcut: the config screen is not ported.
        if (FMLEnvironment.dist.isClient()) org.kylepitcock.legacyconnector.v1_7_10.client.Client1710.register(modBus);
        if (FMLEnvironment.dist.isClient()) org.kylepitcock.legacyconnector.v1_12_2.client.Client1122.register(modBus);
        if (FMLEnvironment.dist.isClient()) org.kylepitcock.legacyconnector.core.pack.ModernizedTextures.register();
        if (FMLEnvironment.dist.isClient()) org.kylepitcock.legacyconnector.core.client.StitchedAtlases.register(modBus);
        // a client freeze longer than legacyconnector.frameStallMs is logged with the render and server thread stacks
        if (FMLEnvironment.dist.isClient()) org.kylepitcock.legacyconnector.core.client.FrameStallLog.register();
        if (FMLEnvironment.dist.isClient()) org.kylepitcock.legacyconnector.client.LegacyConnectorClient.register();
        // LOWEST: legacy loading runs after every modern mod registered its own entries for that registry.
        modBus.addListener(EventPriority.LOWEST, LegacyLifecycle::onRegister);
        modBus.addListener(LegacyLifecycle::onCommonSetup);
        modBus.addListener(LegacyLifecycle::onLoadComplete);
        modBus.addListener(LegacyLifecycle::onInterModEnqueue);
        // per-mod work that hooks the game itself (compat/mods)
        org.kylepitcock.legacyconnector.compat.mods.ModHooks.install();
        // library bridges under compat/ (generated pack parts, capabilities, client hooks)
        org.kylepitcock.legacyconnector.compat.LibraryCompat.init(modBus);
        modBus.addListener(GeneratedPack::onAddPackFinders);
        modBus.addListener(org.kylepitcock.legacyconnector.core.pack.GameResourcesFolderPack::onAddPackFinders);
        modBus.addListener(org.kylepitcock.legacyconnector.v1_7_10.LegacyModPacks::onAddPackFinders);
        org.kylepitcock.legacyconnector.core.network.LightRecheck.install();
        modBus.addListener(org.kylepitcock.legacyconnector.v1_7_10.bridge.CreativeTabBridge::onBuildContents);
        modBus.addListener(org.kylepitcock.legacyconnector.v1_12_2.bridge.CreativeTabBridge1122::onBuildContents);
        modBus.addListener(org.kylepitcock.legacyconnector.v1_7_10.entity.LegacySpawnEggs::addToTab);

        GeneratedPack.addContributor(new org.kylepitcock.legacyconnector.core.pack.CoreData());
        GeneratedPack.addContributor(new org.kylepitcock.legacyconnector.v1_7_10.Data1710());
        GeneratedPack.addContributor(new org.kylepitcock.legacyconnector.v1_12_2.Data1122());
        GeneratedPack.addContributor(new org.kylepitcock.legacyconnector.v1_12_2.Assets1122());
        GeneratedPack.addContributor(new org.kylepitcock.legacyconnector.v1_7_10.Assets1710());
        // shortcut: Compat1710 (RedPower, Tinkers, quest books) is not ported; those 1.7.10 mods lose their native adapters.
        GeneratedPack.addRecipeContributor((type, out) -> {
            if (type == PackType.SERVER_DATA) org.kylepitcock.legacyconnector.v1_7_10.bridge.RecipeBridge.generate(out);
        });
        GeneratedPack.addContributor((type, out) -> {
            if (type == PackType.SERVER_DATA) org.kylepitcock.legacyconnector.v1_6_4.bridge.VanillaReplacements.generate(out);
        });
        GeneratedPack.addRecipeContributor(org.kylepitcock.legacyconnector.v1_7_10.bridge.Achievements1710::contribute);
        org.kylepitcock.legacyconnector.v1_7_10.bridge.Achievements1710.register();
        org.kylepitcock.legacyconnector.core.worldgen.LegacyStructureIndex.register();
        GeneratedPack.addRecipeContributor((type, out) -> {
            if (type == PackType.SERVER_DATA) org.kylepitcock.legacyconnector.v1_12_2.bridge.RecipeBridge1122.generate(out);
        });
        org.kylepitcock.legacyconnector.core.pack.LegacyRecipeSync.watch(org.kylepitcock.legacyconnector.v1_7_10.bridge.RecipeBridge::changedSinceGenerate);
        org.kylepitcock.legacyconnector.core.pack.LegacyRecipeSync.watch(org.kylepitcock.legacyconnector.v1_12_2.bridge.RecipeBridge1122::changedSinceGenerate);
        // last of the recipe contributors (opt-in, oreDictionary.sameThings): the same thing from different mods shares a tag, and the legacy recipes above take any of it
        org.kylepitcock.legacyconnector.v1_7_10.bridge.SameThings1710.register();
        org.kylepitcock.legacyconnector.v1_12_2.bridge.SameThings1122.register();
        GeneratedPack.addRecipeContributor(org.kylepitcock.legacyconnector.core.recipe.SameThings::contribute);

        org.kylepitcock.legacyconnector.core.LevelReleases.register(game);
        org.kylepitcock.legacyconnector.core.WorldStateReset.register(game);
        org.kylepitcock.legacyconnector.core.pack.LegacyRecipeSync.register(game);
        org.kylepitcock.legacyconnector.v1_7_10.bridge.EventBridge1710.register(game);
        org.kylepitcock.legacyconnector.v1_7_10.bridge.ForgeEvents1710.register(game);
        org.kylepitcock.legacyconnector.v1_7_10.bridge.DimensionPhysics1710.register(game);
        org.kylepitcock.legacyconnector.v1_12_2.bridge.DimensionPhysics1122.register(game);
        org.kylepitcock.legacyconnector.v1_7_10.compat.chromaticraft.ChromaDimensionBarriers.register(game);
        org.kylepitcock.legacyconnector.v1_12_2.entity.Entities1122.register(game);
        org.kylepitcock.legacyconnector.v1_12_2.bridge.FluidBridge1122.register(game);
        org.kylepitcock.legacyconnector.core.DimensionWeather.register(game);
        // legacy commands and 1.12.2 permission nodes as Forge permission nodes (core/permission)
        org.kylepitcock.legacyconnector.core.permission.NativePermissions.listen();
        // ids of former builds in a saved world's registry snapshot
        game.addListener(org.kylepitcock.legacyconnector.forge.compat.RegistryAliases::remapMissing);
        // renamed legacy biomes (core/NameMappings): their old ids resolve in the server's biome registry before any level reads a chunk
        game.addListener((net.minecraftforge.event.server.ServerAboutToStartEvent e) -> org.kylepitcock.legacyconnector.core.NameMappings.addAliases(
                org.kylepitcock.legacyconnector.core.NameMappings.Kind.BIOME, e.getServer().registryAccess().registryOrThrow(Registries.BIOME)));
        // the names legacy content resolved to (core/NameMappings), for the player to look up instead of guessing numbers
        game.addListener((net.minecraftforge.event.server.ServerStartedEvent e) -> {
            try {
                for (int id : legacyconnector.v1_7_10.net.minecraftforge.common.DimensionManager.mcc$modDimensions().keySet())
                    org.kylepitcock.legacyconnector.v1_7_10.dimension.LegacyDimensions.id(id);
            } catch (Throwable t) {
                LOG.debug("legacy dimension names not decided", t);
            }
            try {
                // subtypes whose names need the client's languages or a loaded world (core/LearnedNames)
                org.kylepitcock.legacyconnector.v1_7_10.bridge.ItemBridge.learnSubtypeNames();
            } catch (Throwable t) {
                LOG.debug("subtype names not learned", t);
            }
            org.kylepitcock.legacyconnector.core.NameMappings.writeResolved(
                    net.minecraftforge.fml.loading.FMLPaths.CONFIGDIR.get().resolve("legacyconnector").resolve("names.txt"));
        });
        game.addListener((net.minecraftforge.event.server.ServerStoppedEvent e) -> {
            if (!e.getServer().isDedicatedServer()) return;
            // Legacy mods start non-daemon thread pools they never stop, which keep a stopped dedicated server's JVM alive.
            Thread exit = new Thread(() -> {
                try {
                    Thread.sleep(10_000);
                } catch (InterruptedException ex) {
                    return;
                }
                LOG.info("The server has stopped and saved; exiting now");
                System.exit(0);
            }, "legacyconnector-exit");
            exit.setDaemon(true);
            exit.start();
        });
        org.kylepitcock.legacyconnector.core.DevConsoles.register(game);
        org.kylepitcock.legacyconnector.core.TickProfile.register(game);
        org.kylepitcock.legacyconnector.core.MixinSelfCheckHook.register(game);
        int stopTicks = Flags.AUTOSTOP_TICKS.getInt(0);
        if (stopTicks > 0) {
            int[] ticks = {0};
            game.addListener((net.minecraftforge.event.TickEvent.ServerTickEvent e) -> {
                if (e.phase != net.minecraftforge.event.TickEvent.Phase.END || ++ticks[0] != stopTicks) return;
                LOG.info("Test autostop after {} ticks: saving and stopping", stopTicks);
                long chunks = 0;
                for (var level : e.getServer().getAllLevels()) chunks += level.getChunkSource().getLoadedChunksCount();
                Runtime rt = Runtime.getRuntime();
                LOG.info("Before the stop: {} chunks loaded, heap {} MB used of {} MB", chunks, (rt.totalMemory() - rt.freeMemory()) >> 20, rt.maxMemory() >> 20);
                e.getServer().halt(false);
            });
        }
        org.kylepitcock.legacyconnector.v1_7_10.bridge.ChestLootBridge1710.register(game);
        game.addListener(org.kylepitcock.legacyconnector.v1_7_10.bridge.FuelBridge::onBurnTime);
        if (FMLEnvironment.dist.isClient()) org.kylepitcock.legacyconnector.v1_7_10.bridge.EventBridge1710.registerClient(game);
    }

    /** Hoppers and modern item pipes can use legacy tile entity inventories, fluids and energy. */
    private static void registerCapabilities() {
        RegisterCapabilitiesEvent event = RegisterCapabilitiesEvent.INSTANCE;
        org.kylepitcock.legacyconnector.api.internal.CapabilityRules.apply(event);
        org.kylepitcock.legacyconnector.v1_7_10.bridge.EnergyBridge.registerCapabilities(event);
        org.kylepitcock.legacyconnector.v1_7_10.bridge.ForeignEnergy1710.registerItems(event);
        org.kylepitcock.legacyconnector.v1_7_10.bridge.FluidBridge.registerCapabilities(event);
        org.kylepitcock.legacyconnector.v1_12_2.bridge.ItemCapabilities1122.register(event);
        org.kylepitcock.legacyconnector.v1_12_2.bridge.FluidBridge1122.registerCapabilities(event);
        org.kylepitcock.legacyconnector.v1_12_2.bridge.EnergyBridge1122.registerItems(event);
        var type = org.kylepitcock.legacyconnector.v1_7_10.bridge.TileEntityBridge.type();
        if (type == null) return;
        event.registerBlockEntity(org.kylepitcock.legacyconnector.forge.compat.capabilities.Capabilities.ItemHandler.BLOCK, type, (be, side) ->
                org.kylepitcock.legacyconnector.api.internal.BuiltinAdapters.inventory1710(be.legacy(), side, be));
    }
}
