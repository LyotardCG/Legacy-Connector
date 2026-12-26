package org.kylebeep.legacyconnector.forge;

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
import org.kylebeep.legacyconnector.core.LegacyLifecycle;
import org.kylebeep.legacyconnector.core.LegacyMods;
import org.kylebeep.legacyconnector.core.flags.Flags;
import org.kylebeep.legacyconnector.core.pack.GeneratedPack;
import org.kylebeep.legacyconnector.forge.compat.capabilities.RegisterCapabilitiesEvent;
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
        FEATURES.register("legacy_worldgen", () -> new org.kylebeep.legacyconnector.core.worldgen.LegacyWorldGenFeature(NoneFeatureConfiguration.CODEC));
        FEATURES.register("legacy_biome", () -> new org.kylebeep.legacyconnector.core.worldgen.LegacyBiomeFeature(NoneFeatureConfiguration.CODEC));
        FEATURES.register("legacy_vanilla_biome", () -> new org.kylebeep.legacyconnector.core.worldgen.LegacyBiomeFeature(NoneFeatureConfiguration.CODEC, true));
        FEATURES.register("legacy_generator", org.kylebeep.legacyconnector.core.worldgen.LegacyGeneratorFeature::new);
        FEATURES.register("legacy_generator_deep", org.kylebeep.legacyconnector.core.worldgen.LegacyGeneratorDeepFeature::new);
        FEATURES.register("legacy_worldgen_deep", org.kylebeep.legacyconnector.v1_7_10.bridge.LegacyDeepWorldGenFeature::new);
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
        CHUNK_GENERATORS.register("legacy", () -> org.kylebeep.legacyconnector.v1_7_10.dimension.LegacyChunkGenerator.REGISTERED_CODEC);
        CHUNK_GENERATORS.register("legacy_end", () -> org.kylebeep.legacyconnector.v1_7_10.dimension.LegacyEndChunkGenerator.REGISTERED_CODEC);
        CHUNK_GENERATORS.register("legacy_1122", () -> org.kylebeep.legacyconnector.v1_12_2.dimension.LegacyChunkGenerator1122.REGISTERED_CODEC);
        CHUNK_GENERATORS.register("legacy_1122_switch", () -> org.kylebeep.legacyconnector.v1_12_2.dimension.SwitchGenerator1122.REGISTERED_CODEC);
        BIOME_SOURCES.register("legacy", () -> org.kylebeep.legacyconnector.v1_7_10.dimension.LegacyBiomeSource.REGISTERED_CODEC);
        BIOME_SOURCES.register("legacy_1122_switch", () -> org.kylebeep.legacyconnector.v1_12_2.dimension.SwitchBiomeSource1122.REGISTERED_CODEC);
        BIOME_SOURCES.register("legacy_1122", () -> org.kylebeep.legacyconnector.v1_12_2.dimension.LegacyBiomeSource1122.REGISTERED_CODEC);
        BIOME_SOURCES.register("legacy_layers", () -> org.kylebeep.legacyconnector.v1_7_10.bridge.LegacyLayeredBiomeSource.REGISTERED_CODEC);
        STRUCTURE_TYPES.register("legacy_generator_structure", () -> {
            net.minecraft.world.level.levelgen.structure.StructureType<org.kylebeep.legacyconnector.core.worldgen.LegacyGeneratorStructure> t =
                    () -> org.kylebeep.legacyconnector.core.worldgen.LegacyGeneratorStructure.CODEC;
            org.kylebeep.legacyconnector.core.worldgen.LegacyGeneratorStructure.TYPE = t;
            return t;
        });
        STRUCTURE_PIECES.register("legacy_marker", () -> {
            net.minecraft.world.level.levelgen.structure.pieces.StructurePieceType.ContextlessType t =
                    org.kylebeep.legacyconnector.core.worldgen.LegacyMarkerPiece::new;
            org.kylebeep.legacyconnector.core.worldgen.LegacyMarkerPiece.TYPE = t;
            return t;
        });
    }

    private static final DeferredRegister<MenuType<?>> MENUS = DeferredRegister.create(Registries.MENU, MOD_ID);
    public static final RegistryObject<MenuType<org.kylebeep.legacyconnector.v1_7_10.gui.LegacyMenu>> LEGACY_MENU_1_7_10 =
            MENUS.register("legacy_1_7_10", () -> IForgeMenuType.create(org.kylebeep.legacyconnector.v1_7_10.bridge.GuiBridge::clientMenu));
    public static final RegistryObject<MenuType<org.kylebeep.legacyconnector.v1_12_2.gui.LegacyMenu1122>> LEGACY_MENU_1_12_2 =
            MENUS.register("legacy_1_12_2", () -> IForgeMenuType.create(org.kylebeep.legacyconnector.v1_12_2.bridge.GuiBridge1122::clientMenu));

    public LegacyConnectorForge() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        IEventBus game = MinecraftForge.EVENT_BUS;
        LOG.info("Legacy Connector (Forge 1.20.1 port) runtime loaded");
        String switches = Flags.nonDefaultSummary();
        if (!switches.isEmpty()) LOG.info("Legacy Connector switches set to a non-default value: {}", switches);
        org.kylebeep.legacyconnector.forge.compat.event.TickEvents.install();
        RegisterCapabilitiesEvent.install();
        org.kylebeep.legacyconnector.core.network.LegacyNetwork.register();
        org.kylebeep.legacyconnector.forge.compat.event.BlockDropsEvent.install(modBus);
        // what the mixin plugin found during class transforms (it must not load the report classes there)
        org.kylebeep.legacyconnector.mixinplugin.LegacyMixinPlugin.recordDroppedInjections();
        modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent e) -> org.kylebeep.legacyconnector.mixinplugin.LegacyMixinPlugin.recordDroppedInjections());
        org.kylebeep.legacyconnector.v1_7_10.bridge.BreakingTool.register(); // LegacyItems.breakingTool for every block break
        org.kylebeep.legacyconnector.core.ExitWatchdog.install();
        org.kylebeep.legacyconnector.core.scripts.LegacyScripts.register(); // legacy pack scripts as data pack recipes and tags

        org.kylebeep.legacyconnector.core.DirectMemoryGuard.start();
        org.kylebeep.legacyconnector.core.LegacyLogFilter.install();
        org.kylebeep.legacyconnector.core.EntityCensus.register();
        org.kylebeep.legacyconnector.core.RecipeSyncGuard.register();
        org.kylebeep.legacyconnector.core.problems.LegacyProblems.register(modBus);
        org.kylebeep.legacyconnector.core.LegacyCrashInfo.register();
        org.kylebeep.legacyconnector.core.SelfTestWatchdogGuard.register();
        LegacyMods.registerPlatform(new org.kylebeep.legacyconnector.v1_7_10.Platform1710());
        LegacyMods.registerPlatform(new org.kylebeep.legacyconnector.v1_12_2.Platform1122());
        org.kylebeep.legacyconnector.v1_12_2.bridge.ChunkCapabilities1122.register(modBus);
        org.kylebeep.legacyconnector.core.SelfTestStalls.register();
        org.kylebeep.legacyconnector.core.WorldNotes.lane("1.7.10", new org.kylebeep.legacyconnector.v1_7_10.bridge.WorldNotes1710());
        org.kylebeep.legacyconnector.core.WorldNotes.lane("1.12.2", new org.kylebeep.legacyconnector.v1_12_2.bridge.WorldNotes1122());
        org.kylebeep.legacyconnector.core.worldgen.PopulationOrder.register();
        org.kylebeep.legacyconnector.core.worldgen.LegacyClimateModifier.REGISTER.register(modBus);
        org.kylebeep.legacyconnector.core.SizeAttributes.register(modBus);
        org.kylebeep.legacyconnector.core.SavedChunks.init();
        org.kylebeep.legacyconnector.core.numbers.NumbersSync.register();
        modBus.addListener(org.kylebeep.legacyconnector.v1_12_2.adapter.CauldronWash1122::onCommonSetup);
        modBus.addListener(org.kylebeep.legacyconnector.v1_7_10.adapter.CauldronWash1710::onCommonSetup);
        if (!FMLEnvironment.dist.isClient()) org.kylebeep.legacyconnector.core.problems.StuckThreads.watchServerStart();

        org.kylebeep.legacyconnector.core.recipe.OversizedCraftingRecipe.REGISTER.register(modBus);
        org.kylebeep.legacyconnector.core.recipe.StrictShapedRecipe.REGISTER.register(modBus);
        org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyCraftingRecipe.REGISTER.register(modBus);
        org.kylebeep.legacyconnector.v1_12_2.adapter.LegacyRecipes1122.register(modBus);
        org.kylebeep.legacyconnector.v1_7_10.adapter.LegacyShapedCraftingRecipe.SERIALIZER.getId(); // class init registers the serializer
        org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodChestLoot.SERIALIZER.getId(); // class init adds the serializer to the register
        org.kylebeep.legacyconnector.v1_7_10.bridge.LegacyFishingLoot.REGISTER.register(modBus);
        org.kylebeep.legacyconnector.core.emulation.LegacyEmulationLoot.REGISTER.register(modBus);
        // legacy scripts (MineTweaker / CraftTweaker through KubeJS): recipes with remainders, script ingredients, loot, item properties,
        // entity drops and tooltips
        org.kylebeep.legacyconnector.core.scripts.ScriptCraftingRecipe.register(modBus);
        modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLLoadCompleteEvent e) -> e.enqueueWork(org.kylebeep.legacyconnector.core.scripts.ScriptItemProperties::apply));
        game.addListener(org.kylebeep.legacyconnector.core.scripts.ScriptEntityDrops::onLivingDrops);
        game.addListener(org.kylebeep.legacyconnector.core.scripts.ScriptTooltips::onDatapackSync);
        if (FMLEnvironment.dist.isClient()) org.kylebeep.legacyconnector.core.client.ScriptTooltipsClient.register();
        modBus.addListener(org.kylebeep.legacyconnector.core.emulation.LegacyEmulation::onBuildTab);
        // messages Forge 1.20.1 mods send to legacy mods, delivered at Forge's IMC phase
        modBus.addListener(org.kylebeep.legacyconnector.core.crossversion.CrossImc::deliverModern);
        org.kylebeep.legacyconnector.core.emulation.LegacyEmulation.init();
        // legacy chunk loader tickets (ForgeChunkManager, all versions) are forced chunks of Forge's own manager
        org.kylebeep.legacyconnector.core.LegacyChunkLoading.init();
        FEATURES.register(modBus);
        CHUNK_GENERATORS.register(modBus);
        BIOME_SOURCES.register(modBus);
        STRUCTURE_TYPES.register(modBus);
        STRUCTURE_PIECES.register(modBus);
        // vanilla's trigger map is a plain registry on 1.20.1 (no TRIGGER_TYPE registry)
        net.minecraft.advancements.CriteriaTriggers.register(org.kylebeep.legacyconnector.v1_12_2.advancement.LegacyTrigger1122.INSTANCE);
        modBus.addListener(org.kylebeep.legacyconnector.core.worldgen.BiomePlacement::onCommonSetup);
        modBus.addListener(org.kylebeep.legacyconnector.v1_7_10.entity.LegacyHosts::onAttributeCreation);
        modBus.addListener(org.kylebeep.legacyconnector.v1_12_2.entity.Hosts1122::onAttributeCreation);
        modBus.addListener(org.kylebeep.legacyconnector.v1_7_10.entity.LegacyHosts::onSpawnPlacements);
        modBus.addListener(org.kylebeep.legacyconnector.v1_12_2.entity.Hosts1122::onSpawnPlacements);
        MENUS.register(modBus);
        modBus.addListener((RegisterEvent e) -> {
            if (e.getRegistryKey().equals(Registries.MENU)) {
                org.kylebeep.legacyconnector.v1_7_10.bridge.GuiBridge.setMenuType(LEGACY_MENU_1_7_10.get());
                org.kylebeep.legacyconnector.v1_12_2.bridge.GuiBridge1122.setMenuType(LEGACY_MENU_1_12_2.get());
            }
        });
        // block entity types exist by common setup; the providers attach to block entities created afterwards
        modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent e) -> e.enqueueWork(LegacyConnectorForge::registerCapabilities));
        // 1.21: ItemBridge::onModifyDefaultComponents (mod bus); Forge 1.20.1 sets the fields once registration is over
        modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent e) -> e.enqueueWork(org.kylebeep.legacyconnector.v1_7_10.bridge.ItemBridge::lateDurability));
        // shortcut: the config screen is not ported.
        if (FMLEnvironment.dist.isClient()) org.kylebeep.legacyconnector.v1_7_10.client.Client1710.register(modBus);
        if (FMLEnvironment.dist.isClient()) org.kylebeep.legacyconnector.v1_12_2.client.Client1122.register(modBus);
        if (FMLEnvironment.dist.isClient()) org.kylebeep.legacyconnector.core.pack.ModernizedTextures.register();
        if (FMLEnvironment.dist.isClient()) org.kylebeep.legacyconnector.core.client.StitchedAtlases.register(modBus);
        // a client freeze longer than legacyconnector.frameStallMs is logged with the render and server thread stacks
        if (FMLEnvironment.dist.isClient()) org.kylebeep.legacyconnector.core.client.FrameStallLog.register();
        if (FMLEnvironment.dist.isClient()) org.kylebeep.legacyconnector.client.LegacyConnectorClient.register();
        if (FMLEnvironment.dist.isClient()) org.kylebeep.legacyconnector.v1_7_10.client.DrawStats.install();
        if (FMLEnvironment.dist.isClient()) org.kylebeep.legacyconnector.core.client.LateProjectileRemoval.register();
        if (FMLEnvironment.dist.isClient()) org.kylebeep.legacyconnector.client.FaintCutout.register(modBus);
        if (FMLEnvironment.dist.isClient()) org.kylebeep.legacyconnector.core.client.LegacySplitSheets.register();
        if (FMLEnvironment.dist.isClient()) org.kylebeep.legacyconnector.core.client.LegacySoundFileNames.register();
        if (FMLEnvironment.dist.isClient()) org.kylebeep.legacyconnector.client.NumbersClient.register(game);
        // LOWEST: legacy loading runs after every modern mod registered its own entries for that registry.
        modBus.addListener(EventPriority.LOWEST, LegacyLifecycle::onRegister);
        modBus.addListener(LegacyLifecycle::onCommonSetup);
        modBus.addListener(LegacyLifecycle::onLoadComplete);
        modBus.addListener(LegacyLifecycle::onInterModEnqueue);
        // per-mod work that hooks the game itself (compat/mods)
        org.kylebeep.legacyconnector.compat.mods.ModHooks.install();
        // library bridges under compat/ (generated pack parts, capabilities, client hooks)
        org.kylebeep.legacyconnector.compat.LibraryCompat.init(modBus);
        modBus.addListener(GeneratedPack::onAddPackFinders);
        modBus.addListener(org.kylebeep.legacyconnector.core.pack.GameResourcesFolderPack::onAddPackFinders);
        modBus.addListener(org.kylebeep.legacyconnector.v1_7_10.LegacyModPacks::onAddPackFinders);
        org.kylebeep.legacyconnector.core.network.LightRecheck.install();
        modBus.addListener(org.kylebeep.legacyconnector.v1_7_10.bridge.CreativeTabBridge::onBuildContents);
        modBus.addListener(org.kylebeep.legacyconnector.v1_12_2.bridge.CreativeTabBridge1122::onBuildContents);
        modBus.addListener(org.kylebeep.legacyconnector.v1_7_10.entity.LegacySpawnEggs::addToTab);

        GeneratedPack.addContributor(new org.kylebeep.legacyconnector.core.pack.CoreData());
        GeneratedPack.addContributor(new org.kylebeep.legacyconnector.v1_7_10.Data1710());
        GeneratedPack.addContributor(new org.kylebeep.legacyconnector.v1_12_2.Data1122());
        GeneratedPack.addContributor(new org.kylebeep.legacyconnector.v1_12_2.Assets1122());
        GeneratedPack.addContributor(new org.kylebeep.legacyconnector.v1_7_10.Assets1710());
        // shortcut: Compat1710 (RedPower, Tinkers, quest books) is not ported; those 1.7.10 mods lose their native adapters.
        GeneratedPack.addRecipeContributor((type, out) -> {
            if (type == PackType.SERVER_DATA) org.kylebeep.legacyconnector.v1_7_10.bridge.RecipeBridge.generate(out);
        });
        GeneratedPack.addContributor((type, out) -> {
            if (type == PackType.SERVER_DATA) org.kylebeep.legacyconnector.v1_6_4.bridge.VanillaReplacements.generate(out);
        });
        GeneratedPack.addRecipeContributor(org.kylebeep.legacyconnector.v1_7_10.bridge.Achievements1710::contribute);
        org.kylebeep.legacyconnector.v1_7_10.bridge.Achievements1710.register();
        org.kylebeep.legacyconnector.core.worldgen.LegacyStructureIndex.register();
        GeneratedPack.addRecipeContributor((type, out) -> {
            if (type != PackType.SERVER_DATA) return;
            org.kylebeep.legacyconnector.v1_12_2.bridge.RecipeBridge1122.generate(out);
            // recipes 1.12.2 mods took out of the registry, or put in the place of the game's
            org.kylebeep.legacyconnector.v1_12_2.bridge.GameRecipes1122.generate(out);
        });
        org.kylebeep.legacyconnector.core.pack.LegacyRecipeSync.watch(org.kylebeep.legacyconnector.v1_7_10.bridge.RecipeBridge::changedSinceGenerate);
        org.kylebeep.legacyconnector.core.pack.LegacyRecipeSync.watch(org.kylebeep.legacyconnector.v1_12_2.bridge.RecipeBridge1122::changedSinceGenerate);
        // last of the recipe contributors (opt-in, oreDictionary.sameThings): the same thing from different mods shares a tag, and the legacy recipes above take any of it
        org.kylebeep.legacyconnector.v1_7_10.bridge.SameThings1710.register();
        org.kylebeep.legacyconnector.v1_12_2.bridge.SameThings1122.register();
        GeneratedPack.addRecipeContributor(org.kylebeep.legacyconnector.core.recipe.SameThings::contribute);

        org.kylebeep.legacyconnector.core.LevelReleases.register(game);
        org.kylebeep.legacyconnector.core.LevelUnloads.register(game);
        org.kylebeep.legacyconnector.core.WorldStateReset.register(game);
        org.kylebeep.legacyconnector.core.recipe.SameGridRecipes.register(game);
        org.kylebeep.legacyconnector.core.ServerLagLog.register(game);
        org.kylebeep.legacyconnector.core.ServerLoadLog.register(game);
        org.kylebeep.legacyconnector.v1_8_9.bridge.ChestLoot189.register(game);
        org.kylebeep.legacyconnector.core.pack.LegacyRecipeSync.register(game);
        org.kylebeep.legacyconnector.v1_7_10.bridge.EventBridge1710.register(game);
        org.kylebeep.legacyconnector.v1_7_10.bridge.ForgeEvents1710.register(game);
        org.kylebeep.legacyconnector.v1_7_10.bridge.DimensionPhysics1710.register(game);
        org.kylebeep.legacyconnector.v1_12_2.bridge.DimensionPhysics1122.register(game);
        org.kylebeep.legacyconnector.v1_7_10.compat.chromaticraft.ChromaDimensionBarriers.register(game);
        org.kylebeep.legacyconnector.v1_12_2.entity.Entities1122.register(game);
        org.kylebeep.legacyconnector.v1_12_2.bridge.FluidBridge1122.register(game);
        org.kylebeep.legacyconnector.core.DimensionWeather.register(game);
        // legacy commands and 1.12.2 permission nodes as Forge permission nodes (core/permission)
        org.kylebeep.legacyconnector.core.permission.NativePermissions.listen();
        // ids of former builds in a saved world's registry snapshot
        game.addListener(org.kylebeep.legacyconnector.forge.compat.RegistryAliases::remapMissing);
        // renamed legacy biomes (core/NameMappings): their old ids resolve in the server's biome registry before any level reads a chunk
        // chunks of a world made before 0.6.3 name old mods' structures legacy/<name>
        game.addListener((net.minecraftforge.event.server.ServerAboutToStartEvent e) -> org.kylebeep.legacyconnector.core.worldgen.LegacyStructureNames.addAliases(e.getServer().registryAccess()));
        game.addListener((net.minecraftforge.event.server.ServerAboutToStartEvent e) -> org.kylebeep.legacyconnector.core.NameMappings.addAliases(
                org.kylebeep.legacyconnector.core.NameMappings.Kind.BIOME, e.getServer().registryAccess().registryOrThrow(Registries.BIOME)));
        // the same for biomes and enchantments a mod renamed itself (core/MissingContent)
        game.addListener((net.minecraftforge.event.server.ServerAboutToStartEvent e) -> org.kylebeep.legacyconnector.core.MissingContent.onServerStarting(e.getServer().registryAccess()));
        // what old mods keep in level.dat (core/WorldNotes): after their own handlers of this event and before the first level is made
        game.addListener(EventPriority.LOWEST, (net.minecraftforge.event.server.ServerAboutToStartEvent e) -> org.kylebeep.legacyconnector.core.WorldNotes.onServerStarting());
        game.addListener((net.minecraftforge.event.server.ServerStoppedEvent e) -> {
            org.kylebeep.legacyconnector.core.MissingContent.onServerStopped();
            org.kylebeep.legacyconnector.core.numbers.SavedNumbers.onServerStopped();
        });
        game.addListener((net.minecraftforge.event.TickEvent.ServerTickEvent e) -> {
            var server = e.getServer();
            // numbers a mod asked for since the file was written: a chunk may be saved with one long before the game saves the file
            if (e.phase == net.minecraftforge.event.TickEvent.Phase.END && server.getTickCount() % 100 == 0 && org.kylebeep.legacyconnector.core.numbers.SavedNumbers.unwritten())
                org.kylebeep.legacyconnector.core.RuntimeLevels.storage(server).saveDataTag(server.registryAccess(), server.getWorldData(), server.getPlayerList().getSingleplayerData());
        });
        game.addListener((net.minecraftforge.registries.IdMappingEvent e) -> org.kylebeep.legacyconnector.core.numbers.SavedNumbers.onPlacesChanged());
        // the names legacy content resolved to (core/NameMappings), for the player to look up instead of guessing numbers
        game.addListener((net.minecraftforge.event.server.ServerStartedEvent e) -> {
            try {
                for (int id : legacyconnector.v1_7_10.net.minecraftforge.common.DimensionManager.mcc$modDimensions().keySet())
                    org.kylebeep.legacyconnector.v1_7_10.dimension.LegacyDimensions.id(id);
            } catch (Throwable t) {
                LOG.debug("legacy dimension names not decided", t);
            }
            try {
                // subtypes whose names need the client's languages or a loaded world (core/LearnedNames)
                org.kylebeep.legacyconnector.v1_7_10.bridge.ItemBridge.learnSubtypeNames();
            } catch (Throwable t) {
                LOG.debug("subtype names not learned", t);
            }
            org.kylebeep.legacyconnector.core.NameMappings.writeResolved(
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
        org.kylebeep.legacyconnector.core.DevConsoles.register(game);
        org.kylebeep.legacyconnector.core.TickProfile.register(game);
        org.kylebeep.legacyconnector.core.MixinSelfCheckHook.register(game);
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
        org.kylebeep.legacyconnector.v1_7_10.bridge.ChestLootBridge1710.register(game);
        game.addListener(org.kylebeep.legacyconnector.v1_7_10.bridge.FuelBridge::onBurnTime);
        if (FMLEnvironment.dist.isClient()) org.kylebeep.legacyconnector.v1_7_10.bridge.EventBridge1710.registerClient(game);
    }

    /** Hoppers and modern item pipes can use legacy tile entity inventories, fluids and energy. */
    private static void registerCapabilities() {
        RegisterCapabilitiesEvent event = RegisterCapabilitiesEvent.INSTANCE;
        org.kylebeep.legacyconnector.api.internal.CapabilityRules.apply(event);
        org.kylebeep.legacyconnector.v1_7_10.bridge.EnergyBridge.registerCapabilities(event);
        org.kylebeep.legacyconnector.v1_7_10.bridge.ForeignEnergy1710.registerItems(event);
        org.kylebeep.legacyconnector.v1_7_10.bridge.FluidBridge.registerCapabilities(event);
        org.kylebeep.legacyconnector.v1_12_2.bridge.ItemCapabilities1122.register(event);
        org.kylebeep.legacyconnector.v1_12_2.bridge.FluidBridge1122.registerCapabilities(event);
        org.kylebeep.legacyconnector.v1_12_2.bridge.EnergyBridge1122.registerItems(event);
        var type = org.kylebeep.legacyconnector.v1_7_10.bridge.TileEntityBridge.type();
        if (type == null) return;
        event.registerBlockEntity(org.kylebeep.legacyconnector.forge.compat.capabilities.Capabilities.ItemHandler.BLOCK, type, (be, side) ->
                org.kylebeep.legacyconnector.api.internal.BuiltinAdapters.inventory1710(be.legacy(), side, be));
    }
}
