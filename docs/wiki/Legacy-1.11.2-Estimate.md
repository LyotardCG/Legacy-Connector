# Estimate and design: legacy 1.11.2 Forge mods

Pulled forward by the maintainer on 2026-12-13 (CLAUDE.md used to list 1.8 to 1.11.2 as out of scope): the first step of walking back from the 1.12.2 lane to
1.8.9, in the order **1.11.2, 1.10.2, 1.9.4, 1.8.9**, one at a time. Back to [Home](Home.md). Status and results: [Legacy 1.11.2](Legacy-1.11.2.md).
Related: [Version roadmap](Version-Roadmap.md), [Legacy 1.6.4 estimate](Legacy-1.6.4-Estimate.md) (the thin forward layer this copies),
[Legacy 1.2.5](Legacy-1.2.5.md) (a "source version" renamed into a hosted one), [Name mappings](Name-Mappings.md).

## Short answer

**A 1.11.2 jar runs on the 1.12.2 shim through a forward layer; no new shim.** The two versions share the registry-name model, `ItemStack.EMPTY` / `isEmpty()`,
capabilities, `IBlockState`, JSON blockstates and models, loot tables, `NonNullList`, `ResourceLocation` entity registration, `pack_format` 3 and the SRG naming
(99.9% of the SRG ids of 1.11.2 are the ids 1.12.2 uses, measured below). Today a 1.11.2 jar is already accepted as 1.12.2
(`LegacyVersion.fromMinecraftVersion("1.11...")` folds it in) and links, but only because the synthesizer fills what is missing with default-behaviour stand-ins;
what a 1.11.2 mod OVERRIDES with an old signature (`getSubItems(Item, tab, list)`, `addInformation(stack, player, list, advanced)`, `IRecipe.getRecipeSize`) is never
called, and what it CALLS (`GameRegistry.register`, `GameRegistry.addRecipe`) does not exist in the 1.12.2 shim. That is the whole work: renames, a handful of
bridge methods and a handful of call redirects.

Effort: about one working day to a first server run that loads the popular jars; two more days to the long tail. Hosting design: the 1.2.5 pattern, not the 1.6.4 one.
A new `LegacyVersion.V1_11_2` is a SOURCE version (`LegacyJar.sourceVersion`); the jar's hosted version stays `V1_12_2`, so the runtime, the platform, every
`version == V1_12_2` check and the cache layout are unchanged.

## What was measured (2026-12-13)

Test jars (Modrinth, `versions:1.11.2` + forge, gitignored `test-mods-1112/`): Biomes O' Plenty, Bookshelf, Botania, CodeChicken Lib, CraftTweaker, JEI, Mekanism
and Generators, Neat, Quark, Storage Drawers, Tough as Nails, Refined Storage, WorldEdit, AppleSkin, Controlling, In Control, The Lost Cities (18 jars).
`checkLegacyMod` on all of them against the unchanged 1.12.2 pipeline: 12 of 15 "link" (0 unresolved), 4 unresolved (CodeChicken Lib: `ByteBuf.forEachByte`
with Netty's removed `ByteBufProcessor`), 4 stop at a missing dependency (autoreglib, chameleon, compatlayer). The "synthesized" lists and a byte scan of the class
files (descriptor strings in the constant pools) give the real deltas:

| Marker in the jars | Classes using it | Meaning |
|---|---|---|
| `getSubItems(Item, CreativeTabs, NonNullList)` | 130 | 1.12 dropped the `Item` argument; the shim never calls the old form |
| `addInformation(ItemStack, EntityPlayer, List, boolean)` | 85 | 1.12: `(ItemStack, World, List, ITooltipFlag)` |
| `Block.getDrops(IBlockAccess, BlockPos, IBlockState, int)` returning `List` | 34 | 1.12's engine path asks the `NonNullList` form |
| `GameRegistry.register(IForgeRegistryEntry)` | 35 | gone in 1.12 (registry events only) |
| `fml/common/registry/IForgeRegistryEntry` (old package) | 100+ | 1.12: `net/minecraftforge/registries/IForgeRegistryEntry` |
| `GameRegistry.addRecipe`, `CraftingManager` | 120 | recipes were code, 1.12 made them registry entries |
| `IRecipe.getRecipeSize` (no `canFit`) | 29 | 1.12's `IRecipe.canFit(int, int)` is abstract |
| `client/renderer/VertexBuffer` | 80 | 1.12 name: `BufferBuilder` |
| `IPerspectiveAwareModel` | 22 | folded into `IBakedModel` in 1.12 |
| `world/gen/ChunkProvider*` | 15 | 1.12 names: `ChunkGenerator*` |
| `stats/Achievement`, `AchievementPage` | 60 | removed in 1.12 (advancements) |
| `CreativeTabs.getTabIconItem()` returning `Item` | 7 | 1.12: returns `ItemStack` |
| `onItemUse` / `onItemRightClick` | 80 | **same shape in 1.11 and 1.12** (1.11 already dropped the stack argument) |

## (a) Mapping delta

How 1.12.2 names are produced today: jars are reobfuscated to SRG (`func_150895_a`, `field_70165_t`); the loader's `mapping/McpMappings` turns each id into the MCP
name the hand-written shim uses, from `methods.csv` / `fields.csv` of the Forge-maven `de.oceanlabs.mcp:mcp_stable:39-1.12` zip, which `:loader:extractMappings`
unpacks at build time (property `mcp_1_12_2`; the csv files are never committed). Class names are MCP names in both versions.

For 1.11.2 the same source exists: **`de.oceanlabs.mcp:mcp_stable:32-1.11`** on `maven.minecraftforge.net` (`methods.csv`, `fields.csv`, `params.csv`; the
`mcp_snapshot` dailies of 2016-11 to 2017-06 are the other source, not needed). Measured against stable 39 (script in the work notes):

| | ids in 1.11.2 | ids in 1.12.2 | in both | same name | only in 1.11.2 |
|---|---|---|---|---|---|
| methods | 8,866 | 9,654 | 8,748 | 8,634 | 118 |
| fields | 9,253 | 10,005 | 9,117 | 9,012 | 136 |

So: an id in both resolves to the **1.12.2 name** (the shim's; names MCP renamed in between, `getUnlocalizedName` to `getTranslationKey`, are the shim's); the 118 + 136
ids only 1.11.2 has resolve to their 1.11.2 name (mostly GuiScreen/GuiContainer internals and members MCP removed). Implementation: `McpMappings.forSource(V1_11_2)`
chains the 1.11.2 table under the 1.12.2 one; build task `extractMappings` gets a second configuration (`mcp_1_11_2=32-1.11`, Forge maven, same as 1.12.2 and
1.7.10; nothing is committed). No `genMappings1112`-style generator is needed: no obfuscated names are involved (1.11.2 mods are SRG-named), and the class
renames below are a small hand-written table. Class names that differ are listed in `forward/1.11.2/class-renames.tsv` (seeded from the synthesized-class lists above
and checked against `legacy/1.12.2/hierarchy.txt` by a unit test like `ForwardRenamesTest`).

## (b) API delta 1.11.2 to 1.12.2

"same" = nothing to do, "rename" = class or member rename only, "bridge" = needs a bridge method or call redirect. Checked against the 1.12.2 shim sources and the jar scan above.

| Area | 1.11.2 | 1.12.2 shim | Verdict |
|---|---|---|---|
| `GameRegistry.register(IForgeRegistryEntry)`, `register(entry, name)`, `ForgeRegistries.X.register` | in preInit, immediate | only `IForgeRegistry.register` (no `GameRegistry.register`) | bridge: call redirect to `Redirects1112.register` that files the entry in the typed registry (`Registries1122`) |
| `RegistryEvent.Register<T>` | not used by 1.11 mods (the event exists from 1.12) | posted after preInit | same: nothing posts for them; the redirected registrations land in the same registries before the event fires |
| `IForgeRegistryEntry`, `IForgeRegistry`, `RegistryDelegate`, `FMLControlledNamespacedRegistry` | `fml.common.registry` | `net.minecraftforge.registries` | rename (class table); `FMLControlledNamespacedRegistry` is read through `ForgeRegistries` (rename + helper) |
| `IForgeRegistry.getValues` vs `getValuesCollection` | `getValues` | both exist | same |
| Recipes in code: `GameRegistry.addRecipe/addShapedRecipe/addShapelessRecipe/addSmelting`, `CraftingManager.getInstance().addRecipe`, `RecipeSorter.register` | static, nameless | `addShapedRecipe(ResourceLocation, ResourceLocation, ...)`; `CraftingManager.REGISTRY` | bridge: call redirects to `Redirects1112` which names the recipe (`modid:<output>_<n>`) and files it in `RecipeBridge1122` / `Registries1122.RECIPES` |
| `IRecipe` implementations | `getRecipeSize()` | abstract `canFit(int, int)`; `IForgeRegistryEntry` | bridge: the loader adds `canFit` (= `getRecipeSize() <= w*h`) to mod classes that have `getRecipeSize` and no `canFit`; registry name on first registration |
| `ShapedOreRecipe`, `ShapelessOreRecipe`, `OreDictionary`, `RecipeSorter` | present | present | same |
| `Item.getSubItems(Item, CreativeTabs, NonNullList)`, `Block.getSubBlocks(Item, CreativeTabs, NonNullList)` | with `Item` | `(CreativeTabs, NonNullList)` | bridge method (new in `BridgeMethods`: an old parameter fed by `this` / the block's item) |
| `Item.addInformation(ItemStack, EntityPlayer, List, boolean)` | | `(ItemStack, World, List, ITooltipFlag)` | bridge method (player from `Minecraft.player` client side, `flag.isAdvanced()`) |
| `Block.addInformation` | none (the 1.11 block form lived on `ItemBlock`) | `(ItemStack, World, List, ITooltipFlag)` | same |
| `Block.getDrops(IBlockAccess, BlockPos, IBlockState, int)` returning `List` | the hook | `NonNullList` form is the hook, the list form only wraps it | bridge method (`getDrops(NonNullList, ...)` calls the mod's list method and `addAll`s) |
| `CreativeTabs.getTabIconItem()` returning `Item` | abstract | returns `ItemStack` (and `getTabIconItem` / `getIconItemStack` fallbacks) | bridge method (Item to `new ItemStack`) |
| `Item.onItemUse`, `onItemRightClick`, `onItemUseFinish`, `onUpdate`, `getItemStackLimit`, `ItemStack.EMPTY`, `isEmpty` | the 1.11 shape (stack argument already gone) | same | same |
| `EntityRegistry.registerModEntity(ResourceLocation, Class, String, int, Object, int, int, boolean)` | present (1.11 added the `ResourceLocation`) | present | same |
| `EntityRegistry`/`EntityList` `func_191306_a` (name lookup) | present | present | same |
| Sound events | `SoundEvent` via `GameRegistry.register` / `SoundEvent.REGISTRY` | `RegistryEvent.Register<SoundEvent>` | covered by the `register` redirect |
| `@Mod.EventBusSubscriber` | 1.11.2 (Forge 13.20.1.2386) has it for static handlers | has it | same |
| `@ObjectHolder`, `@GameRegistry.ObjectHolder` | present | present | same |
| `net.minecraft.util.text.translation.I18n`, `LanguageMap`, `TextComponent*` | present | present | same |
| `mcmod.info`, `pack.mcmeta` (`pack_format` 3), lowercase names | the same rules (1.11 introduced the lowercase registry and resource name rule) | | same |
| JSON blockstates, models, `ModelLoader.setCustomModelResourceLocation`, `IStateMapper`, `ICustomModelLoader` | | | same (1.12 adds `IModel` changes; see rendering rows) |
| Rendering: `VertexBuffer` | | `BufferBuilder` | rename |
| Rendering: `IPerspectiveAwareModel` | | `IBakedModel.handlePerspective` | rename plus a shim default; unverified in a client |
| Rendering: `IModel.bake(IModelState, VertexFormat, Function)` with Guava `Function` | | `java.util.function.Function` | already adapted by the linker ("adapted to the shim's signature") |
| World generation: `ChunkProviderOverworld/Hell/End/Flat/Settings` | | `ChunkGenerator*` | rename; `IChunkGenerator` moved to `net.minecraft.world.gen`, `WorldSavedData` to `net.minecraft.world.storage` (class table) |
| Achievements: `Achievement`, `AchievementList`, `AchievementPage`, `StatBase.registerStat` | present | removed (advancements) | accepted stub: the synthesizer's default-behaviour classes link (no achievement popups); a bridge to advancements is a later item |
| Capabilities (`ICapabilityProvider`, `@CapabilityInject`, `CapabilityManager`) | | | same (`AttachCapabilitiesEvent.Entity/Item/TileEntity` nested forms exist in 1.11; 1.12 is generic) rename |
| `PlayerInteractEvent` subclasses | | | same; `PlayerInteractEvent$Action` (1.8-era, used by version-agnostic mods) stays synthesized |
| Loot tables (`LootTableList`, `LootEntryItem`, `LootFunction`) | | | same |
| `EnumFacing`, `BlockPos.MutableBlockPos`, `AxisAlignedBB`, `RayTraceResult` | | | same |
| Netty `ByteBufProcessor` | present in Netty 4.0 | removed | already a "removed library member" report; CodeChicken Lib uses it (`forEachByte`) |
| Advancements | n/a | | n/a |

## (c) Recognising a 1.11.2 jar and where it plugs in

Evidence, in order: `mcmod.info` `mcversion` of `1.11` / `1.11.2` (16 of the 18 jars; Bookshelf and Storage Drawers carry no mcversion), `@Mod(acceptedMinecraftVersions)`
(`[1.11.2]`, `[1.11]`, `[1.11,1.12)`; `[1.10,1.12)` jars exclude 1.12 and are treated as 1.11.2, which is what they run on), the folder `mods/1.11.2/`,
and class evidence when nothing is declared: references to `fml/common/registry/IForgeRegistryEntry` (old package) or `client/renderer/VertexBuffer`
with no `RegistryEvent`. `LegacyJarInspector.chooseVersion` today answers `V1_12_2` from the `net.minecraftforge.fml` references before it reads declared versions;
the new rule runs after it and sets `jar.sourceVersion = V1_11_2` when the evidence says 1.11 and nothing says 1.12 (a declared range containing 1.12 wins).
Everything keyed on `jar.version` is unchanged; `ModMetadataGenerator` already writes `sourceVersion`, the cache key already holds `|source=`.
Jar discovery: `mods/1.11.2/` like `mods/1.12.2/`; config `versions.minecraft1112` (default decided by the test results, see [Legacy 1.11.2](Legacy-1.11.2.md)).

Moving parts: `LegacyVersion.V1_11_2` (last in the enum, `forward()` = `V1_12_2` so the forward engines accept it, prefixes are the 1.12.2 ones), `McpMappings.forSource`,
`LegacyRemapper` (a per-jar class-rename table applied first in `map`), `BridgeMethods` / `ForwardRedirects` (table versions: a 1.11.2 jar is translated as `V1_12_2`
but reads the tables of `forward/1.11.2/`), runtime `org.kylepitcock.legacyconnector.v1_11_2.bridge.Redirects1112`, API `LegacyVersion.V1_11_2` + `LegacySupport` row.

## (d) Effort and risks

| Step | Estimate |
|---|---|
| Version plumbing, detection, toggle, folder, API row | 2 to 3 hours |
| Mapping chain and class renames | 2 hours |
| Bridge methods (4 shapes) and call redirects (registration, recipes) | 4 to 6 hours |
| Runtime redirect helpers, recipe naming | 3 hours |
| Corpus run, fixes from the first server runs | 1 to 2 days (open ended) |

The three biggest risks:

1. **Registration timing.** 1.11 mods register in preInit and read the registries right away (`Item.getItemFromBlock`, `ForgeRegistries.ITEMS.getValue`);
   the 1.12.2 platform bridges blocks and items when its registry events fire after preInit. If the shim's registries bridge on `register` the redirect is trivial;
   if not, content registered in preInit has to be filed in order (blocks, then item blocks, then items) at the event, and early reads need a pending view.
2. **Old-signature overrides beyond the four known shapes.** `getSubItems`, `addInformation`, `getDrops`, `canFit`, `getTabIconItem` are the ones the scan found; every
   other changed signature is a silent "override never called". The translation audit (`override-never-called`) lists only shim methods that exist, so a 1.11 form that
   no longer exists in the shim is invisible to it; a descriptor diff of the 1.11.2 and 1.12.2 MCP method lists (not available offline without the srg descriptors)
   would close that, until then the corpus decides.
3. **Rendering.** `VertexBuffer` to `BufferBuilder`, `IPerspectiveAwareModel`, `IModel.bake` and the "synthesized, no behaviour" client classes (CodeChicken Lib's
   `BakingVertexBuffer`, `CCRenderState`) carry the client side of Botania, Mekanism and Refined Storage; the headless server run cannot show this and nothing here is verified in a client.

Lesser risks: 1.11.2 mods that depend on 1.11-only libraries (the corpus shows `autoreglib`, `chameleon`, `compatlayer`, the way 1.12 mods do), the achievement stub,
and mods that reference both 1.11 and 1.12 forms (version-agnostic jars: the rename table must not break a jar that already uses the 1.12 names).

## What 1.10.2 adds on top

The big step back is `ItemStack`: 1.10.2 has `null` as "empty" (no `ItemStack.EMPTY`, no `isEmpty()`), `stackSize` is a field, `onItemUse` and `onItemRightClick` take the
stack, `EntityPlayer.getHeldItem(EnumHand)` may return null, and `NonNullList` is a plain `List`. See the closing section of [Legacy 1.11.2](Legacy-1.11.2.md).
