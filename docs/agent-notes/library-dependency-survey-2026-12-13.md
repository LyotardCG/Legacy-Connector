# Library dependency survey: what could replace our own code (2026-12-13)

The maintainer asked which libraries or API mods could become a dependency of Legacy Connector itself (required, optional, bundled or
shaded) and replace parts of our hand-written code, where a maintained library would be more stable than our own. This is the other
direction from `library-bridge-survey-2026-12-13.md`, which asked which modern libraries legacy content could be bridged to.

Weighting, as corrected by the maintainer during the sweep: a required mod that players download themselves is an acceptable, normal
cost. It does not rule a library out. Popularity lowers that cost: a library that most 1.21.1 packs already contain costs players
nothing. Stability, and how much fragile code of ours a library replaces, decide the verdict. Licence matters only for bundling or
shading. An all-rights-reserved or GPL mod can still be a required separate download.

This is desk research only. No jar was downloaded or run, nothing was tested in a game, and no code was changed. The repository was
read at `3216ecd70`.

**How facts are marked.** "src:" = read from the repository (path given). "web:" = read from a public page or API on 2026-12-13 (URL
given). "cache:" = read from a dependency descriptor in the local Gradle cache (the exact runtime libraries NeoForge 21.1.258 and
Minecraft 1.21.1 put on the game's classpath). "mem:" = from memory, not checked in this sweep.

**How churn is counted.** "Commits" = `git log --oneline -- <path> | wc -l`. "Fix-like" = the commits whose subject contains fix, crash,
broke or an issue number. The history starts on 2026-10-10 (6,611 commits), so these are two months of data.

## What the game already ships (cache)

`net.neoforged:neoforge:21.1.258` (`.module` in the Gradle cache) brings at run time:
- night-config core and toml 3.8.3
- MixinExtras 0.5.5 (`mixinextras-neoforge`)
- Fabric's fork of SpongePowered Mixin, 0.16.4 (`net.fabricmc:sponge-mixin`)
- Nashorn 15.4
- accesstransformers 10.0.1, coremods 7.0.3, typetools, ASM 9.10.1 (with asm-util)

`minecraft-dependencies:1.21.1` brings:
- DataFixerUpper, Brigadier, Guava, Gson, fastutil, JOML
- commons-compress, commons-io, commons-lang3, commons-codec (client)
- jorbis, lz4-java, ICU4J

It does not bring: xz-java (`org.tukaani`), Caffeine, SrgUtils, mapping-io or tiny-remapper.

## Ranked table

Sizes are `wc -l` of the files named (src). The verdicts are explained in the sections that follow.

| # | Our subsystem (main files) | Lines | Churn (commits / fix-like) | Candidate library | Licence | How shipped | Verdict |
|---|---|---|---|---|---|---|---|
| 1 | TOML reading of `mods.toml` / `neoforge.mods.toml`: `loader/.../ModsToml.java`, plus regex readers in `LegacyJarInspector` (4 sites), `ClientOnlyMods1201`, `Forge1201DependencyResolver`, `Gap1201`, `LibraryFallbackSurvey1201` | 116 + about 10 regex sites | ModsToml was written for #519 after "a line-based reader per call site broke on each of these in turn" (its javadoc) | night-config toml 3.8.3 | LGPL-3.0 (mem) | Already on the game classpath, a dependency of FML itself (cache: FML `loader-4.0.45.pom`) | **Replace now** |
| 2 | Forge chunk tickets: 1.7.10 `ForgeChunkManager` (shim, 434), 1.12.2 `ForgeChunkManager` (shim, 295) | 729 | 1.7.10 file: 10 commits, among them the Alfheim watchdog stall and the 1.4.7 quarry ticket persistence | NeoForge `TicketController` / `RegisterTicketControllersEvent` (built in; already used by the 1.20.1 shim, `legacyconnector/v1_20_1/net/minecraftforge/common/world/ForgeChunkManager.java`) | LGPL-2.1 (NeoForge) | Built in | **Replace now** (the internals behind the legacy API; small) |
| 3 | 1.20.1 mixin repair: `transform/Mixin1201.java` (1,324) + `transform/mixin1201/*` (1,610: `InjectionRepair`, `HandlerResigner`, `ParamAlignment`, `TargetRemap`, `Refmaps`) | 2,934 | Mixin1201: 65 / 25; mixin1201: 18 / 5 | Sinytra Adapter (`org.sinytra.adapter`, Su5eD maven), the dynamic mixin patcher of Sinytra Connector | MIT (web: api.github.com/repos/Sinytra/Adapter) | Shade or plain entries (depends only on ASM, web: `build.gradle.kts`) | **Replace later** (spike 1) |
| 4 | 1.20.1 item NBT to data components in data files: `resource/ItemComponents1201.java` (496) + `resource/Snbt1201.java` (263) | 759 | 3 / 0, 1 / 0 | Mojang DataFixerUpper and vanilla's own item-stack fixes (in the game) | Mojang (in game) | In game; not reachable from the loader (no Minecraft classes yet) | **Replace later** (spike 2) |
| 5 | Mapping file parsers and joins at build time: `mapping/BetaMappings.Tiny`, `Mc125Mappings` (tiny v2), `SrgMojangTable` (tsrg + ProGuard), `McpMappings` (CSV), `tools/forge1201/Forge1201SrgNameMappings` | about 600 of parsing in the 5,929-line `mapping` package (the rest are audits) | `mapping`: 44 / 9 | FabricMC mapping-io | Apache-2.0 (mem) | Build-time only (Gradle `JavaExec`); nothing ships | **Replace later** (spike 3, low) |
| 6 | Runtime dimensions: `v1_7_10/dimension/RuntimeDimensions.java` + `v1_12_2/dimension/RuntimeDimensions1122.java` | 295 | 3 / 0 | Infiniverse (Commoble) | MIT (web: Modrinth search) | Required mod or bundled (it is a mod with mixins) | Replace later, low: only if Mystcraft ages or Galacticraft stations break |
| 7 | 1.12.2 connected-texture fallback renderer: `v1_12_2/client/ConnectedTextures1122.java` | 411 | 1 / 0 | Continuity (already used when present) | LGPL-3.0 (web: Modrinth) | Could become a required mod (82.9 M downloads, NeoForge 1.21.1) | Keep ours (small, no bugs; making Continuity required would gain about 400 lines only) |
| 8 | Legacy GL fixed-function emulation, Tessellator, display lists, LWJGL 2 shim (`v1_7_10/client`, `v1_12_2/client`, `legacyconnector/v1_7_10/org/lwjgl`) | 18,622 + 13,235 + 10,032 | 535 / 183, 241 / 102, 108 / 29: the most bug-prone area of the project | none that fits (Veil, ImmediatelyFast, Sodium/Iris APIs, LWJGL3ify) | n/a | n/a | Keep ours |
| 9 | Legacy GLSL to GLSL 150 core: `core/glsl/GlslTranslator.java` (+ the programs) | 2,569 | 15 / 1 | IrisShaders glsl-transformer | **AGPL-3.0** (web: github.com/IrisShaders/glsl-transformer) | Could not be bundled; Iris carries its own copy | Keep ours |
| 10 | Runtime data/resource packs: `core/pack/*` (`GeneratedPack` implements `PackResources` through NeoForge `AddPackFindersEvent`) | 2,831 | 39 / 5 | Moonlight Lib dynamic packs; BRRP; ARRP | Moonlight: LGPL with an extra dependency clause; BRRP and ARRP: MPL-2.0 (web: Modrinth) | Required mod | Keep ours (already the native NeoForge hook) |
| 11 | Mixins into vanilla/NeoForge (`mixin/`, 449 files) | 14,528 | 317 / 65 | MixinExtras (already in use: 188 files import `com.llamalad7`), NeoForge events | MIT | Shipped by NeoForge | Already a library; most of the mixins are coremod replay sites with no event equivalent |
| 12 | Bytecode remapping: `transform/LegacyRemapper.java` (extends ASM `Remapper`), `ShimLinker`, `Hierarchy` | 759 + 693 + 422 | LegacyRemapper: 51 / 16 | tiny-remapper; NeoForged AutoRenamingTool (LGPL-2.1, uses SrgUtils, web: github.com/neoforged/AutoRenamingTool) | LGPL | Shade | Already a library (ASM); keep ours |
| 13 | Vanilla flattening (numeric id + meta to 1.13+): `core/flatten/VanillaFlattening.java` | 511 | 24 / 14 | DFU / `BlockStateData` | in game | in game | Already a library: it runs the game's own fixers (src javadoc) |
| 14 | Legacy OBJ / Techne / AdvancedModelLoader (`legacyconnector/v1_7_10/.../client/model/obj`, `techne`; 1.12 `OBJModel` 1,056) | 516 + 1,056 | 5 / 1 | NeoForge OBJ loader (`neoforge:obj`) | LGPL-2.1 | Built in | Already a library for 1.12 blockstate models (`v1_12_2/ObjAssets1122.java`). The legacy parser classes are API surface that mods read field by field. GeckoLib does not fit |
| 15 | Legacy config files and GUIs (`Configuration`, `Property`, `GuiConfig*` of 1.7.10 and 1.12.2) and our own `LegacyConfig` (846) | 11,450 + 846 | LegacyConfig: 79 / 11 | NeoForge `ModConfigSpec` + `ConfigurationScreen`; Cloth Config; YACL | LGPL | Built in / required mod | Keep ours |
| 16 | Legacy sound (paulscode shim, `LegacyCodecs`, `LegacySoundFiles`) | 2,498 + 450 | small | game's own Vorbis decoder, JDK WAV | in game | in game | Already a library |
| 17 | Legacy networking (`SimpleNetworkWrapper`, `FMLProxyPacket`, `PacketCustom` on NeoForge payloads) | about 1,600 | `NetworkBridge`: 14 / 4 | NeoForge payload API (already used) | built in | built in | Already the native API; keep |
| 18 | Capabilities and energy units (`api/internal/*`, `ForeignEnergy1710`) | 2,223 | n/a | NeoForge capabilities (already used) | built in | built in | Already native; no unit-conversion library exists that is worth a dependency |
| 19 | Fake players (`core/LegacyFakePlayers`) | 56 | small | NeoForge `FakePlayer` (already the base class) | built in | built in | Already native |
| 20 | Scala / Kotlin language support (`BundledLibraries` 465, `ScalaSigRelocator` 243, `KotlinMetadataRelocator`) | about 900 | `BundledLibraries`: 12 / 3 | Scalable Cat's Force (Scala 2.13, Apache-2.0); Kotlin for Forge (LGPL-2.1) | see left | required mod | Keep ours: the wrong Scala binary version, and Forgelin mods shade their own Kotlin |
| 21 | Java 8 to 21 compatibility (`compat/jdk`: removed JDK APIs, final-field reflection, `Unsafe`, `IMPL_LOOKUP`) | 3,576 | 84 / 24 | Jakarta XML Bind (`DatatypeConverter` only); no maintained "module opens" helper | EPL/BSD | Shade | Keep ours |
| 22 | LZMA "alone" decoder for Forge `binpatches.pack.lzma`: `transform/Lzma.java` (Pack200 already through the game's commons-compress, src `ForgeBinPatches.java:96`) | 218 | 1 / 0 | xz-java (`org.tukaani:xz`; commons-compress's LZMA stream needs it) | 0BSD / public domain (mem) | Shade into the loader | Keep ours (small, done, never broke; a shaded xz is about 100 KB for nothing gained) |
| 23 | Translation cache, shared cache (`SharedCache` 218, cache keys in `LegacyModLocator`) | about 500 | 2 / 0 | none (content-addressed cache libraries are for services) | n/a | n/a | Keep ours |
| 24 | Dev-tool scripting (`core/DevScript`, `RemoteControl`, `js.sh`) | small | n/a | Nashorn (shipped by NeoForge, cache) | GPL-2.0 with Classpath Exception | in game | Already a library |
| 25 | Class-file audits and link probe (`loader/audit`, `tools/BytecodeCheck`, `tools/forge1201/*`) | 893 + 500 + 15,048 | n/a | ASM analysis (already used); jdeps does not fit (no hierarchy-aware linking against a shim) | n/a | n/a | Already a library |
| 26 | Biome placement, End biomes, village pieces, structures (`core/worldgen`, `LegacyBiomes`, `compat/biolith`) | 3,826 + more | `core/worldgen`: 44 / 13 | TerraBlender (required dependency already), Biolith (optional already), Lithostitched, YUNG's API | LGPL / MIT | required / optional | Already libraries where they fit. Lithostitched's template-pool additions do not fit code-built `StructureComponent` village pieces |
| 27 | 1.20.1 access transformers | 160 | n/a | NeoForge's AT system (the rewritten `META-INF/accesstransformer.cfg` is handed to it, src `Forge1201Transformer.java:1123-1155`) | built in | built in | Already a library |

## Replace now

### R1. TOML: night-config behind `ModsToml`, and every regex reader routed through it

- **What we have.** `loader/src/main/java/org/kylepitcock/legacyconnector/loader/ModsToml.java` is a hand-written TOML subset reader.
  Its javadoc records why it exists: per-call-site line readers broke one after another (#519, `[[mods]] #mandatory`). Regex readers
  are still outside it:
  - `LegacyJarInspector.java:453, 583, 1085, 1171`
  - `transform/ClientOnlyMods1201.java:27`
  - `tools/forge1201/Forge1201DependencyResolver.java:23`
  - `tools/Gap1201.java:301`
  - `tools/LibraryFallbackSurvey1201.java:89, 109`

  Each regex accepts a different subset of TOML: quoting style, whether the line is anchored, and whether dependency tables are cut off.
- **Library.** night-config toml 3.8.3. FML itself depends on it (cache: `fancymodloader/loader-4.0.45.pom` lists
  `com.electronwill.night-config:core` and `toml`; the NeoForge 21.1.258 module pins 3.8.3). Players install nothing extra, and nothing
  is bundled. FML parses every native `neoforge.mods.toml` with it. Forge 1.20.1 parsed 1.20.1 `mods.toml` with night-config too (mem),
  so every file we need to read was valid for this parser on its own platform.
- **Plan.**
  1. `ModsToml.parse` tries `new TomlParser().parse(text)` first, then maps the `Config` into the existing `Table` records, so callers
     do not change.
  2. On `ParsingException`, fall back to the current tolerant code. This is cheap insurance for hand-edited legacy files, and it should
     log once per jar.
  3. Replace the regex sites listed above with `ModsToml.modIds` / `dependencies`.
  4. Leave `SideBySide.java:171` as a regex. It rewrites the text, and night-config's writer would lose comments and layout.
- **Classes removed.** None outright. About 80 of the 116 lines become the fallback path, and about 10 private regex readers go.
- **Risk.** The loader is an FML service. The only thing to confirm is that night-config is readable from the loader's module layer.
  FML's own loader module reads it, and our loader already uses FML/modlauncher classes from the same layer (mem). The first
  `compileJava` plus one server start proves it. Version drift: newer NeoForge hosts also ship night-config (mem), and the API used
  (`TomlParser`, `Config.get`) has been stable since 3.x.
- **Verify.** Add a unit test with the #519 file, a multi-line array, a `'''` string and the inline-table form (the line 453 regex). Then
  run `tools/dev/verify.sh` with the suites that hold 1.20.1 and native-library jars (the 1.20.1 suite and the side-by-side cases), and
  `tools/compat/probe.py` over a 1.20.1 directory, comparing mod ids and dependency counts in the report.

### R2. Legacy chunk tickets on NeoForge's `TicketController` (1.7.10 and the older versions forwarded to it, 1.12.2)

- **What we have.** Three versions take three routes:
  - **1.7.10**: `legacyconnector/v1_7_10/net/minecraftforge/common/ForgeChunkManager.java:390` (`mcc$setForced`) writes the legacy
    ticket's chunk into vanilla's `ForcedChunksSavedData`, which is the `/forceload` set. A player's `/forceload remove all` therefore
    drops every legacy mod's loaded chunks. A legacy ticket released on a chunk the player had force-loaded removes the player's entry.
    The tickets themselves are saved a second time in our own `Store` saved data.
  - **1.12.2**: `legacyconnector/v1_12_2/.../ForgeChunkManager.java:189` adds its own region ticket.
  - **1.20.1**: `legacyconnector/v1_20_1/.../ForgeChunkManager.java` already uses NeoForge's `TicketController`, one per mod id.
- **Library.** NeoForge's built-in mod chunk loading: `TicketController`, registered in `RegisterTicketControllersEvent`. It keeps tickets
  per owner, saves them, and calls a validation callback when the world loads, which is where the legacy `LoadingCallback` /
  `OrderedLoadingCallback` belongs. It does not touch the `/forceload` set (mem: it stores its own tickets in the forced-chunks data,
  under the controller's id). No dependency is added.
- **Plan.**
  1. One controller per legacy mod id, registered the way the 1.20.1 shim already does it (`registerControllers`).
  2. `forceChunk` / `unforceChunk` call `controller.forceChunk(level, owner, x, z, add, ticking)`, with the owner a UUID or block
     position derived from the legacy ticket (entity tickets: the entity's UUID; others: a per-ticket UUID kept in the ticket's
     modData).
  3. The world-load callback rebuilds the legacy `Ticket` objects from the controller's state plus our ticket NBT (modData, type,
     player) and hands them to the mod's callback as today.
  4. Keep our `Store` only for the legacy modData NBT.
- **Classes removed.** The `mcc$setForced` path and the 1.12.2 region-ticket code; about 100 to 150 lines. The legacy API surface stays.
- **Risk.** The Alfheim fix (commit `b8393a141`) relies on forcing without vanilla's synchronous load. Before switching, check in the
  NeoForge 21.1 source that `TicketController.forceChunk` does not call `level.getChunk` synchronously (mem: it only adds a ticket; not
  checked). If it does load synchronously, call it from a deferred `server.execute`, as 1.12.2 does today. Worlds saved with the current
  scheme need a one-time migration: legacy-owned chunks found in our `Store` are released from `ForcedChunksSavedData` once and re-forced
  through the controller.
- **Verify.**
  - Regression suites with chunk-loading mods (BuildCraft quarry on 1.4.7/1.7.10, the `mc125` suite, Railcraft anchors if in a suite).
  - A server self-test scenario: force through a legacy ticket, restart, and check that the callback sees the ticket. Then
    `/forceload remove all` and check that the legacy chunk stays loaded.

## Replace later (spikes)

### Spike 1 (most promising): Sinytra Adapter as the engine of the 1.20.1 mixin repair

- **Why.** `Mixin1201` has the highest fix rate in the loader (65 commits, 25 fix-like), and `transform/mixin1201` reimplements the same
  repairs Adapter makes for Connector:
  - parameters added to a target (`HandlerResigner`, `ParamAlignment`; partly adapted from Retromod per their javadocs)
  - retargeted `@At` calls and reordered or retyped parameters through a wrapper (`TargetRemap`)
  - local-capture upgrades and injector validation (`InjectionRepair`)

  Adapter is MIT (web: GitHub API) and depends only on ASM (web: `build.gradle.kts`). It is maintained: last push 2026-10-28, branches
  `1.20.1`, `1.21.x`, `26.1.x`, `overhaul` (web: GitHub API), so it follows the host versions we want to follow. Its core module has
  `DynamicPatches` with a `LocalCaptureUpgradeTransformer`, `FieldAccessorTypeTransformer`, `DynamicAnonClassIndexPatch` and a
  `PipelineMethodTransformer` (web: `core/.../DynamicPatches.java` on `1.21.x`). Shading it, or storing it as plain entries in the
  loader, is fine for MIT.
- **Doubt.** Adapter fixes Fabric mixins against Forge-patched Minecraft of the same version. Its patch definitions come from diffing
  a clean jar against a patched one. Our problem crosses versions (1.20.1 to 1.21.1). Its dynamic patches may still apply because they
  work from the target as found, but the generated definitions will not. Bus factor: about one main author (Su5eD), 12 stars.
- **The spike must prove:**
  1. Adapter's core runs outside Connector, on our `HostIndex` (1.21.1 class index), without its `runtime`/`userdev` modules.
  2. Over the 1.20.1 regression suite and the corpus (`docs/wiki/Legacy-1.20.1-Corpus.md` jar set), the number of injectors applied
     equals or exceeds ours, with no new mixin apply errors. Use the "mixin injectors repaired/dropped" figures the 1.20.1 report
     already prints.
  3. Our table-driven `TargetRemap` (`mixin-targets.tsv`) can be expressed as Adapter `MethodPatch`es, or can stay as a thin pre-pass.

  If points 1 and 2 hold, `HandlerResigner`, `ParamAlignment` and most of `InjectionRepair` (about 1,000 lines) go. `Mixin1201`'s
  config rewriting (require off, refmap removal, SRG names) stays.

### Spike 2: DataFixerUpper for 1.20.1 item NBT in data files

- **Why.** The game already has the exact conversion: vanilla's item-stack componentization fix, data version 1.20.4 to 1.20.5 (mem).
  We maintain a second copy in `ItemComponents1201` + `Snbt1201` (759 lines), which drops and counts what it cannot convert
  (`nbt_dropped`, src javadoc of `DataConverter1201`). This is a vanilla facility we bypass. The reason is real: the loader runs before
  Minecraft classes exist.
- **The spike must prove:**
  1. The corpus count of `nbt_dropped` is high enough to matter. Read it from the 1.20.1 corpus report first: if it is near zero, stop
     here.
  2. The fixer can run on the result stacks of recipe and loot JSON at data-pack load, through `DataFixers.getDataFixer().update(
     References.ITEM_STACK, new Dynamic<>(JsonOps.INSTANCE or NbtOps, stack), 3465, current)`, called from a runtime pack-load hook
     instead of the loader. Translated jars are cached, so the cost must be paid once per reload, not per launch.
  3. The output is identical to ours on the keys we already handle.

  If all three hold, `ItemComponents1201` becomes a thin "collect stacks, call DFU" adapter and `Snbt1201` stays only for parsing the
  SNBT strings (vanilla's `TagParser` could take that too at run time).

### Spike 3 (low): mapping-io for the build-time mapping generators

- **Why.** Five hand-written parsers cover tiny v2 (twice), tsrg, ProGuard and MCP CSV, plus the joins. All of them run at build time
  (`genMappings125`, the 1.20.1 SRG table, the Beta table) and write our own TSV tables. mapping-io (FabricMC, Apache-2.0, mem) reads
  all of these formats and does the joins (`MappingTree`, `MappingNsCompleter`).
- **The spike must prove** that the generated tables (`notch-to-147.tsv`, the Beta table, the SRG to Mojang table) come out byte-for-byte
  identical, after which the parsers go (about 600 lines). Runtime readers of our TSV tables stay: they are tiny and fast. This changes
  nothing for players, which is why it ranks low. Do it only when one of these generators needs work anyway.

## Keep ours (one or two lines each)

- **GL fixed-function emulation, Tessellator, display lists, LWJGL 2 shim.** This is the most bug-prone code we have (535 commits / 183
  fix-like in `v1_7_10/client` alone), but no library emulates GL1 immediate mode on top of Minecraft's batched core-profile renderer
  together with Iris/Sodium.
  - Veil (LGPL-3.0) is a render framework for new code.
  - ImmediatelyFast has no API for this.
  - LWJGL3ify (GTNH) passes GL straight through to a compatibility context and shares only the Display/Keyboard/Mouse part (mem).

  Sodium is Polyform Shield (web: Modrinth), so we could not reuse its code even if it fitted.
- **GLSL translator.** glsl-transformer is AGPL-3.0 (web), and its README does not offer fixed-function built-in compatibility. Ours is
  819 lines, unit-tested, with one fix in its history.
- **Runtime packs.** `GeneratedPack` is a `PackResources` on NeoForge's `AddPackFindersEvent`, which is the native hook. Moonlight's dynamic
  packs (45 M downloads, licence "LGPL with additional dependency clause", web) would add a large library with its own reload lifecycle,
  and we would lose our bottom/top ordering rule (recipes at the bottom so data packs and KubeJS can override them).
- **Connected textures.** Continuity already draws them when installed. The 411-line fallback has had one commit and no fix, and making
  Continuity (LGPL-3.0, NeoForge 1.21.1, 82.9 M) required would buy little. Fusion is all-rights-reserved (web). Athena (MIT) uses a
  different format.
- **LegacyConfig.** The loader reads `legacyconnector.properties` before NeoForge configs exist (src: `LegacyModLocator`,
  `LibraryBridges`, `Mc125Jars`, `NativeSuccessorApis1122` read the file). A `ModConfigSpec` cannot serve the loader. The legacy
  `Configuration`/`GuiConfig` classes are API surface.
- **Remapper, linker, synth.** They are built on ASM already. tiny-remapper and AutoRenamingTool rename whole jars by a mapping table. Our
  remap is interleaved with shim linking, collision renames (`name$mod`), relocations and synthesized classes, which they do not know.
- **Language adapters.** Scala 2.11 binaries cannot run on Scalable Cat's Force's 2.13. Forgelin-era mods shade their own Kotlin, and the
  remaining work (`KotlinMetadataRelocator`) is relocation, not a runtime.
- **JDK compatibility (`compat/jdk`).** These are specific to legacy call sites. Jakarta XML Bind would replace only `DatatypeConverter`
  (one small class). No maintained "module opens / final field" helper is safer than our own uses of `IMPL_LOOKUP`.
- **LZMA decoder.** It is small, finished and has never broken. xz-java would have to be shaded for about 200 lines.
- **Village pieces and structures.** These are code-built legacy components. Lithostitched and YUNG's API work on templates and data-pack
  structures.
- **Runtime dimensions.** These are 295 lines. Infiniverse (MIT, about 30 K downloads on Modrinth, 233 K on CurseForge per cfwidget, one
  author) is noted in the table as a later option if runtime-dimension bugs appear.
- **Translation cache, fake players, networking, capabilities, sound, flattening, OBJ.** They are already on native NeoForge or vanilla
  facilities, or on game libraries (table rows 13 to 19, 23).
- **Vanilla mixins.** MixinExtras is already in use. A separate pass could look for feature mixins that a NeoForge event now covers (for
  example the FOV hook against `ComputeFovModifierEvent`). The 65-plus coremod replay hooks (`*HookMixin`, `docs/wiki/Mixin-Audit.md`) must
  sit at exact call sites and cannot become events. Most of the churn in `mixin/` comes from that inherent work, not from reinventing an
  event.

## Places where we bypass a facility we already have

1. 1.7.10 / 1.12.2 chunk tickets bypass NeoForge's `TicketController`, which the 1.20.1 shim already uses (R2).
2. Ten or so regex TOML readers bypass night-config, which is on the classpath (R1).
3. 1.20.1 item NBT conversion duplicates the game's DFU fix (spike 2; the loader-time constraint explains it).
4. Our own fake player map sits on top of NeoForge `FakePlayer`, beside NeoForge's own `FakePlayerFactory` cache. This is justified by the
   `Placed` subclass (src `core/LegacyFakePlayers.java:46`), so it was not counted as a finding.

## How the sweep was done, and what could not be checked

- **Read.** `CLAUDE.md`, the first survey, `docs/wiki/Architecture.md`, `Library-Candidates.md`, `Mixin-Audit.md`, and grep passes over
  `Rendering.md`, `World-Generation.md` and `Mod-Dimensions.md`. `build.gradle:241-335` and `loader/build.gradle:1-110` (dependencies).
- **Measured.** Line counts per package with `git ls-files | xargs wc -l`. Commit counts per path with `git log --oneline -- <path>`, and
  fix-like subjects with a grep.
- **Dependencies.** Runtime dependencies were taken from the NeoForge 21.1.258 `.module` and the `minecraft-dependencies-1.21.1.module`
  in `~/.gradle/caches`.
- **Web.** Modrinth `/v2/projects` (two batches, 55 slugs) and `/v2/search`, with a generic User-Agent. The GitHub pages and API for
  `Sinytra/Adapter`, `IrisShaders/glsl-transformer` and `neoforged/AutoRenamingTool`, and `api.cfwidget.com` for Infiniverse. CurseForge's
  own API was not called, and no jar was downloaded.
- **Not checked:**
  - night-config's licence and its module visibility from the loader's layer (R1 says how to check)
  - whether NeoForge 21.1's `TicketController.forceChunk` loads synchronously (R2 gate)
  - mapping-io's licence and API (mem)
  - Adapter's ability to run outside Connector, and its patch API on the `1.21.x` branch beyond `DynamicPatches` (spike 1)
  - the vanilla data version numbers for the item-stack fix (mem)
  - Infiniverse's exact 1.21.1 build (the cfwidget file list shows 1.21.3, 21.9, 21.11 and 26.1 names)
  - `nbt_dropped` counts in the corpus
  - glsl-transformer's last release date (the GitHub page showed none)
- **Churn counts.** Commits on a directory count direct files only where noted ("v1_7_10/client" is the files directly in that folder).
  Fix-like counts are a subject grep, not an issue audit.
- **Nothing in this file was run in a game or a server.**
