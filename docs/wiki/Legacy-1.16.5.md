# Legacy 1.16.5 (alpha, started)

Forge 1.16.5 mods (Forge 36; 1.16.1 to 1.16.4 jars, Forge 32 to 35, come along) run through the Forge 1.20.1 pipeline: a 1.16.5 jar gets Mojang's
1.16.5 names, is translated in place with the 1.16.5 to 1.17.1 tables (**forward stage A1**), then goes through A2 (1.17.1 to 1.18.2), B (1.18.2 to 1.19.2),
C (1.19.2 to 1.20.1) and D (1.20.1 to NeoForge 1.21.1). There is no shim of its own. Measurements and the plan:
[Legacy-1.16.5-Estimate](Legacy-1.16.5-Estimate.md), [the 1.16 to 1.19 plan](Legacy-1.16-1.19-Plan.md); this page says what is built.

Status: plumbing, the name step and the first adapters of stage A1 are done. **Nothing has been played in a game client.** A dedicated server with
the ATM 6 jars that link gets through mod construction and every registry event, and the registries freeze; it stops in the setup phase (common setup, deferred work), so it does not finish starting yet ([Server runs](#server-runs)); the link
numbers below are the offline check.

## How a jar is recognised

`loader/.../Mc1165Jars` (called from `LegacyJarInspector.inspectForge1201`, before `Mc1171Jars`). A `mods.toml` jar is a 1.16.5 jar
(`LegacyJar.version` = `V1_20_1`, `LegacyJar.sourceVersion` = `V1_16_5`) when

- its `minecraft` range contains a 1.16 version and no 1.17 or later one (`[1.16.5,1.17)`, `1.16.5`);
- it has no range (or a wide one) and needs Forge 32 to 36, unless its classes use Mojang-named packages (1.17 and later);
- nothing settles it and its classes use MCP class names that only 1.16 has (`net/minecraft/entity/player/PlayerEntity`, `net/minecraft/tileentity/TileEntity`, ...),
  or the file sits in `mods/1.16.5/`;
- otherwise (Forge 28 to 31 with no range, an open range such as `[1.16.1,)`): its classes use MCP names at all (`net/minecraft/item/`,
  `net/minecraft/entity/`, `com/mojang/blaze3d/matrix/`, ...) and no Mojang ones. A `mods.toml` jar with MCP names is 1.13 to 1.16, never the
  1.20.1 it used to be assumed; 1.16.5 is the only one of those the layer hosts. An explicit 1.15 or older range stays refused.

1.16 MCP has one class in a package Mojang's names also use, `net/minecraft/world/level/ColorResolver`: it is no evidence of a 1.17+ jar (Patchouli,
Biomes O' Plenty and Structurize reference it and were taken for 1.18.2 jars). Jars of the Scala language provider (`modLoader="scorge"`: ProjectRed,
and CB Multipart, which needs it) are not hosted: the layer has no Scorge.

Forge 37 and later, or a range naming only other versions, is not 1.16, and neither is a jar whose classes reference Mojang-named (1.17+) packages.
Only real references count (class entries and member descriptors in the constant pool): 1.16 mixins name their targets in strings, some in Mojang's
names (Architectury), and a byte search over the class files took such jars (Ferrite Core, Biomes O' Plenty, KubeJS, Architectury) for 1.17+ jars. Switch: `versions.minecraft1165` (default `true`; [Configuration](Configuration.md)),
system property `-Dlegacyconnector.mc1165=true/false` wins. `false` leaves such jars alone (the game then refuses them, as before).

## The pipeline

- **Names.** `:loader:genSrgMojang1165` (a default build table, never committed) joins MCPConfig's 1.16.5 `joined.tsrg` with Mojang's official 1.16.5
  mappings: every `func_`/`field_` id gets its 1.16.5 Mojang name and every MCP class its Mojang class (`mc-classes.tsv` next to the table). After this
  step the jar looks like a 1.17-style jar of 1.16.5's API. An obfuscated name may end in `_` (`as_`), so its id ends in two (`func_231175_as__`,
  `shouldCloseOnEsc`); the table reads such ids too (until 2026-12-15 it skipped them, and about 250 calls of the ATM 6 jars kept their ids).
- **Stage A1.** `ForwardStage.A1_1165`, tables in `loader/src/main/resources/legacyconnector/forward/1.16.5/`, helpers in
  `org.kylepitcock.legacyconnector.v1_16_5.migrate`. `ForwardStage.chainFrom("1.16.5")` is A1, A2, B, C, D; the tables compose as for the other
  stages (calls, fields and lambdas of the earliest stage win; class and member renames chain).
- **Passes** (`Forge1201Transformer`, A1 chains only):
  - `BlockEntity1165Pass`: a block entity constructor call that 1.21.1 no longer has (`super(TYPE)`) gets the position and state the factory recorded
    (`BlockEntity1165`); a block that made its block entity through Forge's `hasTileEntity`/`createTileEntity` or `ITileEntityProvider` becomes an
    `EntityBlock` with the 1.17 factory method. `ITickableTileEntity` stands in (`TickableBlockEntity1165`); a mixin on `LevelChunk` ticks such block entities.
  - `RendererContext1165Pass`: a renderer constructor that took the dispatcher (`super(manager)`, `new ThrownItemRenderer(manager, itemRenderer)`)
    takes the 1.17 provider context built from it.
  - `CapabilityInjectPass` (A1 and A2): `@CapabilityInject` static fields are filled at the end of the class initializer, annotated static methods are
    called; both only when the capability's interface can be loaded (Forge 36 never injected a capability nobody registered, and mods test the field
    for null to see whether an optional mod is there).
  - `StageInterfaces` (`mc-interfaces.txt`): `BlockEntityRenderer` became an interface in 1.17; a mod renderer that extended the 1.16 class extends
    `BlockEntityRenderer1165` (dispatcher constructor, `renderer` field, `isGlobalRenderer`).

## Stage A1 rows (forward/1.16.5)

| Area | What | Where |
|---|---|---|
| Forge class moves (Forge 36 to 37) | `fml.RegistryObject` -> `registries.RegistryObject`, `IForgeContainerType` -> `IForgeMenuType`, `IForgeTileEntity` -> `IForgeBlockEntity` | `forge-classes.tsv` (hand rows; a generated list needs the Forge 36/37 jars, see below) |
| FML moves (Forge 37 and 38) | `fml.network.*` -> `network.*` (`FMLPlayMessages` -> `PlayMessages`), `fml.event.server.FMLServer*Event` -> `event.server.Server*Event`, `ModConfig.ModConfigEvent/Loading/Reloading` -> `fml.event.config.ModConfigEvent`, `fml.common.ObfuscationReflectionHelper` -> `fml.util`, `fml.server.ServerLifecycleHooks`, `fml.LogicalSidedProvider`, `fml.common.thread.*`, `GatherDataEvent`, `GuiUtils`, `ExtendedButton`, `IEntityAdditionalSpawnData`, `IModBusEvent`. The targets are the names the later stages read (Forge 38 to 40), not Forge 37's interim `fmllegacy`/`fmlserverevents`/`fmlclient` packages | `forge-classes.tsv` |
| Forge members | `ForgeRegistries.TILE_ENTITIES/POTIONS/POTION_TYPES`, `TextureStitchEvent.getMap` | `forge-members.tsv` |
| Config | `ModLoadingContext.registerConfig` (both overloads), `ModConfig.getSpec` | `Forge1165` |
| Extension points | `ExtensionPoint.CONFIGGUIFACTORY` becomes the layer's config screen factory (the mod list's Config button); `DISPLAYTEST` and `RESOURCEPACK` have no counterpart | `ExtensionPoint1165`, `Forge1165` |
| Harvest tools | `Block.Properties.harvestTool/harvestLevel` become `mineable/*` and `needs_*` block tags (generated pack); `Item.Properties.addToolType` becomes a `Tool` component (correct-for-drops on the tool's tags, denied for blocks above its best level); `ToolType` stands in; `getHarvestTool/Level`, `isToolEffective`, `canHarvestBlock` answer from the same data or the mod's override | `Harvest1165`, `ToolType1165`, mixin `ItemToolTypes1165Mixin` |
| Capabilities | `CapabilityManager.INSTANCE.register(Class, IStorage, Callable)`, `Capability.getStorage/readNBT/writeNBT/getDefaultInstance`, `IStorage` | the 1.20.1 facade (`legacyconnector.v1_20_1...capabilities`) |
| Block entities | constructor place, factory, ticker, `load(BlockState, CompoundTag)` (bridge to `loadAdditional`), `BlockEntityType.Builder.of(Supplier, ...)`, `hasTileEntity` | `BlockEntity1165`, `mc-calls.tsv`, `mc-bridges.tsv` |
| Rendering | `RenderSystem` fixed-function colour, texture, matrix (on the model-view stack) and lighting calls; `BufferBuilder.begin(int, VertexFormat)` with a shader picked by format; `ItemRenderer.renderStatic/getModel` with the level and seed 1.17 added; renderer registration (`ClientRegistry.bindTileEntityRenderer`, `RenderingRegistry.registerEntityRenderingHandler`) through vanilla's `BlockEntityRenderers`/`EntityRenderers`; item renderers given with `Item.Properties.setISTER` through `RegisterClientExtensionsEvent`; `new ItemStackTileEntityRenderer()` | `Render1165`, `ClientRegistry1165`, `RenderingRegistry1165`, `IRenderFactory1165`, `Isters1165`, `Client1165` |
| Render types | a `CompositeState` a 1.16 mod builds gets a shader chosen by the vertex format it is created with (entity and block formats: the translucent shaders); the GL draw mode becomes `VertexFormat.Mode` (`RenderType.create`, `new RenderType(...)`, `mode()`); the removed alpha, shade-model, diffuse-lighting and fog shards stand in as shards that do nothing (1.17 moved them into shaders) | `RenderTypes1165`, `AlphaStateShard1165` and the three others, `mc-fields.tsv` |
| Model parts | a part built in code (`new ModelRenderer(model, u, v)`, `addBox`, `texOffs`, `setTexSize`, `addChild`, `mirror`; `Model.texWidth/texHeight`) is a 1.21.1 `ModelPart` made with a mutable cube list and child map; the texture offset, size and mirror flag the next box uses are kept beside it | `Parts1165` |
| Removed and reshaped API (batch 4) | `BlockEntityRenderDispatcher.instance`, `Minecraft.getItemInHandRenderer`, Forge 36's `GuiUtils.drawHoveringText` (the vanilla tooltip at the caller's pose), `MinecraftForgeClient.getRenderLayer` (null: not known) and `ForgeHooksClient.setRenderLayer`, `DeferredWorkQueue.runLater` (runs at once), `ForgeHooks.getBurnTime(stack)`, `CollisionContext.getEntity`, `DyeColor.getColorValue`, `RegistryAccess.createRegistry`, `ChunkMap.getPlayers` (a stream), `knockback(float, ...)`, `distSqr(x, y, z, useCenter)`, `DustParticleOptions(r, g, b, scale)`, the 1.16 slot packet (state id 0: the client's next click gets a full resync), `isOnGround`, `BlockState.getLightValue`, `menu.slots`, `MutableBlockPos.setX/Y/Z`, `Blocks.GRASS_PATH` | `Misc1165`, `Render1165`, `mc-calls.tsv`, `mc-fields.tsv`, `forge-call-rewrites.tsv` |
| Renamed overrides (batch 4) | `getPickBlock` -> `getCloneItemStack`, `removedByPlayer` -> `onDestroyedByPlayer`, the durability bar (`showDurabilityBar`, `getDurabilityForDisplay`, `getRGBDurabilityForDisplay` -> `isBarVisible`, `getBarWidth`, `getBarColor`), `causeFallDamage(float, float)` (a fall damage source): a bridge per override, calls through helpers, super calls to Forge 36's default | `mc-bridges.tsv`, `Misc1165` |
| Registries, resources, loot numbers (batch 5) | Forge 36's `RegistryEvent.NewRegistry` is posted to the hosted mods during NeoForge's `NewRegistryEvent`, and `RegistryBuilder.create()` makes the registry in that event (`Registry1165`); `ISelectiveResourceReloadListener`, `IResourceType`, `VanillaResourceType`, `ReloadRequirements` are stand-ins (a full reload passes every type, as Forge 36 did outside `refreshResources`); the loot ranges (`RandomIntGenerator`, `RandomValueBounds`, `ConstantIntValue`) are 1.17's number providers, and `getInt(Random)`/`getFloat(Random)` draw as 1.16 drew | `Registry1165`, `NewRegistry1165`, `SelectiveReloadListener1165`, `Misc1165` |
| Block entities, structure boxes, buckets (batch 5) | `setPosition`, `level.setBlockEntity(pos, be)`, `chunk.setBlockEntity(pos, be)` and `setLevelAndPosition` move the block entity (the layer's access transformer opens `worldPosition`); `new BlockEntityType(supplier, blocks, type)`; the box corners `x0`...`z1` (opened too), `new BoundingBox(a, b)`, copies, `createProper`, `expand`, `move`, `getUnknownBox`, `getCenter`; `BucketPickup.takeLiquid` (calls and overrides; an override answers its fluid's bucket) | `Misc1165`, `BlockEntity1165`, `mc-members.tsv`, `mc-bridges.tsv`, `accesstransformer.cfg` |
| Smaller leftovers (batch 5) | `LogicalSidedProvider.INSTANCE` (= `WORKQUEUE`), scan data getters (a record since Forge 37), `ModList.getModFileById`, `getFontRenderer` (Forge 36's default: none), `Model.accept` (vanilla's did nothing), `renderBlock(..., modelData)`, `renderAndDecorateItem(entity, stack, x, y)`, `handlePerspective` (calls and overrides -> `applyTransform`), `BakedModel.getParticleTexture`, `BlockState.removedByPlayer`, `Item.getItem`, `distSqr(position, center)`, `chunkSource.generator`, `ScreenEvent.Init.addListener(widget)` | `Misc1165`, `Render1165`, `Parts1165` |
| Block and block entity reshapes (batch 6) | overrides of `stepOn(level, pos, entity)` and `fallOn(level, pos, entity, distance)` (1.17 added the state), `handleUpdateTag(state, tag)` and `getUpdatePacket()` (typed as the block entity data packet) get bridges, so the game calls them; their calls and super calls are adapted; `loadStatic(state, tag)`, `createTileEntity(state, world)`, `spawnAfterBreak`, `blockEntityChanged(pos, be)`, `markUnsaved`, `IForgeBlock.getBlock`, `IForgeItemStack.getStack` | `BlockEntity1165`, `Misc1165`, `mc-bridges.tsv` |
| Smaller reshapes (batch 6) | `LootTable.getRandomItems(context)` (a list), `Level.getEntities(type, box, filter)`, `serverLevel.getEntities()` (a stream), `UniformInt.fixed`, `new TargetingConditions()` (1.17's combat conditions), `entity.maxUpStep` (1.20.5: the step height attribute; only living entities can set it), `chunkSource.isEntityTickingChunk` (a ticking server chunk), `server.registryAccess()` | `Misc1165` |
| Forge's tag constants (batch 7, stage A2's table) | `Tags.Items/Blocks/Fluids.*` were `IOptionalNamedTag` in Forge 36 and 37: each is read as NeoForge's constant of the same name (after the 1.20.1 renames), wrapped as the stage's named tag; the six NeoForge lacks name their old tag (`DIRT` the game's `minecraft:dirt`) | `forward/1.17.1/mc-fields.tsv`, `Tags1171` |
| Batch 7 calls | `CauldronBlock.LEVEL` (the water cauldron's) and `setWaterLevel`, `getSlipperiness`, `getLightValue`, `getItemStackLimit` (the stack's limit; overrides are not asked), `consideredTheSameItem`, `clearCache`, `BlockEntityType.isValid(block)`, `new ItemEntity(level, x, y, z)`, `getHorizontalDistanceSqr`, `createPlayerUUID`, `GameProfileCache.get` (null for none), `formatDuration`, the dispatchers' `getFont`, `LocalPlayer.chat` (a command when it starts with `/`), `ScreenEvent` opening `setScreen`, `BreakSpeed.getPos`, `ContainerListener.setContainerData` (calls and overrides), `SpawnData.getTag`, `bonusRolls`, `new WorldgenRandom(...)` (a legacy random), `StructureTemplateManager.get`, `useDrink`, `refreshContainer`, `Fluid.getTags`, `FMLClientSetupEvent.getMinecraftSupplier` | `Misc1165`, `Render1165` |
| HUD element events (batch 8, stage A2's runtime) | Forge 36 and 37 posted one `RenderGameOverlayEvent` pair per HUD element (`HOTBAR`, `HEALTH`, `CROSSHAIRS`, `EXPERIENCE`, ...): the layer posts them around the matching NeoForge GUI layers, the pre event at the element's first layer and the post event after its last; a cancelled pre event hides the element. `HELMET`, `PORTAL` and `VIGNETTE` share the camera overlays layer, so cancelling one hides all three | `GuiEvents1182`, `RenderGameOverlay1182` |
| Batch 8 classes and calls | `SetTag` (stage A2, `SetTag1171`), `WeighedRandom` and its items (`WeighedRandom1165`, which are also `WeightedEntry`s), `PlacedBlockTrigger`, `Lantern` and `GrassPathBlock` under their 1.17 names, Forge 36 `EnderTeleportEvent` (NeoForge's teleport event; built ones are the ender subclass, without damage), humanoid, player and book models built in code (the mesh baked from the old size arguments; the body parts are writable so subclasses can replace them), `ElytraLayer` and `ItemInHandLayer` given the game's model set and item renderer, `Screen.addButton` (`addRenderableWidget`), `AbstractWidget.renderToolTip` (the widget's own override; vanilla widgets draw their tooltips themselves) | `Render1165`, `Misc1165` |
| Forge 36 vertex pipeline (batch 9) | `IVertexConsumer`, `BakedQuadBuilder`, `VertexTransformer`, `TRSRTransformer` and `LightUtil` (removed in Forge 39) are stand-ins that keep Forge's element-by-element packing on the host's vertex formats; `BakedQuad.pipe(consumer)` feeds a quad through them. The host's block format has no padding element, so it has five elements where Forge 36's had six | `client/pipeline/*1165` |
| Batch 9 calls | `ServerResources`/`DataPackRegistries` (`ServerResources1165`: recipes and advancements of the reload, the running server's resource manager), the world generation seed methods that answered the seed (`setBaseChunkSeed`, `setFeatureSeed`, `setLargeFeatureSeed`, `seedSlimeChunk`), `PerlinSimplexNoise` from an octave stream, `SpawnData` built, saved and read (one entry weighs 1; the spawner's next entry is writable), `getSlipperiness` (calls and overrides: `getFriction`), sounds built without a random, `ItemOverrides.resolve` (calls and overrides; seed 0), `addVertexData` (`putBulkData`), `TerrainParticle.init(pos)`, Forge's tooltip stack hooks (nothing to remember now) | `Misc1165`, `Render1165` |
| Hand rows over generated ones | The loader let a generated class row override a hand row for the same 1.16 class; now the hand row wins. The 1.16 tickable block entity interface and the alpha state shard therefore become their stand-ins instead of 1.17's `TickingBlockEntity` and `ShaderStateShard` | `Mc1201Tables` |
| Batch 10: tools | Forge 36 `ToolItem(damage, speed, tier, Set<Block>, props)`: the set becomes a generated block tag (`legacyconnector:forge36_digger_<n>`, read when the data pack is built), then the later stages' `DiggerItem` rows apply. Tool modification: `state.getToolModifiedState(world, pos, player, stack, toolType)` asks NeoForge's `getToolModifiedState(context, ability, false)` (event and block); a block's override is bridged from NeoForge's call (the context's parts, the ability's tool type); its super call answers Forge 36's default (axe strips, shovel makes paths, hoe tills grass, paths and dirt). `BlockToolInteractEvent.getToolType()`, `isToolEffective` through `IForgeBlockState` and `ForgeHooks.isToolEffective(world, pos, stack)` | `Harvest1165` |
| Batch 10: tooltip post events | Forge 36's `RenderTooltipEvent.PostBackground`/`PostText` (NeoForge has no post event), posted from `GuiGraphics.renderTooltipInternal` (mixin `GuiGraphicsTooltipPost1165Mixin`): `PostBackground` right after the background, where the pose moves to the tooltip's depth and before the text (Forge 36's order), `PostText` after the text and images. The box is measured as vanilla measured it after NeoForge's `Pre` (position, font); the lines are the tooltip's text lines as drawn, rebuilt as styled text from its text components | `v1_16_5/client/Tooltips1165` |
| Batch 10: from the server runs | `mods.toml` versions FML 4 refuses (`v1.1`, an unexpanded `${version}`; it wants a leading digit: the manifest's version, a dropped `v`, else a `0-` prefix), `IRecipeType.register("modid:name")` (1.21.1 put it under `minecraft:`), `Util.ioPool()`, `DyeColor.getTag()`, `ForgeTagHandler` (`ForgeTagHandler1165`; defaults of optional tags are not added), `UseHoeEvent` (`UseHoeEvent1165`, posted from NeoForge's tool modification event for a player's real tilling: cancelled, nothing happens; `ALLOW`, the hoe takes a point of damage and the block is left to the mod), `ResourceLocation`'s 1.16 fields and `String[]` super call for a subclass, config comments of blank lines only (left out), `ModConfig(type, ForgeConfigSpec, ...)`, `ForgeRegistries.LOOT_MODIFIER_SERIALIZERS` read as a field (stage B's table) | `Forge1201Transformer.modVersion`, `Misc1165`, stand-ins |
| Batch 10: two loader fixes | A mod's own static method was redirected by an ancestor's instance-method row of the same name and descriptor (a `VerifyError`); a method reference to a renamed method whose return type widened (`this::addButton`) now goes through a trampoline whose call is cast back | `Mc1201Migration` |
| Batch 11: from server run 5 and 6 | A mod's own registry asked for by entry class before it has a name (`DeferredRegister.create(Thing.class, modid)`, named later by Forge 36's `makeRegistry(name, builder)`): the register starts under a provisional key and takes `modid:name` (with the holders it gave out) when `makeRegistry` runs. `TagsUpdatedEvent` and its `VanillaTagTypes`/`CustomTagTypes` (posted after NeoForge's), `ThreeConsumer` and login message consumers given as one, `ForgeWorldType` (kept, not offered), `ForgeRegistries.DECORATORS` (a registry of the layer), the coral material, 1.16's tree builder, `SimpleStateProvider`'s constructor, 1.17's `MushroomBlock(properties)`, the barrier particle | `Registries1182`, stand-ins |
| Batch 11: world generation (stage A2) | 1.16 decorating shortcuts `range(n)`, `chance(n)`, `countRandom(n)`, `RangeDecoratorConfiguration(bottom, top, max)` (absolute heights, as 1.16 placed them), `DEPTH_AVERAGE` (a triangle around the baseline), `WATER_LAKE`, `ColumnPlacer(min, extra)`, 1.16's `Features.Decorators` constants; a mod's own decorator (`FeatureDecorator`/`SimpleFeatureDecorator` subclass) now runs, as the layer's placement modifier with a `DecorationContext` of the chunk | `Features1171`, `FeatureDecorator1171`, `Placements1171` |
| Batch 12: registry events (server runs 9 to 19) | Forge 36's `RegistryObject.updateReference` (a `DeferredHolder` binds itself), `GameData.makeRegistry` by reflection and `GameData.getWrapper`, `RegistryBuilder.tagFolder`, `IForgePacketBuffer` (Forge 37's name), `ReverseTagWrapper`, `setRegistryName` typed as the loot modifier serializer, 1.17's `RegistryLookupCodec`, 1.16 point types and villager professions made in code (records since 1.19), `PoiType.registerBlockStates`, `ArmorItem.ARMOR_MODIFIER_UUID_PER_SLOT`, 1.16's music disc constructors (a long length: 1.21's jukebox stops a song when its length runs out), 1.16's static `Level.isInWorldBounds`/`isOutsideBuildHeight`, `Block.box`/`Shapes.box` with inverted bounds (empty, as in 1.16), `durability(0)` (not damageable), a class-level `@ObjectHolder` namespace for its fields' holders, rails without `WATERLOGGED`, a block entity built while its own type is being made, fluid attributes read before NeoForge binds the fluid types, `TopSolidHeightMapDecorator`/`BaseHeightmapDecorator`, `VanillaBiomes.theVoidBiome()` |
| Batch 12: layer fixes found by the runs | Legacy mods build blocks and items while they construct, in parallel: adding their holders to the registry's holder map is now serialized (two threads at once lost entries: "Missing intrusive holder"). A legacy registry event handler that throws a plain `Error` (a mod's mixin accessor whose target is gone) is contained and the mod quarantined, instead of stopping the start. At freeze, objects a 1.16/1.17 mod built and never registered are dropped with a warning (those versions had no intrusive holders; mods build blocks their config turns off): the translated jar's provenance file now records its source version, and objects built during construction are traced to the jar that built them |
| Saved data | `WorldSavedData(String)`: the name is kept beside the object (`set(data)` stores under it); `computeIfAbsent(Supplier, String)` and `get(Supplier, String)` call the mod's own `load(CompoundTag)` through 1.21.1's `SavedData.Factory` | `Saved1165` |
| Menus and slots | `AbstractContainerMenu.clicked` and `Slot.onTake` returned a stack until 1.17: calls get it from a helper, a mod's override answers the new void method (bridge), and a `super` call keeps the call and pushes the old value after it (`=ret:` rows) | `Misc1165`, `mc-bridges.tsv` |
| Model loader | Forge 37 renamed `ModelLoader` to `ForgeModelBakery` | `forge-classes.tsv` |
| Small API breaks | `Mth.sqrt(double)` (float), `Inventory.getCarried/setCarried` (moved to the menu), `isAir(getter, pos)`, `Slot.onTake` (returned the stack), `Entity.remove()/remove(boolean)/removed`, `Block.hasTileEntity` | `Misc1165` |

## Known limits

- A mod's own override of `Entity.remove()` is no longer called: 1.17 replaced it with `remove(RemovalReason)`.
- Tooltip post events: the lines are the tooltip's text components as drawn (wrapped); image components have no line.
- `ForgeWorldType`: a mod's world type loads but is not offered on the create-world screen (1.21.1 presets are data; their generator needs a codec).
- The barrier particle (1.16 `ParticleTypes.BARRIER`) is smoke: since 1.18 the barrier icon is `BLOCK_MARKER` with a block state, not a simple particle type.
- A mod's decorator in a placed feature that is written out as data (it never is by the game itself) is written as a modifier that keeps the position.
- A register asked for by class keeps the provisional registry key in any `ResourceKey` the mod read from it before `makeRegistry(name)` named it.
- A digger's block set makes those blocks correct for drops with the item (1.21.1's tool rule), where Forge 36 left drops to the tier and tool type.
- A block's tool modification override is asked for NeoForge's simulated questions too, and gets a null tool type for abilities 1.16 did not have.
- An item with several tool types gets one `Tool` component; blocks above its best harvest level are denied for all of them.
- `@CapabilityInject` is filled when the class initializes, not when the capability is registered; a capability of an installed mod is there from the start.
- Renderers bound in `FMLClientSetupEvent` are registered in vanilla's provider maps directly; if NeoForge has already built the renderers by then,
  they appear after the next resource reload (not checked in a client).
- Render types: the shader is the core one for the format, not one matching the mod's exact state (no alpha cut-off on the position formats, no fog
  for formats without it); `TextureStateShard()` (1.16's "no texture") and `MinecraftForgeClient.getRenderLayer()` are not adapted.
- Model parts: a mod class extending 1.16's `ModelRenderer` cannot extend the final 1.21.1 class; vanilla models' constructors (`BipedModel(float)`
  and the like, which 1.17 replaced with baked roots) are not adapted.
- A 1.16 music disc has a length of 20 minutes (1.16 had none): the jukebox's comparator signal lasts that long after the sound ends.
- `Level.isInWorldBounds(pos)`/`isOutsideBuildHeight` as 1.16 static calls check the widest height a 1.21 level can have, not the level's own.
- A 1.16 villager profession or point type made by subclassing (records since 1.19) is not adapted; one made with the constructor is.
- `RegistryBuilder.tagFolder`: a mod registry's tags are read from NeoForge's folder for its name, not the mod's old folder.
- AE2 8: its mixin accessor of 1.16's `Features` (gone) stops its feature registration; the failure is contained and AE2 is left out.
- Banner patterns a 1.16 mod names (`BannerPattern.RHOMBUS_MIDDLE` and the like) are the vanilla patterns; a mod's own pattern made with
  `BannerPattern.create` is not offered on looms.
- Surface builders: a 1.16 biome's surface builder (`Builder.surfaceBuilder`, `ConfiguredSurfaceBuilders`) does not change the biome. Since 1.18 the
  dimension's surface rules give the surface; a modern overworld gives every biome the grass and dirt of 1.16's default builder, so sand, gravel or
  mycelium surfaces of mod biomes are lost.
- A 1.16 dimension's `noise_settings` (`noise` sampling and slides, no noise router) cannot be converted; the dimension that uses it is left out
  (Blood Magic's dungeon dimension). Its dimension type loads (height 256 from y 0 when it names none).
- 1.16 mods that register command argument types in common setup (after the registries froze) have them left out; a client may not receive those
  commands (not checked in a client).
- Runtime lookups of a `forge:` tag by string (Resourceful Bees' bee data) find nothing: only data packs get the `forge:` to `c:` tag conversion.
- Equal direct placed features that translated mods add to biomes are shared (one instance per value), as vanilla's feature index expects.
- Forge 36 to 37 class moves: `gen` rows of `forge-classes.tsv`/`forge-members.tsv`, from `tools/dev/forge_class_moves.py` over two
  `tools/compat/forge_api_index.py` indexes (Forge 36.2.39 universal with `--rename forward/1.16.5/mc-classes.tsv`; Forge 37.1.1 universal, fmlcore
  and javafmllanguage; the jars come from Forge's Maven at development time and are never committed). Forge 37's interim packages (`fmllegacy`,
  `fmlclient`, `fmlserverevents`) are renamed again by stage A2's table. Of the generated member rows only one-to-one pairings are kept: 1.16 SRG
  ids (`func_`/`field_`, already Mojang names after A1) and many-to-one guesses (removed `ElementType` constants paired with `LAYER`) are dropped.
  109 Forge 36 classes have no Forge 37 counterpart (the script's "gone" list); the ones mods use are hand rows or stand-ins.

## Link numbers (ATM 6, 350 jars with code)

Offline link check: `./gradlew gap1165 -Pgap.translate=true -PgapJars=<ATM 6 jars> -PtargetJars=@<list> -PgapReport=<report>`. "Link" = no
unresolved Minecraft/Forge symbol after translation; "but for other mods" = only symbols of other mods or libraries are missing. Since this work the
survey indexes FML when the FML loader jar is among the targets (it used to count every `net/neoforged/fml/` reference as present, which hid Forge
36 classes renamed into that package), and it counts the helper classes of every forward stage as present.

| Run | Link fully | Link but for other mods | Total |
|---|---|---|---|
| Raw (names only, no stage A1 tables) | 7 | 0 | **7** (2.0%) |
| Stage A1 plumbing and name step, before adapters | 13 | 3 | **16** (4.6%) |
| First adapters (config, tool types, Forge class moves, block entities, GL) with A2's tags and tick lists merged | 30 | 10 | **40** (11.4%) |
| Second batch (renderers, capabilities, extension points, ISTER, small API breaks; FML now indexed) | 21 | 6 | **27 (7.7%)** |
| Third batch (render types, saved data, menus, FML class moves, recognition by class references) | 42 | 13 | **55 (15.7%)** |
| Model parts, generated Forge 36 -> 37 class table, stage A2 merged (block entity save and update packet, Forge 37 -> 38 moves, decorators, structures) | 45 | 16 | **61 of 349 (17.5%)** |
| A2 tag rows merged | 46 | 18 | **64 of 349 (18.3%)** |
| Batch 4 (removed and reshaped API, renamed overrides) and recognition of jars with lax metadata | 50 | 22 | **72 of 349 (20.6%)** |
| Batch 5 (registries, resource listeners, loot numbers, block entity places, structure boxes, buckets) | 51 | 23 | **74 of 349 (21.2%)** |
| Batch 6 (1.16 ids whose obfuscated name ends in `_`, block and block entity override bridges, loot table drops) | 53 | 27 | **80 of 349 (22.9%)** |
| Batch 7 (Forge tag constants, cauldrons, profiles, menus, smaller calls) | 55 | 36 | **91 of 349 (26.1%)** |
| Batch 8 (HUD element events, models built in code, weighted random, set tags, renamed classes) | 60 | 38 | **98 of 349 (28.1%)** |
| Batch 9 (Forge 36 vertex pipeline, server resources, world generation seeds, spawner data, sounds, hand class rows) | 61 | 40 | **101 of 349 (28.9%)** |
| Batch 10 (tools and tool modification, tooltip post events, `addButton` references, fixes from the first server runs; 2030 symbols left, 2045 before) | 61 | 40 | **101 of 349 (28.9%)** |
| Batch 11 (server run fixes, registry named later, tag update events, world generation shortcuts and mods' own decorators; 2012 symbols left) | 61 | 40 | **101 of 349 (28.9%)** |

## Server runs

First runtime signal (2026-12-15, not a client): a dedicated server (`runServerSubTest`, own run folder and port, fresh world and config) with the 101
ATM 6 jars that link and the 32 jars they require (133). Each run is a fresh folder: the quarantine leaves a mod that failed out of the next launch.

| Run | Stops at | What failed, by cause |
|---|---|---|
| 1 | mod discovery | 6 `mods.toml` versions FML 4 refuses (fixed) |
| 2 | mod construction, 14 mods | recipe type ids (3 mods), a static-method redirect `VerifyError` (Botania), loot modifier serializer field (2), `Util.ioPool`, `DyeColor.getTag`, `ForgeTagHandler`, a blank config comment (AE2), `UseHoeEvent` (CoFH Core), `ResourceLocation` fields (ValkyrieLib), world generation decorators (A2), a mod's own registry by class (Blood Magic) |
| 3 to 5 | mod construction, 8 mods | each failing mod's next gap: Silent Gear (Forge's internal network handshake), Botania (`ForgeWorldType`), KubeJS (a `Material` field), RFTools Base (`SimpleFeatureDecorator`, A2 world generation), Ars Nouveau (1.16 tree configuration builder), Blood Magic (its own registry asked for by class before `makeRegistry(name)` names it), Integrated Dynamics (a particle that is null), Mekanism (its `ModConfig` subclass, fixed in run 5; then Forge 36's `TagsUpdatedEvent.VanillaTagTypes`) |
| 6 | mod construction, 5 mods | Silent Gear, KubeJS and Blood Magic now construct (the registry named later works at runtime). Left: Botania (1.17's `MushroomBlock(properties)`), Mekanism and RFTools Base (`ForgeRegistries.DECORATORS`), Ars Nouveau (`SimpleStateProvider`'s constructor became protected), Integrated Dynamics (the barrier particle read as null); all fixed for run 7 |
| 7 | mod construction, 3 mods | RFTools Base and Integrated Dynamics construct. Left: Botania (a helper's parameter type), Mekanism (1.16's `TopSolidHeightMapDecorator`, which it subclasses), Ars Nouveau (`VanillaBiomes.theVoidBiome()`); fixed for run 8 |
| 8 | mod construction, 1 mod | Botania and Ars Nouveau construct. Left: Mekanism, at its next gap (Forge 36's `IForgePacketBuffer`). 132 of the 133 jars construct; the server stops there because one mod failed |
| 9 | registry events, about 12 mods | All 133 jars construct (Mekanism left out by the quarantine of run 8). The registry events fail on `updateReference`, `GameData.makeRegistry`, inverted shapes, a rail without `WATERLOGGED` (the freeze), loot serializer names, a null block entity type |
| 10 to 12 | registry events | Mekanism's next gaps (`tagFolder`, fluid attributes before the fluid types, `ReverseTagWrapper`, the armor UUIDs); 4 mods left after the fixes of run 9 (Resourceful Bees' professions, `durability(0)`, Thermal's class-level holder namespace, AE2) |
| 13 to 14 | registry events | "Missing intrusive holder": the holder map race above (showed once Mekanism constructed in parallel with the others); then Mekanism's static `isInWorldBounds` at the block bake |
| 15 to 18 | registry freeze | AE2's accessor stopped the start (now contained); objects 1.16 mods built and never registered (rsgauges' switched-off blocks, Botania's items after its disc constructor failed) |
| 19 | setup phase | The registries freeze. Common setup and deferred work fail for 10 mods (Patchouli's `BlockStateParser` and Mekanism's `PredicateManager` stop the start; client classes on the server, reflection on `Item.maxDamage`, `BannerPattern.create`, `BiomeManager.BiomeEntry`, an ingredient as an item stack); next batch |
| 20 to 27 | setup, data reload | Deferred work contained per mod; Forge's item fields read by reflection (`ReflectedItemFields1201`); 1.16 `BiomeManager` entries; a global loot modifier serializer whose class the datagen pass had emptied (its super is now kept); 1.16 banner pattern constants (`Banners1192`) and `addPattern(BannerPattern, DyeColor)` |
| 28 | server start | Architectury's `ClimateSettings.precipitation` (1.19.4 made it a boolean), Botania's `DefaultUncaughtExceptionHandler(log4j Logger)` (slf4j since 1.18); fixed |
| 29 to 33 | level preparation | `Index -1 out of bounds` in `applyBiomeDecoration`: equal but distinct direct placed features added to several biomes, which vanilla's feature index merges into one entry and then looks up by identity. Translated mods' direct features are now interned per biome modifier pass (`Biomes1182`) |
| 34 to 35 | spawn generation | Mekanism's 1.16 `Feature.place(level, generator, random, pos, config)` override (bridged to `place(FeaturePlaceContext)`); 1.16's `IChunk` was an interface (`mc-uninterfaces.txt`) |
| 36 | spawn area, 18% | A spawn check handler called `getEntity()` for a `LivingEntity` on `MobSpawnEvent` (NeoForge answers the `Mob`); fixed |
| 37 to 41 | after "Done" | **The server finishes starting.** Then server-start handlers: Patchouli reads `MinecraftServer.resources` by reflection (a stand-in field answers 1.16's `ServerResources`, `ReflectedFields1165`), casts its resource manager to the reloadable one and registers a loader at server start (`LateReloadListeners1165` adds it to later reloads); Cyclops Core's info book misses Integrated Dynamics' sections because Integrated Dynamics' registration failed on 1.16 surface builders and `VanillaBiomes.defaultSpawns()` (fixed), then on `WeightedStateProvider` (separate branch) |
| 42 | **complete** | Same folder, so the quarantine of run 41 leaves Integrated Dynamics and Ars Nouveau out: the server starts, generates the overworld (1466 chunks, mobs spawning), runs the 700-tick test, saves and stops cleanly. One silent-failure check failed (FTB Library's `FluidHandlerItemStack$Consumable`) |
| 43 | after "Done" | Fresh folder: silent-failure checks 9 of 9; Blood Magic's dimension type loads (its 1.16 `noise_settings` cannot); Cyclops Core's info book again (Integrated Dynamics, as in run 41) |

## Testing

- Unit tests: `Mc1165JarsTest` (recognition), `Stage1165TablesTest` (rows parse, every helper row names a static helper method of the descriptor
  the rewrite calls), `Mc1201TablesAuditTest` (stand-in super classes).
- Jars in `mods/1.16.5/` (or anywhere in `mods/`, recognised by their `mods.toml`). Test jars are user-supplied and gitignored; never commit them.
- Server runs: see [Server runs](#server-runs). Nothing has been played in a game client.
