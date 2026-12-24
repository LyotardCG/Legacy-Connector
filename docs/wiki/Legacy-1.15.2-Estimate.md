# Estimate: legacy 1.15.2 Forge mods on NeoForge 1.21.1

Research note, 2026-12-21. Offline only: no game, no server, no Gradle run, no downloaded jar executed. Back to [Home](Home.md); the stage it feeds is
[Legacy-1.16.5](Legacy-1.16.5.md), the plan is [the 1.16 to 1.19 plan](Legacy-1.16-1.19-Plan.md), the sister estimates are
[1.16.5](Legacy-1.16.5-Estimate.md) and [1.18.2](Legacy-1.18.2-Estimate.md).

## Verdict

1.15.2 (Forge 29 to 31; Forge 28 is 1.14.4) fits the in-place Forge pipeline as **one more forward stage in front of 1.16.5**: `1.15.2 -> 1.16.5 -> 1.17.1 -> 1.18.2 -> 1.19.2 -> 1.20.1 -> 1.21.1`.
Everything the existing stages A1 to D give a 1.16.5 jar applies to it unchanged; the new work is (1) a name step for 1.15.2's own names, (2) the
tables of one new stage, "A0" (1.15.2 to 1.16.5), and (3) a handful of structural passes for what 1.16 reworked and a table cannot say.

Size: the plumbing and name step are about a day of work (everything has a template: `Mc1165Jars`, `Mcp1165Names`, `genSrgMojang1165`). The tables for the
top of the worklist (a few hundred rows) are two to three days. The honest ceiling is set by the 1.16 rework of dimensions and world generation and by
the 1.16.5 chain behind it: **a 1.15.2 jar can link at most as often as a 1.16.5 jar does** (1.16.5 today: 40 to 48 percent of the Modrinth top 400),
and the stage itself can realistically take 60 to 75 percent of the jars whose only gaps are 1.15 to 1.16 deltas. Projected first-month result: 30 to 40
percent of a 1.15.2 corpus links; 45 percent is the ceiling. This is a long tail again, like 1.16.5 (see "What a table cannot express").

## Where the numbers come from

| Number | Source |
|---|---|
| Mojang names, hierarchy and members of 1.15.2 and 1.16.5 | each version's `client_mappings` (`client.txt`) and `client.jar` from the version manifest (`piston-meta.mojang.com`), read by `tools/compat/forward_delta_mojang.py` (class files parsed directly, obfuscated names mapped back through `client.txt`) |
| MCP class names and `func_`/`field_` ids of the jars | MCPConfig `1.15.2-20200515.085601` and `1.16.5-20210115.111550` `config/joined.tsrg` (tsrg1: obfuscated class, MCP class, ids), the same inputs `:loader:genSrgMojang1165` uses for 1.16.5 |
| Forge API | the universal jars `forge-1.15.2-31.2.57` and `forge-1.16.5-36.2.39` (Forge classes only, member ids mapped through the same tsrg) |
| The corpus | `fetch_probe_mods.py 1.15.2 test-mods-1152` (Modrinth, Forge, 1.15.2): 200 jars (193 ranked downloads, 7 required dependencies; 44,298 classes). Gitignored, never committed. Modrinth has few 1.15.2 mods (the version predates the site's growth), so the corpus is small and skewed to utility, client and library mods |

All reference counts below are "jars that reference it", from the constant pools. A reference is turned into Mojang 1.15.2 names, then looked up in the
1.16.5 API (the class itself, the member in the class or its supertypes). Nothing is executed. A reference the 1.15.2 API does not have either (a mod's
own class, another mod's API) is not counted.

## What 1.15.2 and 1.16.5 look like in Mojang names

Mojang's names are the same internal names across versions, which is what makes the diff small: most of the API does not move.

| | 1.15.2 | 1.16.5 |
|---|---|---|
| Minecraft classes (`net/minecraft`, `com/mojang`) | 5,136 | 5,445 |
| gone from 1.15.2 | 463 (130 are Realms screens, no mod uses them; about 300 matter) | |
| new in 1.16.5 | | 772 |
| of the gone ones, a class of the same simple name exists in 1.16.5 (a package move) | 40 | |
| methods of shared classes without a same-name, same-parameters twin in the 1.16.5 hierarchy | 4,909 of 38,593 (12.7%) | |
| fields gone | 861 of 17,940 (4.8%) | |
| Forge classes | 1,121 (31.2.57) | 62 gone, 154 new (36.2.39) |

Largest removals by class: `LevelData` (140 members: the world info split into `ServerLevelData` / `ClientLevelData` and dimension data), `RenderSystem` (70), `MinecraftServer` (70),
`Option` (69), `Entity` (54), `Biome` (46 members), `Block` (35), `Feature` (33). By package: `world/level/biome` (84 classes), `levelgen/placement` (25),
`levelgen/feature` (22), `levelgen/feature/configurations` (13), `world/item` (9), `tags` (7), `network/protocol/game` (8).

## Measured delta of the corpus (the worklist)

`tools/compat/forward_delta_mojang.py test-mods-1152 --work <dir>`: 200 jars.

| | |
|---|---|
| jars with no gap at all against 1.16.5 (Minecraft and Forge symbols the scan can judge) | 47 of 200 |
| jars with at most 3 distinct gap symbols | 82 |
| jars with at most 10 | 120 |
| distinct gap symbols | 506 changed-signature, 398 missing-member, 95 missing-class, 125 removed-override |
| jars hit per kind | signature 135, member 124, class 108, override 41 |

"Signature" is the largest and the cheapest kind: the method kept its name and lost or gained a parameter or changed a class in the descriptor, so it
is a row of `mc-calls.tsv`, `mc-bridges.tsv` (an override) or a class rename. Top of the list by jars (the full ranked list comes from the script;
the 2026-12-21 run is summarised in the corpus section of [Legacy-1.15.2](Legacy-1.15.2.md)):

| Jars | Symbol (Mojang names) | 1.16 change | Expressed as |
|---:|---|---|---|
| 46 | class `Dimension` (+ `DimensionType.OVERWORLD`/`NETHER`/`THE_END` 29/13/8, `getId`, `getByName`, `Level.getDimension()` 33, `LevelAccessor.getDimension` 13, `MinecraftServer.getLevel(DimensionType)` 30) | dimensions rewritten around `ResourceKey<Level>`, `DimensionType` became data, `Dimension` removed | class stand-in + call rows (`DimensionType` constants to `Level.OVERWORLD` keys, `getDimension().getType()` helper); the structural part below |
| 45 | `Block$Properties` and `Block.<init>(Properties)`, `SlabBlock/WallBlock/StairBlock/RotatedPillarBlock.<init>` (33 + 14 + 11 + 9) | `Block.Properties` became `AbstractBlock.Properties` (Mojang: `BlockBehaviour$Properties`) | one class row, the constructors follow by descriptor |
| 46 | `Component.getColoredString()` (190 jar-uses over `Component`) , `getString(int, Consumer)`, `append(String/Component)`, `withStyle`, `deepCopy`, `Style.setColor/setClickEvent/setHoverEvent/setUnderlined`, `Style.<init>` | `ITextComponent` immutable `Style` API, `Style.setColor` to `withColor` | call rows (the `Style` mutators return a new `Style`: a helper per mutator and a pass for the in-place use) |
| 40 / 35 / 37 / 30 / 18 | `Font.draw(String,F,F,I)`, `drawShadow`, `Button.<init>(IIIILString;OnPress)`, `Screen.render(IIF)`, `EditBox.<init>`, `GuiComponent.blit/fill` | rendering takes `PoseStack` first; widget text is a `Component` | call rows + bridge methods for overrides (`render(int,int,float)` to `render(PoseStack,int,int,float)`), helpers building an identity `PoseStack` |
| 32 / 31 | `UseOnContext`, `BlockPlaceContext` | moved to `world/item/context` | two class rows |
| 24 / 12 | `SharedMonsterAttributes`, `BaseAttributeMap`, `LivingEntity.registerAttributes` override (9) | attributes rework: `AttributeSupplier`/`AttributeModifierMap`, registered through an event | stand-in class `SharedMonsterAttributes` (its constants read the registry), override bridge `registerAttributes` to the attribute-creation event |
| 19 / 15 / 6 / 5 | `ItemTags$Wrapper`, `BlockTags$Wrapper`, `FluidTags$Wrapper`, `EntityTypeTags$Wrapper` | `Tag.Named`, tags in `ITag` | class stand-ins keyed to the later `TagKey` machinery the 1.16.5 chain already has (stage A1 has `Tag.Named`) |
| 29 / 20 | `BlockEntity.load(CompoundTag)` and `save` (11 jars override them) | `load(BlockState, CompoundTag)` | bridge rows (stage A1 already bridges the 1.16.5 shape) |
| 20 / 11 | `Player.sendMessage(Component)` | `sendMessage(Component, UUID)` | call row (nil UUID) |
| 13 / 12 / 10 | `Biome.SpawnerData`, `Biome.addFeature`, `Biome.getMobs`, `Feature.<init>(Function)`, `FeatureDecorator`, `NoneFeatureConfiguration.deserialize` | features and placements to codecs; `Biome` assembled by builders and now immutable | the hard part: see below |
| 12 | `Language`, `BlockPos$PooledMutableBlockPos` | moved / removed | class row, helper |
| 9 | `LootItemCondition$Serializer`, `LootItemConditions.register`, `LootItemFunction$Serializer` (7) | loot condition serializers became `ILootSerializer` | pass over the serializer classes (sig + override: the JSON serializer interface gained a codec-less variant) |

(Counts in the first column are jars of the 200; two figures mean separate rows.)

The 41 jars with an inherited-method override gap are the bridge-method candidates: `load`/`save`, `getStateForPlacement` (the context class move),
`createBlockStateDefinition` (an `AbstractBlock` signature), `getFluidState`, `getShape`, `interactEnemy`, `isRedstoneConductor`, `isValidSpawn`, `updateShape`,
`getRenderShape`, `registerAttributes`, `getTickDelay`, `canDestroySpecial`, `setRemoved`: mostly renamed or re-parameterised `Block`/`Entity` overridables,
which `mc-bridges.tsv` already expresses (one row per override, the same mechanism the 1.16.5 to 1.17.1 stage uses for `Slot.onTake`, `AbstractContainerMenu.clicked`).

## Mappings

- 1.15.2 jars use MCP class names (`net/minecraft/util/math/Vec3d`, `net/minecraft/block/Block`) and SRG ids (`func_`, `field_`) of MCPConfig 1.15.2. The SRG ids are
  **mostly the same ids as 1.16.5's** (`func_70071_h_` is `tick` in both), but not always: MCPConfig re-numbers a method whose signature changed, and an id can end up on another
  member. The safe route is the one `Mcp1165Names` takes: rename the jar to Mojang's names **of its own version first**, then let the stage table speak Mojang names.
- Build-time tables, never committed, same task as 1.16.5: `srgMojangTables('1.15.2', '1152', configurations.mcpconfig1152, <Mojang 1.15.2 client.txt url, sha1>)` in `loader/build.gradle`
  (MCPConfig `de.oceanlabs.mcp:mcp_config:1.15.2-20200515.085601@zip`; client.txt URL `piston-data.mojang.com/v1/objects/1fbf9f0bc9c326af859b3ccf71c2a8f5edc47ef8/client.txt`, its SHA-1 is the object name).
  Output: `legacyconnector/mappings/1.15.2/{srg-mojang.tsv, mc-classes.tsv, srg-identity-changes.tsv (empty)}`, exactly the 1.16.5 shape (tsrg1: the `header.split(' ').length == 2` check already handles it).
- 1.14.4 (Forge 28) shares the shape (MCP names, Forge 28 loader); the 1.14 worker's table can reuse the same task with `1.14.4-20200514.083139`.
- Mod names of Forge 1.15.2 are official-free: Forge 1.15.2 jars were built against MCP `snapshot`/`stable` names and reobfuscated to SRG, so every jar is on the MCPConfig names above and none is on Mojang's. (Forge 1.16.5 jars built with official mappings are already reobfuscated to SRG and thus the same.)

## How a stage is expressed in the existing machinery

| 1.15 to 1.16 change | Mechanism | Cost |
|---|---|---|
| class moves and renames (`UseOnContext`, `Block$Properties`, `Language`, `ITextComponent` stays, `Vec3d` to `Vector3d` is MCP-only and vanishes in Mojang names, `AbstractBlock`) | `forward/1.15.2/mc-classes.tsv` (old, new, provenance), keyed by Mojang 1.15.2 name, composed into the chain by `ForwardStage.composeRenames` | about 40 rows from the script (same simple name) plus a few curated |
| method and field renames (`getColoredString` to `getString`, `Style` mutators, `getDimension`) | `mc-members.tsv`; the script's `sig`/`member` rows are the candidate list; generated rows (`gen`) from a version index, curated rows (`hand`) win | 100 to 200 rows |
| changed parameters, removed parameters (`Player.sendMessage`, `Font.draw`, `Screen.render`, `Style.<init>`, `CompoundTag.isEmpty(String)`) | `mc-calls.tsv`: a call becomes a static helper in `org/kylepitcock/legacyconnector/v1_15_2/migrate/` | 150 to 300 rows plus about 40 helper methods |
| overridden methods whose shape changed (`render`, `load`, `registerAttributes`, `getStateForPlacement`, `updateShape`) | `mc-bridges.tsv` (override: new name and descriptor, argument map, result adapter) | 40 to 80 rows |
| abstract methods 1.16 added that a 1.15 class never wrote | `mc-defaults.tsv` | a few |
| constants that moved (`DimensionType.OVERWORLD`, `SharedMonsterAttributes.MAX_HEALTH`, `Blocks`/`Items` unchanged) | `mc-fields.tsv` (old field to a helper producing the value) | 30 to 60 rows |
| interface <-> class flips | `mc-interfaces.txt` / `mc-uninterfaces.txt` | a few |
| Forge 31 to Forge 36 API (`DimensionManager`, `ModDimension`, `IShearable`, `WorldTypeEvent`, `RegisterDimensionsEvent`, `GetCollisionBoxesEvent`, `HarvestDropsEvent`, `IForgeDimension`, `fml.DeferredWorkQueue`, `ExistingFileHelper` move, `GuiScreenEvent.ActionPerformedEvent`) | `forge-classes.tsv`, `forge-members.tsv`, `forge-call-rewrites.tsv`: renames of Forge classes, or `hand` rows to layer classes | 62 Forge classes are gone: about 25 matter; the rest are renames or small stand-ins |
| ctor / event signature changes of Forge-registered content (`Feature` constructors, `LootItemCondition.Serializer`, `Biome` building) | transformer passes (`Feature1152Pass`, `LootSerializer1152Pass`) | see below |

Rows are keyed by the final (host) names exactly as in the neighbouring stages; `Mc1201Tables.forSource("1.15.2")` composes the new stage with A1 to D
(class and member renames composed; for calls, fields and lambdas the earlier stage's row wins on the same key).

## What a table cannot express (the real cost)

1. **Dimensions (1.16's biggest rewrite).** 1.15 mods register a `ModDimension` and a `Dimension` subclass (`RegisterDimensionsEvent`, `DimensionManager.registerDimension`),
   read `world.dimension.getType()` (a `DimensionType` object with `getId()`/`getRegistryName`), and test `world.dimension instanceof OverworldDimension`. 1.16 has data-driven
   `DimensionType`s, `ResourceKey<Level>` and a `Dimension` that is only a stem. 1.16.5's own chain already has a dimension story for 1.16 mods (`dimension_type`/`dimension` data
   written by the layer, the 1.16 `Dimension`/`DimensionType` shapes the survey saw). A 1.15 `ModDimension` has to become the same data. Needs a stand-in `Dimension` class, `DimensionManager`/`ModDimension`
   adapters in `v1_15_2/migrate`, and a call helper for `DimensionType.OVERWORLD` and friends. This is the one place where the corpus counts (46 + 33 + 30 jars) justify real adapter code.
2. **World generation.** 1.15 `Feature<C>` has `Function<Dynamic<?>, C>` constructors, `Biome.addFeature(Decoration, ConfiguredFeature)`, `Placement`/`ConfiguredPlacement`/`IPlacementConfig`,
   `SurfaceBuilder`, `ChunkGenerator<C>` with `ChunkGeneratorType`, `BiomeProvider` with `BiomeProviderType`, Dynamic (DFU) deserialization everywhere. 1.16 replaces the Dynamic with codecs
   and builds biomes immutably. The 1.16.5 chain has features/placements/surface builder adapters and a biome-modifier bridge; 1.15 sources change shape in ways that mostly only the
   constructor and `deserialize` methods differ: a pass (`Feature1152Pass`) that adds a codec built from the dead `deserialize`. Biome registration (`Biome` constructed with `Biome.Builder`
   and `addFeature` calls in the constructor) needs a replay adapter into 1.16's `BiomeGenerationSettings`/`MobSpawnSettings` before the 1.16.5 chain turns them into NeoForge biome modifiers.
   `ChunkGeneratorType`/`BiomeProviderType`/`LevelType` mod worldtypes are unlikely to be saved (rare: 7 / 5 / 5 jars; skip, soft links).
3. **Attributes.** `SharedMonsterAttributes` and `registerAttributes()` to the attribute-supplier model (24 jars); needs a layer class and an override bridge to the attribute creation event.
4. **`ITextComponent`/`Style` mutation.** 1.15's `Style.setBold(true)` mutates; 1.16's returns a copy. A pass rewriting `style.setX(v);` where the result is discarded to assignment is not general;
   the realistic approach is a mutable `StyleView` stand-in (as 1.12.2 stand-ins do) returned by the call helper. Needs a decision after measuring.
5. **Rendering.** 1.15 `Screen.render(int,int,float)`, `Font.draw(String,..)`, `Button` with a `String` message, `GuiComponent.fill/blit` without `PoseStack`: tables and bridges, but at least 60
   rows, and the 1.16.5 chain's own gl-removed handling for fixed-function GL (845 rows, A1) still applies. 1.15 `RenderSystem`/`GlStateManager` calls (`RenderSystem` lost 70 members) are
   covered by the same `gl-removed.tsv` machinery only where the 1.16 state exists; the rest need rows in the new stage's own `gl-removed.tsv`.
6. **Tags** (`ItemTags.Wrapper`), **loot serializers**, **`WorldType`/`LevelType`**, **`PooledMutableBlockPos`** (removed; a layer class backed by `MutableBlockPos`), **`Biome.SpawnerData`**,
   **`LevelData`** (140 removed members, the biggest single class: `getGameTime`, `getSpawn`, `setSpawn`, `getDayTime`, world info calls from mods; most map to `ServerLevelData`).
7. **Metadata.** `mods.toml` of Forge 31 (`loaderVersion="[31,)"`) is the same format as 36's; `@Mod` and the event bus are the Forge 1.14+ model (the 1.16.5 pipeline already handles it);
   the `net.minecraftforge.fml.network` channel API and config API (`ForgeConfigSpec`) are unchanged between Forge 31 and 36 apart from the `fml.DeferredWorkQueue` removal (`enqueueWork` since 1.16.1).
   `mixins`: 1.15 mixin jars are rare (Mixin for Forge 1.15 existed only via `MixinBootstrap`; refmaps keyed by MCP names, renamed by the same name step as 1.16.5's).

Not needed: the Forge 1.16.5 language providers (Scorge/Kotori): 1.15.2 has them too (a Kotlin-for-Forge jar for 1.15.2 is likely in some Modrinth mods); the existing "Language providers"
section of [Legacy-1.16.5](Legacy-1.16.5.md) applies unchanged and is a prerequisite for those jars.

## Plan

1. Recognition: `Mc1152Jars` (Forge 29 to 31, a `minecraft` range containing 1.15 and no 1.16, classes that are 1.15-only, folder `mods/1.15.2/`), asked before `Mc1165Jars` (whose "MCP names, never 1.17+" rule currently claims such jars); toggle `versions.minecraft1152` (default true); `LegacyVersion.V1_15_2`, `forward()` = `V1_20_1`.
2. Name step: generalise `Mcp1165Names` to a per-version instance (`Mcp1165Names.get()` stays; `Mcp1152Names` reads `mappings/1.15.2/`), `Forge1201Transformer.mcpNames()` picks by the jar's source; `gap1152` / `genSrgMojang1152` in Gradle.
3. Stage A0: `ForwardStage.A0_1152` (`1.15.2` -> `1.16.5`, folder `1.15.2`, helpers `org/kylepitcock/legacyconnector/v1_15_2/migrate/`), first rows from the script, then the structural adapters in the order of the table above (class rows, text components/render, dimensions, attributes, tags, world generation).
4. Measure with `tools/compat/probe.py test-mods-1152 --mc 1.15.2` and `forward_delta_mojang.py`, re-run per batch; the corpus of 200 jars is small, so repeat on the CurseForge 1.15.2 top list for the tail if the maintainer wants a bigger sample.

Not done in this estimate: no jar was translated, linked or run; the Forge API diff is by class and member names only (no behaviour); the link rate projection above is a judgement from the 1.16.5 rates, not a measurement.
