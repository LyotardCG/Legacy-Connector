# nfork: review and merge of maxgamer134's all-lanes (2026-12-22)

## Round 1: up to 521ff4f1ff

35 commits since ea8a589c72 and his merge of master, read whole. Nothing unsafe (no process start, network, build script, workflow or binary). Not run on a server or client here.

Double solutions looked for:
- 1.12.2 enchantment getters: the same commit (0909c5aa8f, #717) on both sides, one copy.
- Item data: his `core/itemdata` replaces `FireworkTags`, `Brewing1710.syncCustomEffects`, the written book sync and the 1.12.2 display, book and
  potion copies; none of the old calls is left. Attribute modifiers apply once: the item's own are only asked for while the stack has none.
- 1.16.5 features and biome sources: act only when a mod writes through the 1.16 accessor or its mixin reached the stand-in.
- `KnownPackEntries1201` extends our containment; `DeferredGenWrites` is one queue, now also read by 1.7.10.

Changed in the merge:
- `CoremodScanNotes.missing`: with Forge's jar there and Minecraft's missing, every offline start translated the whole set again (the scan notes both
  as missing without looking for Forge's, the retry found Forge's). Now nothing is repeated until Minecraft's jar is there.
- The loading warning about missing coremod changes is shown only while `coremods.downloadVanilla` is on (off is the user's choice; the log still says it).
- `NativeSuccessorApis1122`: a jar without content runs beside its native build only when another 1.12.2 mod requires it. Without that rule a map,
  key binding or tooltip mod whose port is installed ran twice.

Left as they are (small):
- An offline start looks for the missing original jars again: up to a connect timeout of 10 s per file where packets are dropped.
- `SoftLink1201Runtime.initFailed`/`hookFailed` warn in the game log but add no line to the compatibility report.
- `NativeOverwrites1201`: a mixin of several classes that loses a hook entirely also loses the report notes of its other dropped hooks on that class.
- `RecipeCompat.parsingRecipeFile` also skips (and logs) a modern mod's recipe that fails with a LinkageError, where the data load failed before.

Same defect in other versions, not checked or open:
- Item data tags: done for 1.4.7 to 1.12.2; Beta not checked.
- 1.12.2 code that looks at a 1.7.10 tile without a capability (the reverse of `TileEntityBridge.otherVersionView`): not checked.
- 1.12.2 side-rendered coremod hooks with a culling mod that decides the face itself: not checked.
- End biome source of 1.14.4/1.15.2 mixins (another shape than 1.16's): not checked.

## Round 2: up to 0cf3b0a590, on batch17 293421aece

Not compiled, not run. `shim-members.txt.gz` needs `check_shim_members.py --update` after a build: `ForgeChunkManager.STORE_NAME` and `.Store` are gone on purpose.

One implementation kept per defect:
- #665 id of generated item classes: `IdConstructors.superCall` (ours). Used-up stack turned into another item: `ItemStack.setItem` (ours).
- #665 rocket: the exact `EntityFireworkRocket` makes the game's rocket (ours); a mod's subclass is hosted, keeps its item and explodes through state 17
  (fork). `World.makeFireworks` (fork) reads explosions through `PlainItemData.rocketOf` (ours).
- `CoremodScanNotes`: the fork's two second host check with our `missing()`.
- #707, #720, #667, #706, #714, #703: batch17's version.

Added: the face culling hook mixins apply only with a hooking coremod (`LegacyMixinPlugin.ONLY_WITH_HOOK`); a 1.19.2 `TagAppender` constructor row; 1.12.2 class `@ObjectHolder` fills only public static finals, as f26265c757 does for 1.7.10.

## Round 3: open points of round 2, on batch18

Not compiled, not run.

- Ore names 1.12.2, compared entry by entry with the bytecode of Forge 14.23.5.2859: added `wool<Colour>`, red sandstone, ender and trapped chest under
  `chest`; removed what Forge does not have: glowstone dust as `glowstone` (one dust counted as a block in ore recipes), `glass`, `clay`, `bookshelf`;
  `blockQuartz` is the plain block only. Not removed: entries with any damage where Forge names damage 0 (blocks without subtypes).
- 3x3 grid of custom recipes: 1.12.2 not affected, `LegacyRecipes1122.grid` is at least 3 wide and tries each offset.
- Dyed armour icon: 1.9 to 1.12.2 not affected (mods register their own handler); 1.8.9 was: armour that inherits `getColorFromItemStack` is now tinted.
- `TagAppender`: constructor `(TagBuilder, Registry, String)` confirmed by Forge 43.3.0's own patch of `TagsProvider`. No local 1.19.2 mod uses the class
  (two jars), so no mod bytecode was seen.
- `@ObjectHolder` on a class: Forge 1.8.9, 1.10.2 and 1.12.2 all test public, static and final, and skip annotated fields. Scan of 1671 local 1.12.2 jars:
  307 holder classes in 154 jars, 46 with other object statics (766 fields, 709 public non-final); Forge leaves those to the mod too.
- `PlacedData1122.Block.id` is remembered per block. `EnchantmentLists.copied` asks for the list keys first; the flag itself stays on.

Beta break speed already starts from the changed speed.

## Round 4: up to acc98f7bff, on batch18 38bb8b51d0

20 commits, no conflict, merged unchanged. Not compiled, not run here.

- Iron's Spells: classes in `v1_20_1/compat/ironsspells` are reached only from table rows, which are off while the 1.20.1 jar is the translated fallback
  (`Mc1201Tables.fallbackRoots`); `ModTagKeys1201` adds no key without the native component. Farmer's Delight is three rows of `mod-data-1201.tsv`, read only
  with its native build.
- Suppliers from holders, refmaps, easing names, named player renderers, game events and on-demand item models are in code every version from 1.14.4 to
  1.20.1 passes (each stage chain ends in stage D). The tag key order and false flag changes concern only keys added through `ModTagKeys`.
- `Set.of` of two old game events that are one now (ENTITY_ROAR and ENTITY_SHAKE, several of 1.18.2's) still throws "duplicate element". Left: no mod known.
- The crash on NeoForge 21.1.235 that 1e0261745d names is in no issue, comment, attached log or note found. #719 only asks for support.

## Round 5: up to 23567eb8d0, on batch18 0b8d30f78b

Eight commits; one conflict (accesstransformer.cfg, his lines our side already had are left out). No code of the merge was changed.

| change | also reaches | open |
|---|---|---|
| armour hooks (`uncalled` M row) | 1.17.1 to 1.19.2 by the same SRG id of `renderArmorPiece`; 1.16.5 when its descriptor is the same (not compared) | 1.13.2 to 1.15.2 not checked; the `renderModel` A row is Forge 1.20.1's shape only |
| `VertexCompat` answers the sprite's buffer | every version (stage D rows) | - |
| one object per 1.18.2 HUD element | 1.13.2 to 1.17.1 through `ForgeIngameGui1182` | 1.19.2/1.20.1 `VanillaGuiOverlay` has a type object per constant: not affected |
| order of the stitch events | 1.13.2 to 1.19.2 (one path, `Client1182.lateStitch`) | - |
| curio `super.getAttributeModifiers` with a UUID | every version with that signature | the older one with a slot name (String) has a bridge for overrides, no row for super calls; no mod seen |
| loot filters naming an absent registry entry | every version | rows for one mod, in `compat` |

- The S row of 1.18.2's armour layers (`lc$legacyArmorPiece`) keeps those hooks: it matches `renderModel(.., IZ`, the new A row the call with an `ArmorItem`.
- n1201srv's armour work is on the item side (the renderer factory's marker, `getArmorTexture` mixins, the animal slot): no overlap.
- `@special` rows now apply when the class they name declares the method natively. The curio row is the only library row of that kind.
- Compiled without Gradle: `javac` with `-sourcepath`, the Gradle cache's jars, NeoForge 21.1.268 merged, and the access transformer applied to copies of its
  classes with a small ASM program (512 to 800 MB heap, about a minute). All changed files compile; the only errors were four in `SableCompat` (its API jar was not on
  the class path). 354 loader tests in 9 classes and the 9 tests of the 4 new main test classes pass.

## Round 6: up to 58e972a7a1, on batch18 fed300f355

Twelve commits. The conflicts come from the fork's merge of our batch 16 (ac6d2e73ca), whose code batch18 has since replaced: `ItemBlend1122`, `ModelUvs1122`,
`PaintingQuads` on 1.12.2, `cellOfHit`, `ClientPredictionTest`... are batch 16's names for what batch18 holds as `BlendedBlockItems1122`, `ModelUv1122`,
`PaintingDraw1122`, `meetingCell`, `ClickAimTest`. The merge is batch18's tree plus the twelve commits; no line of the fork's merge edits is missing in it otherwise.

| change | also reaches | open |
|---|---|---|
| `SharedHooks` (`@Share` and mixin fields) | every in-place version | a `@Share` across two mixin classes (`namespace`) is not seen |
| `AutoSubscribers1201` takes public methods | every in-place version | - |
| draw order behind Iris' wrapper | every version on `RenderContext` | - |
| `glDepthMask(false)` on textured blended world draws | 1.4.7 to 1.12.2 (one `RenderContext`, 1.12.2's `GlStateManager.depthMask` ends in it) | not seen in a client |
| vanilla sheets by tile position | 1.2.5 to 1.4.7; 1.5.2 to 1.7.10 excluded by the jar's version; Beta has its own shim | - |
| chest item helper (#680) | 1.4.7 to 1.7.10: batch18's d2292b3ea4 kept, from the fork its loader test, the scenario and the null check | 1.8 and later have no such helper |
| HUD under a projection of the mod's own | 1.12.2 through the shared `RenderContext`; its HUD events compare no pose (`ClientEvents1122`), so that half does not apply | see below |
| camera and tooltip overloads (M rows) | every in-place version whose descriptor is the same | older versions' tooltip painter not compared |

Open in `LegacyGuiDepth` (closed in round 7): the move to the old depth happens when the projection is replaced as the first thing. After `glPushMatrix` in projection mode the emulation has
begun already, so push, identity, `glOrtho(.., 1000, 3000)` without touching the model-view still draws at the modern depth and is clipped. No mod seen; most such code
sets the model-view as well.

Baselines (58e972a7a1): the only lower expectation is ms1122-13 `blocks_ok` 325 to 318. The numbers add up (356 placed, 31 flowed, 7 lost; mixed 952 = 925 + 3 + 10 + 7 + 7;
smoke-coremods1710 1024 = 1018 + 4 + 2). The commit names six 1.12.2 blocks for the seven lost ones. mixed `ledger_gen_dropped` 4 to 3 is stricter, not lower, and within the
comparison's slack of 2. batch18 had raised nothing in these suites. They were measured on the fork's tree, not on this one.

Changed in the merge:
- A gone `@Share` hook that only read the value no longer takes the hooks that set it with it (they may do more than set it).
- An instance `@SubscribeEvent` method inherited from a superclass is passed over; `getMethods()` shows it and the class would have been refused as a whole.

The depth line is ef762a8e1c's (2026-12-10); the merge ec540cf904 (2026-12-12) had kept the older one for untextured geometry only. No commit narrowed it on purpose.

### What follows a compile in the gate, without Gradle

`javac` in rounds of 1500 files at 760 MB, then `ShimAccessWidener` on a copy of the classes, `ShimIndexGenerator`, `check_shim_members.py --index`, tests compiled
against the widened copy and run with the JUnit launcher. What has to be right for a true answer:
- the generated mapping tables on the widener's class path (without them it opens fewer members and the member check lists 407 false removals);
- the game classes with the access transformer applied;
- `build/classes/java/{main,widened}` renewed: `Mc1201TablesAuditTest` and `Stage1165TablesTest` read them;
- no shaded build tools (mergetool's fat jar, jst-cli, AutoRenamingTool) and no Kotlin on the test class path; mergetool's `-api` jar is needed.
- `-g` for the shim classes (`LateInjectorsOnShimsTest` finds a local by its name), the access-transformed classes inside one copy of the merged game jar
  (`AddListenerSafe1201Test` and `ContainedGeometryCallSitesTest` scan the jar), and `forward/` copied to `legacyconnector/forward-names` as
  `processResources` does (`NotchNamesForwardTest`).

## Round 7: up to 6452346ae6, on batch19 8616907843

Thirteen commits; five of them repeat fixes batch18 had already. One path each:

| fork commit | kept | why |
|---|---|---|
| f0fa226730 (#667) | ours (`core.client.ManualOpenWait`, `EntityPlayer.assignContainer`) | same idea; ours leaves a menu alone that a normal screen opened for the same container, the fork's would replace it on 1.12.2 |
| b453c6424f (#666) | ours in `AbstractClientPlayer` | the same change; the fork's test is taken |
| 5820f794d1 (#705) | ours (`core.CreativeTabLook`, bare sound names in `LegacyJarTransformer`) | from the fork: a panel image nobody ships leaves the normal panel; the search bar of 1.7.10 tabs |
| 0a00a07c0d (#669) | ours (`RenderBlocks.mcc$itemMeta`) | identical; the fork's test is taken |
| 4903c3040b, 6452346ae6 | the fork's `Minecraft.debug` (1.7.10 and 1.12.2 shims) | read-only text: a value a mod writes is not read back |
| the rest | the fork's | mixin rows and accessor interfaces (every in-place version whose descriptor is the same), `glMultiTexCoord2*` of unit 0 (1.4.7 to 1.12.2; the `fv` forms and other units still draw nothing), scenarios |

The damage defect of 2e4004e595 (components kept beside the stack's own damage win over a changed damage), by reading:
- 1.7.10 family: not affected, `ComponentCarrier.VANILLA` does not carry the damage.
- 1.13.2 to 1.20.1: not affected. The mod holds the game's own stack; `LiveItemTag` reads and writes the `Damage` component itself, there is no second copy.
- Beta: not affected. `StacksB173.toModern` sets the legacy damage after it applied the kept components.

The gap in `LegacyGuiDepth` named under round 6 is closed: the move to the old depth is made at the first projection of the code's own, also after `glPushMatrix`, as long as
the model-view lies at the depth it had when the emulation began. It is taken back when an inner `glPopMatrix` returns to the game's projection. `glOrtho` without
`glLoadIdentity` before it multiplies the game's projection and still moves nothing.

## Round 8: up to bc42e9758a, on batch19 86a1bdc104

Nine commits. Only the changed files were compiled (against another worktree's build) and only their tests run: no index, no full gate.

| fork commit | kept | other versions |
|---|---|---|
| a285a95755 (#666 `handleInput`) | ours (`core.client.TickInput`); the fork's has no Beta part and runs the events before the override, not inside it | 1.4.7 to 1.7.10 and 1.8.9 to 1.12.2 share the two hosts; Beta: client screens done before, screens run on the server fixed here |
| 224c351fae (#667 kept `Tessellator`) | ours; the fork's test added | 1.12.2 has one `Tessellator` for all threads, Beta's drawing state is per thread: not affected |
| b2be10edf9 (#705 icon) | ours, the same line | 1.7.10 always translated the item; 1.12.2 has no achievements |
| bf35a932a2 (own `overrides`) | the fork's, narrower | one mixin for every version |
| cdf0779d24 (data pack jars) | the fork's, with stricter tests for a native pack | 1.14.4 to 1.20.1 through one detector; older versions have no data pack jars, 1.13.2 has no rule (format 4 is read as 1.14.4) |
| a308565041 (left out jars) | the fork's | every version, one locator |
| bc42e9758a (states before `Blocks`) | the fork's, with the race closed | 1.8.9 to 1.12.2; 1.7.10 fills its vanilla table before it answers and replaces in place; Beta not checked |
| bd16e695d7, 2eab0f364e | scenario and survey tool | - |

Input: the hosts forward every mouse event once, either at once or (a screen with its own `handleInput`) from the queue inside the tick; keys always at once. `Mouse.next()` and
`Keyboard.next()` answer false to 1.7.10 and 1.12.2 mods, so an override that polls them finds nothing to handle a second time.

Data packs, over the 137 local jars with a `neoforge.mods.toml`: 79 were taken as legacy before the correction, 36 after it. The 43 others declare 1.21.1's format or
have its folder names, and most of them had been taken by the older rule for Forge builds already. One of them (`lucky-block-island`) declares formats 1 to 1024 but has only old folders:
the game loads it and reads nothing of it.

## Round 9: up to ab53a617ce plus a1c18af074, e1393aa628, f959097896, 0cc495a14d, on batch20 6c088c33e7

Only changed files were compiled and their tests run (small heap, no Gradle): no full gate, no server, no client.

| fork commit | kept | other versions |
|---|---|---|
| d83fec22dc (test on its own) | the fork's | - |
| 6a553d0f25, 1d85a1264d, 25473b52dc (energy, fluid and stack views of items) | the fork's | 1.8.9 to 1.12.2 share the shim; 1.7.10: not affected by reading (a wrapped stack is always live, its tag writes back through a listener, `IFluidContainerItem` cannot swap its container); in place: not affected by reading (the provider is asked for the stack itself); Beta not checked |
| 23e14ad0a0 (Tinkers add-ons) | the fork's, mod code in `compat/` | 1.12.2 on 1.7.10 only |
| 97f43bbbc5 (survey) | the fork's | tool |
| ab53a617ce (hook rows) | the fork's | rows cover every in-place version |
| a1c18af074 (`getPosition`, #705) | ours (`666f9cf6d7`, the same rule); the fork's test and scenario checks added | 1.8.9 to 1.12.2 share the shim; 1.7.10 `getPlayerCoordinates` already adds the half block; in place: no such shim |
| 8444f61cde (block search, shulker bullet) | nothing left to take: both places were moved in `666f9cf6d7` | as above |
| e1393aa628 (second view under a shader pack) | the fork's; the view's flags are now cleared before Sodium's lists are restored | one second view for every version |
| f959097896 (scenario) | the fork's: a `logabsent` line is gone, the check of the finished block stays | - |
| 0cc495a14d (half see-through texels) | the fork's | 1.8.9 to 1.12.2; 1.7.10 see below; in place and Beta not checked |

The fork's merge of batch 17 had undone some of our files; ours were kept. Other callers of the 1.12.2 `Entity.getPosition()` (`WorldServer.adjustPosToNearbyEntity`,
`CommandBase.parseBlockPos`, command senders and completions) want the half block, as in 1.12.2: none changed.

The seven commits below the fork's head 0cc495a14d that were not named then came in with round 10.

`HalfCutOutBlocks1122`, by reading it, the game, and Iris 1.8.14: only quads asked for with the `cutout` type change, so items and overlays (no type) and the translucent layer do not; a block also drawn
in the solid or translucent layer is left out. A face with an alpha of its own keeps it, times 0.2, which is the old limit on the product. Iris tests cut-out terrain and its shadow at 0.1: a pack that
multiplies by the vertex alpha gets the holes; one that ignores it, or asks for `separateAo` (Iris puts the shade into that alpha), shows the pane as before. 1.7.10: `Assets1710` and `IsbrhBlockModel`
use the `cutout` type (0.1) outside the translucent pass; its limit was 0.5 (round 10, where this class was merged into `FaintCutout`).

PortalMod 1.3.2 (1.16.5), all in the in-place pipeline (1.13.2 to 1.20.1, by the versions that have the member):

- An @Inject that captures locals its target no longer has gets an empty `@Surrogate` (`CaptureSurrogates`), so it costs itself and not the mixin.
- `TitleScreen.CUBE_MAP` and the edition picture are read and written through `MenuBackgrounds1201`.
- W rows also combine an old value, pass handler parameters, read fields, and take `@ModifyArgs` (`OldArgs1201`): reach, creative copy, broken blocks, render distance, `lerpTo`, `useItemOn`,
  tag matches, chunk layers.
- A hook that moves to a subclass shares its mixin's private field (`InjectorCopy.shareFields`, names begin with `lc$shared$`; `SoftLink1201` leaves them alone).
- `sendBlockAction`, `updateChunkPos` are put back, used only when hooked. `getProjectionMatrix` gets the arguments of the `getFov` call before it (`ProjectionArgs1165`).

Limits: the creative copy row goes by 1.16.5's order of calls, 1.17 to 1.19.3 are not covered. An entity whose `updateChunkPos` is cancelled keeps its section also for ticking and tracking.
A mod that calls `getFov` itself between vanilla's two calls changes what the projection hook sees. Without an equivalent: `Block.canSustainPlant` (the game's `Block` only inherits it) and the accessors
`ChunkManagerAccessor2.pmCheckerboardDistance`, `ChunkRenderDispatcherAccessor.pmGetFreeBuffers`, `CompiledChunkAccessor.pmGetTransparencyState`, `GameRendererAccessor.pmGetTick`.

A mixin of two classes needs `remap = false` on its shadows, or Mixin refuses it; `GameMixinRun` shows that offline (it knows MixinExtras now).

## Round 10: the fork's heads 0cc495a14d and 9cd723b84e, buffers, PortalMod's rest, faint texels

Merged with the author kept: `8fa6459dbe` (0cc495a14d; conflicts in the 1.12.2 `Entity` and in `SecondWorldView`, ours kept) and `9885cb3747` (9cd723b84e, no conflicts). No mod code outside
`compat/`, no weakened test, no workflow change.

| fork commit | other versions |
|---|---|
| 365effedee (a system chat line ends the connection) | only 1.19.2; 1.18.2 and 1.16.5 ask the event for its sender, 1.19.4 and 1.20.1 have the nil sender; 1.7.10 and 1.12.2 have no such object |
| 496f1f9f93, 56dc6f9672, 087127b3f6, 9880ddef61, 4e483f3346, 8458df9946 | nothing to add; the thrown weapons were not tested by the fork either |
| 3c9f7067d9 with f49fac05d4 | belong together: the first alone does not start without Iron's Spells |
| 7584af3743 (a source's own buffer) | nothing relied on the shared buffer |

- **Buffer memory** (`a772f65176` with `8cc6e0bcb2`, never one alone): the vertex memory of mods' own buffer sources and builders is freed with them (`CollectedBuffer`), unless a slice of it was handed
  to the mod. 1.13.2 to 1.20.1; the 1.7.10 and 1.12.2 lanes were not checked for a similar leak. Not marked: a slice that a mod's mixin inside the draw itself stores.
- **PortalMod's rest**: `Block.canSustainPlant` (`116bae7f68`), `ChunkMap.checkerboardDistance` (`9e10eea3aa`), free chunk buffers, `transparencyState` and `GameRenderer.tick` (`6caaf2e265`). All
  in-place versions. 1.7.10 and 1.12.2 blocks have a `canSustainPlant` of their own. Limits: `transparencyState` reads
  the section's vertices back from the graphics card (never run), and with Sodium the game's sections are empty. Of its references only those of the datagen class `RecipeGen` are left.
- **Faint texels**: Mojang's clients say 0.5 for 1.7.10 (`EntityRenderer.renderWorld` sets it first and goes back to 0.1 after the terrain) and 0.1 for 1.6.4 and 1.5.2. `ee1df986db` (mipped layer, 1.7.2
  to 1.16.5) and the fork's `HalfCutOutBlocks1122` (vertex alpha) were both on master and undid each other: on 1.8.9 to 1.12.2 without Sodium such a face lost all its texels (alpha 0.2 at a limit of
  0.5), and with Sodium 1.7.10 and 1.13.2 to 1.16.5 were not helped (Sodium 0.8.15 cuts its mipped layer at 0.1). Now one class, `client/FaintCutout`, with the vertex alpha; it also covers icons that a 1.7.10
  block renderer picks while drawing. 1.6.4 and older, 1.17 and newer, Beta: not affected (0.1; Beta not read, its blocks are left alone).

Checked: small javac runs and the unit tests of the changed classes. Not run by this worker: Gradle, a server, a client.

## Round 11: the fork's 9cd723b84e..0dc64bb970, and three limits of round 10

Read: `TinkersLoaded1122`, `Tinkers1122On1710`, `InjectionRepair`, `TargetRemap`, the 14 row groups (their targets looked up in the 1.21.1 jar, no clash with PortalMod's rows; the `A` row of
`DamageSource.playerAttack` serves the injectors that only point at the call, the `W` row of 85da1c9c03 those that mirror it), `SodiumSecondView` (both optional methods exist in Sodium 0.8.15).
Nothing wrong found there. Lanes: the rows cover 1.13.2 to 1.20.1; the Tinkers answer is for 1.8.9 to 1.12.2 add-ons on 1.7.10 Tinkers only; the second view is shared by all.

- **Far chunks**: 1.7.10's `PlayerInstance.addPlayer` and `removePlayer` did nothing either; they use the same watch now (1.7.10 and older). In both lanes a watched chunk is loaded and kept (a ticket per
  player), as the old player managers did: before, a far chunk nobody else kept never arrived. In place: not affected, 1.14's client had the square already and mods brought their own cache. Beta not checked.
- **Faint texels**: blocks of the mipped layer with Sodium and models written in code, see the wiki (Rendering).
- **`super.canSustainPlant`** of a mod's block runs `Block`'s put-back with its hooks when one is hooked (1.13.2 to 1.20.1).

Checked: small javac runs and unit tests. Not run: Gradle, a server, a client.

## Round 12: the open points of round 11

- **Far chunks, the bookkeeping** (`core/FarChunkSets`, apart from the game so that it can be tested): one ticket per player and watch, radius 2, as in the fork. Two ways to lose count were closed: a player
  who has left the level already (a mod's late `addPlayer`) no longer begins a watch, which nothing would have ended; and untracking a chunk that is watched too no longer ends the watch. The 1.7.10 and 1.12.2 shims
  use the watch, 1.16.5 the tracking.
- **1.13.2**: `PlayerChunkMap.getEntry` and `PlayerChunkMapEntry.addPlayer` have no counterpart here (1.14 replaced both), so a mod that calls them fails to link there. None of the 299 jars of the
  1.13.2 corpus names either class, so nothing was added. **Beta 1.7.3**: the shim has no `PlayerManager`, and the client's mods have none to call.
- **Faint texels in Beta**: not affected. Mojang's b1.7.3 client sets the limit to 0.1 at the start and to 0.01 only for rain and snow.
- **Left as it is**: the 1.13.2 to 1.16.5 model written in code, in the mipped layer with Sodium, that shows a faint texture only in the world. Its layers come from the block, not the model; if a model
  around it does not pass the second layer on, the moved faces would be gone, which is worse than drawing them too solid.
- **`ItemStack(CompoundTag)` hooks**: a mod's injection reaches `LegacyHookTargets` as `lc$loaded` while Mixin prepares `ItemStack`, before the class exists (`StackLoadedHookTest`, loader and real Mixin).
- **Small javac runs**: `MixinTargetClientCompat` failed only in this setup. The merged game jar holds its sources too; without a `-sourcepath` javac reads `IModelBakerExtension.java` from it in the middle
  of an `instanceof` and loses the pattern's variable ("cannot find symbol: variable a"). Pass `-sourcepath <empty folder>`.

Checked: small javac runs and unit tests. Not run: Gradle, a server, a client.

## Round 13: the fork up to 57e19eacb7

- **Read and merged** (16 commits): copies of cut-out sprites without their faint texels, hooks of the jukebox, the dragon fight, sent packets and the settings packet, block entities whose type forgot the
  block, model data compared with `==`, rarity names, the probe's choice of builds. None of it doubles a helper of ours; no workflow, network or secret in it.
- **Corrected: 1.13.2 block entities keep ticking.** The fork holds back the ticks of a block entity whose type does not list its block, as 1.14.4 to 1.16.5 did. 1.13.2's `TileEntityType` had no list
  (MCPConfig names none), so a 1.13.2 block with a game block entity (a chest or furnace type) must tick.
- **Added: the settings packet's getters of 1.16.5 and 1.17.1** (`getViewDistance`, `getChatColors`, `getModelCustomisation`, `isTextFilteringEnabled`) reach the fork's `ClientInformation1201`.
- **Left as it is**: 1.17.1 to 1.20.1 did not tick a block entity of an unlisted block either (the chunk's ticker asked the type and logged once); here it ticks. Hooks into the dragon fight's older
  constructor without a seed (1.14.4, 1.15.2) are not put back; no local jar has one.
- **Open, found for the pose questions**: `RenderWorldLastEvent` of 1.13.2 and 1.14.4 had the camera's rotation in GL and no pose stack. Both reach `RenderLevelLast1182`, whose pose such a mod does not
  know, and the model view holds no rotation then. The same is so for the stages `AFTER_SKY`, `AFTER_SOLID_BLOCKS` and the two cut-out ones, which 1.21.1 posts before the level turns the model view.

## Round 14: the fork up to d21d7f113c

- **What a chunk's unload tells a block entity**, by Forge's patches (`World`, `TileEntity`, `LevelChunk`): 1.7.10 and 1.12.2 `onChunkUnload` alone; 1.13.2 to 1.16.5 `onChunkUnloaded` alone (1.16.5's own
  body also runs `invalidateCaps`); 1.17.1 to 1.20.1 `onChunkUnloaded`, then `setRemoved`, as 1.21.1. So the fork's change is right for 1.12.2 to 1.16.5, 1.7.10 did it already, and 1.17.1 and newer must stay.
  A mod of the first group lets go of its network in `onChunkUnload(ed)` and of its chunk ticket in `invalidate`/`remove`: a ticket now outlives the unload and the server's stop, as it did.
- **Corrected in the merge**: the unload rule asked `upTo1165`, which round 13 had turned into `askedOnTick` (without 1.13.2). Both exist now.
- **Fixed: `invalidateCaps`** of mods' block entities was never called (now `CapsInvalidation1201`, for entities too; round 16).
- **Left as it is**: the stack a hook in `addEatEffect` gets is the one in use, so it is empty when a mod calls `eat` itself. Beta's unload was not compared with the game's code.

## Round 15: render stages, empty meshes, Tinkers add-ons of older versions

- **Stage poses** (`ForgeApiTailClient1201.levelStagePose`): `AFTER_SKY`, the solid and both cut-out layers had the camera's rotation nowhere, as `AFTER_LEVEL` before round 13. The pose is now the event's
  matrix without what RenderSystem holds, for every stage. Sodium 0.8.15 posts the layer stages through the same NeoForge hook; Iris 1.8.14 posts its shadow pass's stages itself, with its own matrix. Neither was run.
  **Left:** a mod that hands the pose's own matrix to `VertexBuffer.drawWithShader` between the entities and the weather gets no rotation (`docs/wiki/Legacy-1.20.1-Client-Events.md`, item 1).
- **1.13.2's `RenderWorldLastEvent`** has a class of its own (`RenderWorldLast1132`): its matrix and `staticPlayerX` start at the view entity's feet, 1.14.4's at the camera. `RenderWorldLast1144` needed no
  change for Sodium and Iris: it only turns RenderSystem's matrix, after the level is finished, and what the layer draws in it is flushed inside. The depth is `client/WorldLastDepth`'s matter.
- **Entities' `invalidateCaps`** runs when an entity is removed (`Entity.remove`): 1.13.2 to 1.16.5 `remove(false)`, 1.17.1 to 1.20.1 the end of `remove(reason)`; no version did it for an entity whose chunk unloads.
  A method a mixin adds to a game class (Supplementaries' minecart) is called since round 16.
- **1.19.2's unload order**, read in Forge 43.4.0's patch: `onChunkUnloaded` for all, then `setRemoved` for all, both with `invalidateCaps`, as in 1.17.1, 1.18.2 and 1.20.1.
- **Empty meshes**: `VertexBuffer.upload` of one crashed (1.19.2, 1.20.1) or left the buffer's old content to be drawn (1.14.4 to 1.18.2, where the upload was skipped). The buffer is emptied now.
- **Tinkers add-ons of 1.8.9 to 1.11.2** take the same path as 1.12.2's (they are hosted as 1.12.2). A Tinkers jar of those versions that serves as the library lost its version and was translated without that
  version's tables; it keeps it now. No such add-on or Tinkers jar is among the local ones, so whether it then links is not known. With a Tinkers jar of two versions in one pack the first by name is the library.
- **Modules that are not opened** (gadgets, world, commons): an add-on that asks is told no and leaves that part out (Hunger Overhaul's drying times, the only local one that asks). Add-ons that read
  `TinkerCommons` without asking (Construct's Armory, PlusTiC, Tinker I/O, Shadows of Greg) find its items empty; not looked into.

## Round 16: the fork up to 9561c0bfc6

Both sides had fixed the same defects. One mechanism each is left:

| Defect | Kept | Taken over from the other |
|---|---|---|
| Capabilities end with their block entity or entity | theirs, `CapsInvalidation1201` (listeners of attached providers, methods a mixin adds to a game class, players left out) | a failure is written down and the chunk's other block entities still go. A mod's override tells the listeners through its `super` call, so once |
| A hosted entity's override that calls `super` | ours (the host's `mcc$super...`, the vanilla method of the host class) | pushes on collision (`applyEntityCollision`, both shims) |
| `onBlockAdded` of a generated block that waited for its chunk | ours (`mcc$deferredAdded`, blocks with their own last, fluids at the end) | the mark `SET_AGAIN`; 1.7.10 and Beta run it for another metadata of the same block too |
| The depth behind translucent blocks for `RenderWorldLastEvent` | ours, `WorldLastDepth` (only with a listener, off under a shader pack, second views) | nothing; 1.13.2's own event goes through it now |
| Sheets pending at a GL state change | ours | the bed, shulker box and sign sheets for a buffer source that is not the game's |
| 1.12.2 `VertexBuffer` decoded on every draw | ours | their test |
| Old vanilla model names | ours, `vanilla-model-names.tsv` (1.8.9 to 1.20.1; 505 of their 508 names were in it) | the three potion bottles, for names made in code |
| Full colours in an item's own font | ours, `core/FontRuns` (1.7.10 too) | nothing (their `FontRenderer` part went again in round 17, as they dropped it themselves) |
| The shade beside 1.12.2 blocks | ours (the same rule, with Beta and 1.13.2) | nothing |

- **1.13.2 read in Forge 25.0.219's patches**: `World.tickEntities` ticks every `ITickable` whose chunk is loaded and never asks the type for the block; an unloaded chunk's tiles hear `onChunkUnloaded` alone;
  `TileEntity.remove` runs `invalidateCaps`. So the tick rule leaves 1.13.2 out and the unload rule has it, as merged.
- **Other versions**: hooks on the clouds and on the hotbar's items also follow for 1.16.5 (no projection matrix, no seed there). `ModelBlockDefinition.GSON` and the Tinkers casts serve 1.8.9 to 1.12.2 through
  the one shim. Disks of 1.16.5 and 1.17.1 were converted by `Worldgen1165` already. Sprite, orb, crosshair, player texture and pack source hooks have the same shape in 1.16.5. Not covered: 1.14.4 and older mixins into
  `TextureAtlas.stitch`, and 1.15.2 and older mixins into the crosshair, whose calls had no pose stack.

## Round 17: the fork up to aa16a45af5

The contributor had merged our versions up to a78da86583. Where both had chosen the same, theirs is taken as it is (`PrivateUseColors`, `FontRenderer`, `LegacyFont1122Test`, `quick_check.py`, the tooltip scenario,
`CapsLifecycle1201`). What still differs from the fork, and why:

- **`CapsInvalidation1201.removed`**: theirs tells the attached providers' listeners first and then runs the mod's `invalidateCaps()`, whose `super` call tells a block entity's listeners again (`ApiCompat.invalidateCaps`).
  Here an override runs alone and `super` tells them, as in Forge. `Entity.invalidateCaps()` called by a mod (or as `super`) tells the listeners; in theirs the row does nothing.
- **`DeferredGenWrites.placeInRegion`**: theirs runs a waiting block's `onBlockAdded` only for another block. 1.7.10 and Beta ran it for another metadata of the same block too; 1.12 did not.
- **A block with light of its place**: `DynamicLight1201Pass` (c8496c1399) already says so for every translated block class, 1.16.5's `getLightValue` included. Their `PlacedLight1201` and its row did it a second time and are left out;
  their tests ask the pass.
- `VanillaModelAliases1122Test` keeps the bottle and magma cases.

Then 6b407a4098 (62ed558be3, frames kept only for the methods in which a translated mixin reads locals) came in without a conflict.

Read for correctness:

- **An unknown item name is null** (b13182ffbb): right for 1.8.9 to 1.12.2. Every caller of `Item.REGISTRY.getObject` and `getByNameOrId` in the shim and the bridges was read: each checks null or hands it to the `ItemStack` constructor
  or `LootEntryItem`, which take it. All 411 item names of the 1.12.2 table have an item of 1.21.1 through `Vanilla1122.itemByName`'s renames (compared with the item models of the 1.21.1 jar), so no vanilla name became null.
- **Waiting mods** (807fe59073): one worker more per waiting one, given back in `finally`, under one lock; a mod that requires another in a circle is still ended by the time limit.
- **Hooks asked twice** (d877866012): `onBlockStartBreak` once per side, as Forge did; the 1.12.2 question (`StartBreak1122`) looks at hosted items, this one at translated classes. Cures, render box and `canEquip` had only stubs before, which are gone.

## Round 18

- **A pose's own matrix given to `VertexBuffer.drawWithShader`** between the entities and the weather, in block entity and entity renderers and in the first person hand: 1.20.1's held the camera's rotation, here only
  RenderSystem does. `PoseDraw1201Pass` + `LevelPose1201`, all in-place versions from 1.17.1 (1.16.5's `VertexBuffer.draw(matrix, mode)` always multiplied RenderSystem's in, `Vertex1165.draw`). Of the local jars The
  Midnight Lurker and The Cosmic Spokespersons do it at `AFTER_PARTICLES`; Goetic Legacy and The Silence multiply RenderSystem's in themselves and were right.
- **The poses of cloud hooks and of `renderLevel` hooks** held the rotation while RenderSystem did too: what such a hook drew through a buffer source was turned twice. They get the pose without it now
  (`LevelPose1201.pose`; a changed `renderLevel` pose goes back complete). A 1.18.2 to 1.20.1 `renderSky` hook got an empty pose, so its sky stood still; it gets the rotation.
- **Hooks without a pose stack**: `renderClouds(FDDD)` of 1.13.2 and 1.14.4, `renderCrosshair()` and its `blit` up to 1.15.2, `prepareToStitch` (MCP `stitch`) of 1.14.4 with its `Iterable`. No jar here has one.
- **Structure of a start in 1.16.5 and 1.17.1**: not affected. Their queries name the structure and the start answers that one (`StructureStart1171.of`).
- **`SignEditScreen` hook of 1.16.5**: left. The texture came from `SignRenderer.getMaterial(Block)`, 1.21.1 asks by wood type; none of the 700 jars of 1.14.4 to 1.16.5 here hooks it.
- **Chat hooks of 1.16.5**: scenario `konkrete1165-chatline` (Konkrete's `LocalPlayer.chat` mixin; group `new`).
- **Tinkers add-ons that read `TinkerCommons`** (looked up, not changed): Construct's Armory (`matMendingMoss`, `matReinforcement`, `matCreativeModifier`, `blockGlow`, `bacon`), PlusTiC (`matSlimeBallBlood`), Shadows of
  Greg (`blockClearGlass`), Tinkers' `TinkerSmeltery.searedBlock` in Construct's Armory and Future MC. The item fields are `EMPTY`, the block fields null (`ToolStandIns1122.modifiers`). They need the items of
  Tinkers 1.7.10 (or the native Tinkers) once those are registered, so in `bindFluidHolders`, not where the fields are filled now.

## Round 19: the fork up to 9826b71759

Two merges (8c6c659139, 9826b71759), both without a conflict; everything the contributor pushed is in, unchanged. Nothing of it is a second mechanism for something of ours: batch 21's pack order (1626a269a8)
and the fork's `GeneratedPack.building()` touch different lines, and both stay.

What the other versions needed:

- **Furnace lists by content, enchanted results**: the fork has them for the 1.7.10 and 1.12.2 families. Beta keeps its furnace recipes as they were added and has no enchantments; 1.13.2 to 1.20.1 recipes are files.
  Added here: an enchanted *ingredient* of 1.8.9 to 1.12.2 (`IngredientNBT`, and stacks shown with their data) became the plain item for the same reason (`RecipeStacks.ingredient`).
- **Textures while a data pack is built**: one flag for all shims (`GL11` of 1.12.2 extends 1.7.10's, Beta binds through `RenderContext`); in-place mods bind through the game.
- **Reed-like items, wrapped mobs**: 1.12.2's mobs had their helpers. Vanilla's `Items.REEDS` and the like are an `ItemBlock` in 1.12.2 code here, 1.12.2 had `ItemBlockSpecial`: a cast to it fails. Left; no mod known.
- **`EntityEvent.EnteringChunk`**: 1.13.2 to 1.16.5 had it for moves only, now also for an entity put into the world.
- **`AchievementEvent`**: 1.8.9 to 1.11.2 have it too now (`Achievements1112`, `EntityPlayer.addStat`).
- **`PotionEvent`, `GameRuleChangeEvent`, village block events**: 1.13.2 to 1.18.2 map `PotionEvent` onto NeoForge's; Forge dropped the rule event in 1.13; 1.12.2's village pieces asked already.
- **Subtypes of another version's item**: not needed in 1.7.10 code, where each subtype of a 1.12.2 item is an item of its own.
- **Double slabs**: one table for the 1.7.10 and 1.12.2 families; Beta gives id 43 an item in a table of its own (`VanillaB173`).

## Round 20: the fork up to 6e1c0e68a5

- The fork's last commits move 1.7.10's item frame and wither skull renderers to `client.renderer.tileentity`, where 1.7.10 has them (the 1.4.7 to 1.6.4 name tables already pointed there).
  1.12.2 has the frame renderer under `entity`, its right place; its wither skull renderer is synthesized and was not looked at.
- 1.12.2 Tinkers add-ons next to the 1.7.10 or the native Tinkers: `compat/tinkers/Content1122` fills the item and block fields of the original's classes after every mod's preInit, before the
  registry events. Limits: a glow block places nothing (1.7.10 has none), moss, blood slime and silky jewels do not exist in the native Tinkers, clay casts stay empty, and a block of the
  other Tinkers that stands in the world still reads as its stand-in (Tinkers' Complement's melter next to a placed tank).
- 1.12.2's `ItemBlockSpecial`: 88 casts or `instanceof` in 1703 local jars of 1.8.9 to 1.12.2 (Botania's rannuncarpus, Nutrition's cake, AE2-UEL's formation plane, Dynamic Surroundings).
  `Vanilla1122.VanillaBlockPlacer` for the seven items and string; 1.8.9's `ItemReed` is renamed to the class. 1.7.10 has had `ItemReed` before.
- Refmap-only selectors in `LocalCaptureFrames` are no defect: every translator writes the refmap's names into the annotations or drops them, and removes the refmap (`LegacyMixinConfigs`,
  `Mixin1201.config`, `Mcp1165Names.applyRefmaps`; the Fabric lane names an empty one). At run time the selector in the annotation is the one Mixin uses.
- `alfheim1710-revealing-helmets` cannot be pinned: Thaumcraft 4.2.3.5 and Baubles 1.0.1.10 are not on Modrinth (looked up by hash).

## Server checks owed

Round 19, client scenarios: `konkrete1165-chatline`, `forge-events-posted`, `alfheim1710-revealing-helmets` (the last two seen by the contributor in a hidden client). By hand: a 1.12.2 recipe with one certain enchanted book
refuses other books.

Client scenarios, need a window (lead): `tools/dev/verify-client.sh thermal1122-fam` (never run in its corrected form), `endergetic1165-end`,
`byg1165-generators` (Oh The Biomes You'll Go 1.3.5 for 1.16.5) and
`aether1122-waiting-chest` (`SEARCH_EXTRA=<checkout>/test-mods-audit/1.12.2`). `mod-enchantment-levels-1122.js` is owed in
`worker-nench-2026-12-22.md` already. The command below replaces `run-subtest/world`.

Round 2, client scenarios: `firework665`, `itemdata1201`, `itemdata1122-look`, `itemdata1710-look`, `mc1165-runtime-loot`, `copycats1182-sprite-parts`,
`tc4-seethrough` (the gated culling mixins), `plustic1122-on-tinkers1710`, `plustic1122-traits-on-1710`, `tinkers1122-modifiers-on-1710`. By hand on a server:
a world with 1.7.10 and 1.12.2 chunk loaders saved before 4a10034b05 keeps both versions' tickets.

Round 4, client scenarios: `irons1201-addons-native` (needs the native Iron's Spells and the add-ons it lists), `voidscape1201-item-model-folders` with and
without the performance mods. By hand: a Farmer's Delight cutting recipe of a 1.20.1 add-on on the native build.

Round 5, client scenarios: `journeymap1182-hud`, `atm7loom1182`. By hand: a 1.20.1 mod's armour with a model of its own (AzureLib or GeckoLib) is drawn once and not
over the vanilla model; an Iron's Spells add-on's spell book shows its attributes; chest loot of such an add-on without its spell school.

Round 6, client scenarios: `cpm1710-model-parts` (see-through body of an invisible teammate), `securitycraft1122-feed`, `securitycraft1122-feed-pack`,
`firework665`, `firework665-climb`, `irons1201-addons-native`, `airdrop680`, `xaero1710-net`, `camera1201-held-view`, `witchery1710`. Server suites: `ms1122-13` (needs
tinkersarsenal-0.7.2.jar), `mixed`, `smoke-coremods1710` against the new baselines. By hand, for the depth writes: 1.7.10 and 1.12.2 glows, beams and see-through models in the world,
in front of and behind water, with and without a shader pack.

Round 7, client scenarios: `factory667`, `malisis1122-container`, `malisis1710`, `station666`, `furniture705`, `pistonitems669`, `glasscraft714`,
`irons1201-circlet`, `shared-hooks1201`, `xaero1710-net`, `b173-millenaire-furnace`. By hand: a 1.7.10 or 1.12.2 HUD or screen that draws an item or model under
`glOrtho(.., 1000, 3000)` after `glPushMatrix` in the projection (none known); a 1.7.10 creative tab with a search bar.

Round 8, client scenarios: `gcmap666`, `mixed667`, `datapack1201-wrapped`, `malisis1122-container` (its new door part). By hand: a multi-version Modrinth data pack jar
for 1.21.1 (for example `creeper-drop-tnt`) works as the game's own; Tinkers' Construct 1.12.2 bows look right and log no model errors; the "is left out" lines of a real pack.

Round 9, client scenarios: `portalmod1165-light` (the lead adds it), `moved-hooks1201`, `thermal1122-modern-charger`, `plustic1122-tools-on-1710`, `plustic1122-lasergun-on-1710`,
`tcomplement1122-tools-on-1710`, `furniture705` (also with a shader pack), `securitycraft1122-feed`, `securitycraft1122-feed-pack`, `mixed667`. By hand with PortalMod 1.3.2: the main menu opens;
breaking and placing a block through a portal; an entity standing in a portal at a chunk border; the view through a portal and the hand; middle click in creative; walking through a portal
costs no hunger.

Round 10, client scenarios: `furniture705` without the performance mods, with them, and with a shader pack (the oven's door has its frame and shows the trays), `moved-hooks1192`,
`plustic1122-arrows-on-1710`, `tinkers1122-overlays-on-1710`, `tinkers1122-modifiers-on-1710`, `tinkers1710-after-addon`, `gcmap666`, `mixed667`, `irons1201-dropped-items`,
`irons1201-dropped-items-server`, `irons1201-circlet`, `xaerominimap1192-compass`, `xaerominimap1201-compass`. By hand: a 1.7.10 block with half see-through texels outside the translucent pass, also one
drawn by a block renderer; PortalMod 1.3.2: a view through a portal onto water and stained glass, plants on its blocks, memory over ten minutes of play.

Round 11, client scenarios: `securitycraft1122-feed-far`, `securitycraft1122-feed-server` (the watched chunks are loaded by a ticket now), `tinkers1122-loaded-on-1710`,
`moved-calls1192`, `moved-calls1201`, `furniture705` with and without the performance mods. By hand: a 1.7.10 mod that shows a far place; with Sodium a block of the mipped layer with half see-through
texels, also while a piston pushes it; a plant hook on a mod's soil block.

Round 12, client scenarios: `securitycraft1122-watched-chunks` and `securitycraft1122-feed-server` again (their bookkeeping moved to `FarChunkSets`).

Round 13, client scenarios: `atum723`, `betweenlands316-items`, `faint1165`, `faintcrops705`, `furniture705` (also with a shader pack), `ie1165-reinforced-crate`, `mcwfurniture1165-drawer`,
`create1182-outlines`, `moved-hooks1201-jukebox`, `sent-packet1182`, `sent-packet1192`, `dragonfight-own-keys1182`, `dragonfight-own-keys1192`. By hand: a 1.13.2 machine with a game block entity runs.

Round 14, client scenarios: `lootjs1182`, `lootjs1192`, `connected-glass1201` (none was run yet). By hand: Immersive Engineering 1.16.5 wires across a chunk border after walking away and back, and leaving
such a world with C2ME; a 1.12.2 chunk loader still loads after a restart; a 1.20.1 pipe beside a machine that is broken.

Round 15, client scenarios: none of its own. By hand, looking in several directions, also with Sodium and with a shader pack: a 1.20.1 mod that draws at an early stage (Alex's Caves, Ice and Fire); the block
outline a 1.13.2 mod draws lies on the block, in first and third person.

Round 16, client scenarios of the fork: `betweenlands316-doors`, `betweenlands316-looks`, `tconstruct1122-tooltip-colours` (its check asks `FontRuns` now), `ie1165-wire-unload`, `adastra1201-clouds`,
`twilight1182-soil-patches`, `thermal1122-jei-placeholders`, `tinkers1122-native-foundry`.

Round 17, client scenario of the fork: `botania1165-terra-pick`. By hand: a 1.16.5 mod's own client command typed in the chat runs once and is not sent; a normal line and a clicked command are sent once.

Round 20, client scenario: `forge-events-posted` (now with AutoRegLib and Iron Chests, pinned). By hand: Construct's Armory with the 1.7.10 Tinkers (its tool forge recipes, a reinforcement on armour);
a 1.12.2 Botania rannuncarpus plants sugar cane; a cake, a repeater and string placed by a 1.12.2 mod.

```checks
check: item-data-round
command: rm -rf run-subtest/world; export LIBS=lib; tools/dev/run-server-script.sh item-data-round 200 100 && tools/dev/run-server-script.sh item-data-round 200 100
expect-log: PHASE 2 \(loaded\)
reject-log: \bBAD\b
control-log: PHASE 1 \(round\)
```
