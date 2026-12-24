# Estimate: legacy 1.14.4 Forge mods on NeoForge 1.21.1

Research note, 2026-12-21. Nothing here is built yet. 1.14.4 is planned as a SOURCE version on the in-place Forge pipeline, one stage in front of 1.15.2
(1.14.4 -> 1.15.2 -> 1.16.5 -> 1.17.1 -> 1.18.2 -> 1.19.2 -> 1.20.1 -> 1.21.1); the 1.15.2 stage is a separate piece of work. Back to [Home](Home.md), the
chain is described in the [1.16 to 1.19 plan](Legacy-1.16-1.19-Plan.md) and [Legacy-1.16.5](Legacy-1.16.5.md).

Everything below was measured offline: no Gradle, no game, no server, no downloaded jar executed. Tools: `tools/compat/delta_1144.py` (Minecraft delta and jar scan)
and `tools/compat/forge_delta_1144.py` (Forge API delta). Inputs: Mojang's official `client.txt` mappings of 1.14.4 (SHA-1 `6073e4ba6949217eb708c4512be2ccc1850a603f`)
and 1.15.2 (`1fbf9f0bc9c326af859b3ccf71c2a8f5edc47ef8`), MCPConfig `1.14.4-20201018.162339` and `1.15.2-20201018.162339` (`config/joined.tsrg`), Forge 28.2.26 and
31.2.57 universal jars, and 420 jars of the Modrinth top 400 Forge content mods for 1.14.4 plus required dependencies
(`tools/compat/fetch_probe_mods.py 1.14.4 test-mods-1144 --limit 400 --content`, gitignored, never committed).

## 1. Can the existing machinery take 1.14.4?

Yes, with the same build as 1.16.5 (`Mc1165Jars`, `Mcp1165Names`, `forward/1.16.5/`):

- **Names.** Official Mojang mappings exist for 1.14.4 (the first version that has them) and for 1.15.2; MCPConfig 1.14.4 and 1.15.2 are on the Forge maven in the
  same tsrg1 form as 1.16.5 (obfuscated name, MCP class name; members as obfuscated name, descriptor, `func_`/`field_` id). So the same build step as
  `:loader:genSrgMojang1165` (`srgMojangTables(ver, ...)` in `loader/build.gradle`) produces `mappings/1.14.4/srg-mojang.tsv` and `mc-classes.tsv`
  (MCP class -> Mojang class), derived at build time and never committed. Two details the 1.16.5 build does not have: (a) in 1.14.4 and 1.15.2 the
  `com.mojang.blaze3d` classes are not obfuscated, so MCPConfig lists their members with their plain names instead of ids (`enableBlend ()V enableBlend`), and
  the join must key them by class and name; (b) the Mojang file lists a method once per bridge, which the join must tolerate. `Mcp1165Names` (449 lines) is the
  version-specific name step: it has to be parameterised by version (1.14.4 and 1.15.2 both need it), not copied. Both workers on this chain need it, so one of
  us does that refactor once (see "Recommended first slice").
- **Stage.** `ForwardStage` gets a `A0_1144 = ("1.14.4", "1.15.2", "1.14.4", "org/.../v1_14_4/migrate/")` entry in front of the 1.15.2 stage. Its tables are keyed by
  Mojang's 1.14.4 names; its output names are Mojang's 1.15.2 names, which the 1.15.2 stage reads. The 1.16.5 stage is keyed by Mojang's 1.16.5 names, so the 1.15.2
  stage needs its own name step (Mojang 1.15.2 -> the 1.16.5 names, rows are tiny: 1.15.2 and 1.16.5 are close).
- **Recognition.** `Mc1144Jars`, asked before `Mc1165Jars`. This matters: today `Mc1165Jars.mcpNames` takes ANY MCP-named jar that declares Forge 28 to 31 or an open
  range as a 1.16.5 jar ("the only one of them the layer has"). In the corpus 178 of 417 `mods.toml` jars declare no `minecraft` range, 211 no `forge` range; the
  rest use `[1.14.4]` (132), `[1.14,1.15)` (46), `[1.14.4,1.15)`, `[1.14.4,)` and similar; Forge ranges are `[28,)` (92), `[26,)` (25), `[27,)`, `[28.x,)`.
  Evidence order: a `minecraft` range that names 1.14 and no 1.15+; Forge 25 to 28 (1.14.2 = 26, 1.14.3 = 27, 1.14.4 = 28; Forge 29 to 31 are 1.15); class evidence of
  classes only 1.14 has (MCP names in MCPConfig 1.14.4 and not in 1.15.2: 209 classes; in the corpus `util.BlockRenderLayer` 80 jars, `world.IEnviromentBlockReader` 58,
  `client.renderer.entity.model.RendererModel` 42, `BlockPos$MutableBlockPos` 29, `texture.ITextureObject` 28, `texture.ISprite` 18, `renderer.model.ModelBox` 16,
  `util.LazyLoadBase` 14, `ICamera` 8 ...: 133 of 417 jars carry at least one); the folder `mods/1.14.4/`; toggle `versions.minecraft1144`.
  Jars that are 1.15.2 by class evidence stay with the 1.15.2 recogniser.
- **Language provider.** Forge 28 `mods.toml` jars use `javafml` with `loaderVersion` `[28,)` or lower; the `mods.toml` the loader reads is the same file format as
  1.16.5's, so nothing new is needed beyond tolerating those ranges.

## 2. What differs between 1.14.4 and 1.15.2 (measured)

Minecraft, Mojang names, members joined by SRG id and then by class and signature:

| | Count |
|---|---|
| Classes, 1.14.4 / 1.15.2 | 5,254 / 5,423 |
| Same name | 5,009 |
| Moved or renamed (found through shared member ids; about 60 are real, a few are voting artefacts) | 70 |
| Removed | 175 (172 of them inner classes of the critereon triggers, `PlayerListeners`, plus `BlockLayer`, `BlockAndBiomeGetter`, culling classes, chest models, banner textures) |
| Added in 1.15.2 | 350 |
| Members with an id or plain name in 1.14.4 | 40,045 |
| ... renamed by Mojang (the 1.15 `GlStateManager._x` family is 150 of them; `isSneaking` -> `isShiftKeyDown`, `getTextures` -> `getMaterials`, `renderPlayerModel` -> `renderEntityInInventory`, ...) | 364 |
| ... signature changed | 62 |
| ... gone or ambiguous (an upper bound; the pairing leaves about a quarter of them as unpaired renames) | 1,617 (by package: blaze3d platform 143, critereon 136, worldgen feature 112, renderer 108, chunk 99, entity 96, models 81, screens 69) |

Class renames that matter: `MultiPlayerLevel` -> `ClientLevel` (36 jars), `TextureObject` -> `TextureAtlas` (21), `EntityBlockRenderer` -> `BlockEntityWithoutLevelRenderer`
(15, the item TEISR), the whole `levelgen/feature/*Config` family -> `configurations/*Configuration` (about 45 classes: the worldgen config rename, 16 jars for
`NoneFeatureConfiguration`, 14 for `DecoratorCountRange` -> `CountRangeDecoratorConfiguration`, ...), `Cube` -> `ModelPart$Cube`, `FlowerFeature` ->
`AbstractFlowerFeature`, `CartographyMenu` -> `CartographyTableMenu`.

Forge API (class level, Forge 28 -> 31): 1,202 -> 1,121 API classes, 164 gone, 83 new. Gone: 91 under `client/model` (the old `IModel` / `ICustomModelLoader` /
`ModelLoaderRegistry2` / `UnpackedBakedQuad` / `TRSRTransformation` model system), 36 under `fml/client` (`GuiUtils`, `GuiButtonExt`, `GuiSlider`, `ConfigChangedEvent`,
`IModGuiFactory`), a few events (`DrawBlockHighlightEvent` 13 jars, `RenderSpecificHandEvent`, `PlayerPickupXpEvent`, `RenderLivingEvent$Specials`).
75 of 420 jars reference a removed Forge class (the biggest: `ModConfig$ConfigReloading` 21 jars, i.e. `ModConfig.ConfigReloading` -> `Reloading`, `TRSRTransformation` 15,
`DrawBlockHighlightEvent` 13, `GuiUtils` 13, `ForgeIngameGui` 8, `UnpackedBakedQuad` 8). The Forge-side member delta is not measured (only classes).

### What the 420 jars reference (292 of them reference Minecraft or blaze3d classes; the rest are data, libraries or Forge-only)

83 jars (28%) have no difference at all against 1.15.2 on the Minecraft side. 209 jars have at least one; **only 10 of those have nothing but mechanical renames**
(class, member, override). The rest need a removed or changed member, constructor or class handled:

| Difference | Symbols | Jars | Examples (jars) |
|---|---|---|---|
| Class renamed | 46 | 87 | `MultiPlayerLevel` 36, `TextureObject` 21, feature/decorator configs about 16 each, `Cube` 12 |
| Class removed | 27 | 88 | **`BlockLayer`** 76 (every `getRenderLayer`), `BlockAndBiomeGetter` 21 (`IEnviromentBlockReader`), `LargeChestModel`, `GlStateManager$CullFace` 5 |
| Constructor not in 1.15.2's vanilla (upper bound: Forge patches add constructors the vanilla files lack, see below) | 69 | 132 | `CreativeModeTab(String)` 88 and the `Supplier` forms of `StairBlock`/`BucketItem`/`LiquidBlock`/`FlowerPotBlock`, `KeyMapping` with a conflict context (15) are Forge-patched constructors that vanilla never had in either version: not measurable offline, assumed to exist in Forge 31 as well (the 1.15.2 Forge page and `ForgeHooks` would confirm). Real: `BlockEntityRenderer()` 38 (1.15 takes the dispatcher), `Model()` 13, `HumanoidModel()` 10, `ModelPart$Cube` 16, `VertexFormat()` 7, `BakedQuad(..., VertexFormat)` 8, `BiomeSource()` 4, `StructureStart` 7, `AbstractTreeFeature(Function, boolean)` 7, `PerlinSimplexNoise` 5 |
| Member renamed | 87 | 132 | 150 `GlStateManager.x` -> `_x`: `pushMatrix` 104, `color4f` 90, `scalef` 78, `enableBlend` 78 ...; `isSneaking` family, `getTextures` |
| Member removed or retyped | 271 + 10 | 169 + 32 | `BufferBuilder.vertex/uv/color/normal/uv2` (57/48/41/10: the builder methods now return `VertexConsumer`), `ModelPart.render` 37 and `addBox` 31, `Lighting.turnOn/turnOnGui` 25/33, `GLX.glMultiTexCoord2f` 21, `Minecraft.getTextureAtlas` 29, `TextureManager.getTexture` 24, `ItemRenderer.renderStatic` 18, `Biome.makeComposite` 40, `PathNavigationRegion.getBiome` 31, `BlockPos.below()` (covariant return) and `ModelPart.cubes` (a list type) |
| Override of a member whose signature changed | 90 + 6 | 125 + 27 | `Block.use` 71 (boolean -> `InteractionResult`), `Fluid.getRenderLayer` 66, `BlockEntityRenderer.render` (TheEndPortalRenderer in the dump, 37), `VineBlock.tick`, `PlayerRenderer.render` 31, model `render`/`setupAnim` 31/20, layers `render` 23, `ItemStack` TEISR `renderByItem` 15, `Biome`/`BiomeSource` overrides (about 40 across jars), feature `place`, `performBonemeal`, `causeFallDamage` |

Two observations from the numbers. First, 1.15's additions that touch the most jars are on the rendering side (BlockLayer 76, `GlStateManager` 150 renames, `BufferBuilder`,
`ModelPart`, model `render`) and the 1.15 block use result (71). Second, the "same name, new id" cases (about 700 members whose id changed but whose Mojang name and
signature stayed) are harmless: the name step turns every id into Mojang's name before a stage runs, so ids never need translating.

## 3. How each difference maps onto the stage machinery

| Difference | Existing tool | New work |
|---|---|---|
| Class renames and moves (70 rows) | `mc-classes.tsv` | generated from the two Mojang files by `tools/gen_forward_1144.py` (as `tools/gen_forward_189.py` generates 1.8.9's), voting artefacts reviewed by hand |
| Member renames (364) | `mc-members.tsv` | generated; the `GlStateManager.x` -> `RenderSystem.x` family needs a separate generated row set (below) |
| `GlStateManager.x` | `mc-calls.tsv` rows (call redirects) | `GlStateManager` (143 members) -> `RenderSystem` where 1.15.2's `RenderSystem` has the same name and descriptor (80), `GlStateManager._x` where only that exists (22). 39 members have no 1.15 counterpart: the immediate-mode `begin/end/vertex3f/texCoord2f/callList/genLists/newList/endList`, `vertexPointer` family, `rotated`, `fog`, `texEnv`, `setupSolidRenderingTextureCombine`. 1.16.5's lane already emulates fixed-function GL (see section 4), so most can be routed to what 1.16 mods call |
| Constructor changes (about 40 real of 69) | `mc-calls.tsv` (`<init>` rows), `mc-defaults.tsv` | `Model()`, `HumanoidModel()`, `Cube`, `VertexFormat`, `BakedQuad`, `StructureStart`, `AbstractTreeFeature`; `BlockEntityRenderer()` -> dispatcher constructor (the `RendererContext1165Pass` shape one stage earlier). Forge-added constructors (`CreativeModeTab(String)`, the Supplier forms) are not affected unless Forge 31 dropped them: check against Forge 31's patched sources before adding rows |
| Overrides with another signature (96) | `mc-bridges.tsv` (bridge methods) | the 25 or so shapes of the table above; the ones with a new return type (`Block.use`) or new parameters are the rendering ones |
| `BlockRenderLayer` (76 jars) | none | a stand-in enum plus a runtime helper: a block or fluid class that overrides `getRenderLayer()` has the layer registered with `RenderTypeLookup.setRenderLayer(block, layer)` (1.15), i.e. NeoForge 1.21's block render type, at client setup, by calling the override once on the registered instance. Same idea as 1.12.2's `getBlockLayer` (shim `RenderLayers`) |
| `IEnviromentBlockReader` (58 jars) -> `ILightReader`/`IBlockDisplayReader` | class rename plus members | table rows (`getBiome`, `getLightFor`, `getBrightness`: 31, 20 jars) |
| `BufferBuilder` builder chain (57 jars) | call redirects | `vertex(DDD)` now returns `VertexConsumer`, `uv`/`color` take floats and ints in other forms: bridge helpers in `v1_14_4/migrate` that keep the 1.14 call shape (the chain `vertex().uv().color().endVertex()` stays valid on 1.15's builder, so these are descriptor rewrites, not logic) |
| Biome 3D storage (`BiomeManager`, `getNoiseBiome`, `findBiome`, overrides of 7 `Biome`/`BiomeSource` classes in about 40 jars) | `Worldgen1165`-style converters (V15's stage owns 1.15 -> 1.16 worldgen) | only rows for the class moves here: 1.14 `BiomeProvider` classes are rare in the corpus (6 to 8 jars) |
| `Block.use` boolean -> `ActionResultType` (71 jars) | `mc-bridges.tsv` | a bridge override that adapts (`true` -> `SUCCESS`, `false` -> `PASS`) plus the same for `Item.onItemUseFirst`/`useOn` where affected |
| Forge classes gone (75 jars) | `forge-classes.tsv`, `forge-call-rewrites.tsv`, stand-ins | `ModConfig.ConfigReloading` -> `Reloading` (rename), `GuiUtils`/`GuiButtonExt`/`GuiSlider`/`ConfigChangedEvent` stand-ins (1.16.5's lane already ships Forge 36 stand-ins for some, `forge-classes.tsv` has 273 rows, many likely reusable), the Forge 28 model system (`IModel`, `ICustomModelLoader`, `UnpackedBakedQuad`, `TRSRTransformation`) is the largest block: 91 classes, hit by 15 + 8 + 5 + 4 jars: soft-link or stand-ins |
| Data formats | `DataConverter1201` | 1.14 and 1.15 data are identical for the layer's purposes (same JSON recipe/tag/loot formats); 1.14 loot `ValidationResults` -> 1.15 `ValidationContext` is a rename |

### Explicit non-differences (not needed in this stage)

`ActionResult` for items (`Item.use` returns `InteractionResultHolder` in both), the block entity constructor, tickers, `Vec3`/`BlockPos` moves, `RegistryKey`, `ServerWorld` names
are 1.16 or later and belong to the stages after this one. The biome 3D storage change of 1.15 hits only world generation code that implements biome providers or
`Biome` subclasses.

## 4. The rendering question: old `render(x, y, z)` against `MatrixStack`/`IRenderTypeBuffer`

What changed in 1.15 for mods that draw: `TileEntityRenderer.render(te, x, y, z, partialTicks, destroyStage)` became `render(te, partialTicks, matrixStack, buffer, light, overlay)`;
`EntityRenderer.render(entity, x, y, z, yaw, partial)` became `render(entity, yaw, partial, matrixStack, buffer, light)`; `Model.render(scale)`/`ModelRenderer.render(scale)`
became `render(matrixStack, vertexBuilder, light, overlay, r, g, b, a)`; item TEISRs, particles and layer renderers changed alike; chunk meshes and blocks got
`RenderType`s in place of `BlockRenderLayer`. `BufferBuilder`/`Tessellator` stay, `GlStateManager` keeps its fixed-function API under a `_` prefix and `RenderSystem` is the
public facade (1.14.4: no `RenderSystem` class at all).

**An adapter that runs the old direct-GL `render(...)` inside the modern pipeline is feasible, and cheaper here than in the 1.7.10/1.12.2 lanes**, for these reasons:

1. The 1.16.5 lane already ships a fixed-function emulation in the 1.21.1 core profile: `RenderSystem` colour, texture, matrix (on the model-view stack) and lighting calls,
   `BufferBuilder.begin(int, VertexFormat)` with a shader picked by format, one generated fixed-function program per vertex format (`FixedFunctionPrograms`), fog and texture
   coordinate generation, client-side arrays, the `ModelRenderer` code-built model parts (`Legacy-1.16.5` rendering rows, 2026-12-17 to 2026-12-20). A 1.14 mod that calls
   `GlStateManager.pushMatrix(); translated(x, y, z); ...` is, after the `GlStateManager` -> `RenderSystem` call rows, a 1.16 mod doing the same thing: it reaches an emulation that exists
   and has been run (Botania, Create, Immersive Engineering rows).
2. The adapter for the override shape is a bridge method (`mc-bridges.tsv`): for a mod class that overrides `render(TE, D, D, D, F, I)V` the loader generates the 1.15 signature
   `render(TE, F, MatrixStack, IRenderTypeBuffer, I, I)V` which pushes the matrix stack's current pose onto the GL model-view stack, calls the mod's method with `(0, 0, 0)`
   (the 1.15 stack is already at the block position relative to the camera; the 1.14 `x, y, z` were that offset, so the bridge passes the three coordinates as `(0,0,0)` and the mod's own `translated(x + .5, ...)` composes), and pops. The entity renderer, living renderer, `Model.render(scale)` and TEISR shapes are the same pattern with different arguments. About 15 to 25 bridge rows plus one runtime helper
   class (`v1_14_4/migrate/Render1144`), driven by `RendererContext1165Pass`-style handling for constructors.
3. Light and overlay: the old `GLX.glMultiTexCoord2f(GL_TEXTURE1, ...)` lightmap calls (21 jars) become no-ops or a sky/block light set from the `light` argument; what the old code calls
   "bind texture, draw quads" works through the fixed-function path.

What does not come for free: mods that built their own `RenderLayer`/`BlockRenderLayer` arrays (76 jars; the registration helper above), `LivingRenderer` layer ordering,
`Lighting.turnOn()` and `RenderHelper` shapes (25 + 33 jars, route to the 1.16 lighting emulation), and everything that the 1.16.5 lane itself marks as client-unverified. Those
fixes get measured like 1.16.5's: a client run, which is the lead's call (client passes only when needed).

So: **1.14.4 mods load server-side-correct first; client rendering follows the 1.16.5 lane's emulation, not a new one.** Nothing in the rendering delta needs a renderer rewrite
of its own, only call and override shape adapters; the fidelity ceiling is the one of the fixed-function emulation the 1.16.5 lane is building (item/entity models under
shader packs and Sodium are where it hurts, as for 1.16.5).

## 5. Size

Relative to the stages that exist (`Legacy-1.16-1.19-Plan.md` sizes: B 14 to 18 agent-days, C 22 to 28):

| Part | Agent-days |
|---|---|
| Name step generalised over versions (`Mcp1144Names`/`McpNames` by version), build-time mappings, `Mc1144Jars`, toggle, `LegacyVersion`, `ForwardStage`, probe wiring, wiki | 3 to 4 (1 of them shared with the 1.15.2 stage) |
| Generated tables (classes, members, GlStateManager rows, constructors) and their review | 3 to 4 |
| Override bridges (about 25 rows) and `Block.use` | 2 to 3 |
| `BlockRenderLayer` -> render type helper, `Render1144` adapter, `BufferBuilder` shapes | 3 to 4 |
| Forge 28 classes (`GuiUtils`, config events, model system stand-ins or soft links) | 3 to 5 |
| Link survey, long tail on the corpus | 4 to 6 |
| **Total to link ceiling** | **18 to 26**, about 1.0 of stage B; the stage itself is small, the cost is the Forge 28 model/GUI classes and the rendering shapes |

It adds no new class of work; its risk is the 1.15.2 stage it feeds (the stage after it carries the 1.16 changes: `Block.use` is ours, `ActionResultType` for items and
blocks, `Vector3d`, the dimension and registry key changes are 1.16's).

## 6. Recommended first slice

1. Name step: `Mc1144Jars` + toggle + `LegacyVersion.V1_14_4` + `ForwardStage.A0_1144`, and the `srgMojangTables('1.14.4', ...)` build task (the plain-name key and bridge duplicates handled).
   The loader already has everything else; check that `mods/1.14.4/` is on the locator's folder list. Server test target: a small set (no rendering): load, register blocks and items
   (server-correct), no crash on unknown overrides.
2. Generated tables: `tools/gen_forward_1144.py` writes `forward/1.14.4/mc-classes.tsv`, `mc-members.tsv` and the `GlStateManager` call rows from the same inputs as `delta_1144.py`.
3. The worklist above in order: `BlockLayer` (76), `GlStateManager` rows (132), `Block.use` (71), `CreativeModeTab` constructor (88), `BufferBuilder` chain (57), `ModelPart`/
   `Model.render` bridges (37), renderer bridges, `BlockEntityRenderer()` constructor (38), Forge `ModConfig.Reloading` (21), `GuiUtils` etc.
4. `tools/compat/probe.py test-mods-1144 --mc 1.14.4` once the 1.15.2 stage is on master (the chain needs it to end at 1.21.1).

Dependency on the 1.15.2 stage: every 1.14.4 jar ends at the host through it. Until it exists a 1.14.4 jar can be tested only against the 1.15.2 names (a probe of this stage alone) and not
loaded; the first server run needs it, which is also what the maintainer's "1.14 works, then 1.13" order depends on.
