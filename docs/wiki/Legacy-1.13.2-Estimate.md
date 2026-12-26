# Estimate: legacy 1.13.2 Forge mods on NeoForge 1.21.1

Measured 2026-12-22 (worker n1132), offline: no game, no server, no downloaded jar executed. Replaces the research note of 2026-12-21; its counts are kept where they still hold.
Status of the stage itself: [Legacy-1.13.2](Legacy-1.13.2.md). Back to [Home](Home.md), [Version roadmap](Version-Roadmap.md).

## Verdict

- **The route holds.** 1.13.2 is one more source version in the in-place pipeline: 1.13.2 -> 1.14.4 -> 1.15.2 -> ... -> 1.21.1. Of the 4,909 Minecraft member ids the corpus uses, 4,216 (86 %)
  still exist in 1.14.4. The other candidate host, the 1.12.2 shim, has 3,497 of them (71 %) and would also need its numeric block states and metadata undone, which 1.13 had already removed.
- **No official names are needed.** The names are joined through 1.14.4 at build time: 3,611 of 4,027 classes and 84 % of the member ids get Mojang's 1.14.4 name.
- **The work left is small per mod, wide in total.** After the names, 22 of 110 jars have no gap at all; the median jar with gaps has about 10. 1,026 distinct gaps in all;
  the 100 most used ones free 38 jars, the 400 most used 58, and three big mods hold most of the tail (Futurepack 443, SecurityCraft 160, Biomes O' Plenty 120).
  These are counts of the static scan against 1.14.4; the link report against 1.21.1, which also sees what the later stages lack, has 19 jars linking with names only and 34 with the first tables
  ([status](Legacy-1.13.2.md)).
- **The value is low.** 79 of the 110 real mods on Modrinth have a native 1.21.1 build, and 13 more load in another version by our own results: at most 18 mods are left that 1.13.2 support
  could add (next section). That is a question of priority for the owner, not of feasibility.

## 1. The corpus, and what it is worth

`tools/compat/fetch_probe_mods.py 1.13.2 test-mods-1132 --limit 500`: 299 jars for 475 projects Modrinth lists as Forge 1.13.2. Most are not 1.13.2 mods:

| Jars | What they are |
|---|---|
| 160 | multi-loader wrappers (`fabric.mod.json` beside `mods.toml`): data packs packaged as mods |
| 29 | no `mods.toml` (11), fewer than three classes (16), or classes for several game versions (2) |
| **110** | **real Forge 1.13.2 code** (`mods.toml`, Java 8 classes), 110 projects |

Other versions of those 110 projects (Modrinth's version lists, as the authors tagged them; read 2026-12-22):

| Has a Forge or NeoForge file for | Projects of 110 |
|---|---|
| 1.21.1 NeoForge (native, no layer needed) | 79 |
| 1.12.2 | 93 |
| 1.14.4 / 1.15.2 / 1.16.5 / 1.20.1 | 102 / 104 / 101 / 91 |
| no native 1.21.1 build | 31; 30 of them have a 1.12.2 or a later Forge build |
| nothing but 1.13.2 | 1 (`modernmixins`, a mixin loader the layer would skip) |

**Which of them would remain useful**, by our own results instead of the version tags (`docs/data/mods.json` and `probe.json`, with the newer copies on `site-data`, 2026-12-22; matched by
mod name and id):

| The 110 | Mods |
|---|---|
| native 1.21.1 build (by tag) | 79 |
| no native build, rated "loads" or better in a version the layer hosts | 13 (`calcmod`, `game-stages`, `hwyla`, `additional-banners`, `e4mc-retro`, `colytra`, `realistic-horse-genetics`, `extra-player-render`, `legendary-item`, `cursormod`, `better-sprinting`, `options-enforcer`, `trash-slot`) |
| no native build, every result we have fails | 1 (`scaling-health`: 1.12.2 and 1.17.1) |
| no native build, no result for 1.12.2 or for 1.14.4 and later | 17 (`nekos-enchanted-books`, `light-overlay`, `morevanillaarmor`, `creeper-confetti`, `beacons-for-all`, `the-rings-of-power`, `stuff-a-sock-in-it`, `anti-chest-esp`, `dirt-tools-and-armor`, `futurepack`, `horse-debug-info`, `dontusecommand`, `taterlib`, `act`, `bouncing-balls`, `modernmixins`, `subpocket`) |

So **at most 18 of 110** would gain from this version, and probably fewer: 8 of the 17 have results in other lanes (1.7.10, 1.8.9 to 1.11.2; `act` fails there), and an unprobed 1.12.2 or 1.16.5 build
may simply load. "Loads" is an offline link result, not a test in a game, and there are no 1.14.4 results yet, so a 1.14.4 build that works could lower the number further. Probing the other builds of
the 17 costs less than any further table here.

Among the 31 without a native build: Hwyla (bridged to Jade), Game Stages, Scaling Health, Additional Banners, TrashSlot, Better Sprinting, Futurepack, Realistic Horse Genetics,
Colytra, LightOverlay. Whether a mod's other version offers the same content was not compared. **Bias:** Modrinth holds projects that were kept alive. CurseForge lists about 1,490 Forge projects
for the 1.13 family (2026-12-21); mods that died at 1.13.2 are there, and how many is not known. Rift mods (25 on Modrinth) use another loader and are out of scope.

## 2. Names without official mappings

Sources, all read at build time and never committed: MCPConfig `1.13.2-20190213.203750` (SHA-256 `6cce7b12...27df8d`, modified zlib licence: derivative works allowed under another name, credit
appreciated), MCPConfig `1.14.4-20201018.162339` and Mojang's 1.14.4 `client.txt` (both already inputs of the 1.14.4 stage; Mojang's terms allow use for development, not redistribution of
the complete file). Mojang publishes no mappings for 1.13.2.

A member whose SRG id 1.14.4 kept takes that member's Mojang name. Classes are paired by evidence, strongest first (`tools/compat/join_1132.py`):

| Evidence | Classes |
|---|---|
| most of the class's member ids sit in one 1.14.4 class | 2,507 |
| same MCP name (asked after the ids: 1.13's `potion.Potion` is 1.14's `potion.Effect`) | 588 |
| the 1.14 naming style of the 1.13 name (`EntityCow` -> `CowEntity`), one candidate | 216 |
| reviewed by hand (`forward/1.13.2/class-pairs-hand.tsv`) | 212 |
| place in the descriptors of methods both versions have (`EnumHand` -> `Hand`) | 62 |
| same enum constants, inner class of a pair, two classes merged into one | 27 |
| **not paired** | **416** (32 of them used by corpus jars) |

Members: 22,495 of 26,661 ids are kept. 131 more have the same plain name in the `blaze3d` classes (`GlStateManager`), and about 180 are renames with the same meaning and descriptor
(`forward/1.13.2/member-names-hand.tsv`, each checked against both client jars). An id without a counterpart keeps its `func_`/`field_` name, and the stage's tables are keyed by it.
In 3 jars a renamed method meets one of the mod's own names (`Screen.init()`): the mod's own method has to move out of the way.

## 3. What 1.14 changed for these mods

`tools/compat/delta_1132.py test-mods-1132 --work <dir>` (names applied, against the 1.14.4 client and Forge 28.2.26):

| Kind | Symbols | Jars |
|---|---|---|
| member gone or reshaped | 602 | 80 |
| Forge class or member gone | 67 | 59 |
| constructor gone | 98 | 58 |
| override of a method that is gone or has another descriptor | 177 | 43 |
| other parameters / other return type | 29 / 13 | 39 / 9 |
| class without a counterpart | 32 | 32 |
| a renamed method meets the mod's own (now moved aside) | 8 | 3 |

| Area | Symbols | Jars | What it is |
|---|---|---|---|
| Forge 25 to 28 | 74 | 60 | `fml.common.gameevent.TickEvent` and `PlayerEvent` moved (41 and 20 jars), `enqueueWork` answers another future (23), `ExtensionPoint.GUIFACTORY` and `FMLPlayMessages.OpenContainer` (9), the old `Fluid`, `FluidTank` and boolean `doFill` (6), `VillagerRegistry` (2) |
| GUI | 101 | 43 | `GuiButton` with an id and an overridden `onClick` became `Button` with a press handler (25), `EditBox` constructor (17), `drawScreen`, `mouseScrolled(D)`, scrolling lists |
| World access | 119 | 38 | ray trace results split into block and entity hits (14), entity lists, game rules by name (11), world event listeners (3), chunk and light access |
| Entities | 243 | 48 | `motionX/Y/Z` fields became a vector (19), `setSize` became `EntitySize` in the type, `EntityType.Builder.create(Class, ...)` (13), attribute operations as an enum (13) |
| Blocks and items | 124 | 29 | drops in code (`getItemDropped`, `quantityDropped`) became loot tables, `getShape` without a context (14), `onBlockActivated` with three floats (12), `BlockFaceShape` (11), `ItemFood` (6) |
| Containers | 38 | 27 | no container types: `IInteractionObject` with a string id (11), `IInventory` fields (11), block entity type builder without blocks (18) |
| GL, models, renderers | 130 | 42 | mostly renames, then the shapes the 1.14.4 stage already draws |
| Recipes, loot | 42 | 19 | `RecipeSerializers` (9), loot functions and conditions as classes with other constructors |
| World generation, biomes | 105 | 7 | features, placements, carvers, chunk generators: few mods, the largest rewrites |
| Villages | 13 | 3 | `Village`, `VillageCollection` and the career registry have no counterpart (points of interest are another model) |

Blocks are registered, tagged and named as in 1.14: 1.13 did the flattening, and has `mods.toml`, `RegistryEvent.Register`, tags and data packs.

## 4. Size and risks

| Part | Work |
|---|---|
| Names, recognition, toggle, probe, first tables | the groundwork, see [Legacy-1.13.2](Legacy-1.13.2.md) |
| GUI, Forge events, ray traces, motion, drops | the 200 most used gaps: about half of the corpus links |
| Containers, food, entity types, fluids | stand-ins, each used by 6 to 18 jars |
| World generation, villages, chunk internals | open-ended, for under ten mods: last, or not at all |

**Shared with 1.14.4:** practically none of the 100 most used gaps occur in 1.14.4 jars (420 jars scanned): they are what changed between the two versions. Only
`Registry.iterator()` (rank 153; 3 jars here, 2 there) belongs in the 1.14.4 stage. Shared are two defects of the name step found on the way (a mod's own method that meets a renamed game method; field
renames of the 1.15.2 stage skipped for older jars), both fixed for all versions that use it.

Risks: every 1.13.2 jar passes seven stages, so a defect of a neighbour shows here too; a wrong class pair would misname silently (the pairs are tested by known examples, and the hand rows by
shape); 1.13 drops in code need a runtime answer where 1.14 reads a loot table; recognition must not take 1.12.2 or 1.14.4 jars (section "Recognition" of the status page).

**What cannot work:** mods that replace or reach into the 1.13 chunk generation tasks and light engine, the village collection model, `ThreadedFileIOBase` and the Anvil loader; coremods written
against 1.13 method bodies; Rift mods.

Sources: MCPConfig and Forge from `maven.minecraftforge.net` (Forge 1.13.2-25.0.223, 1.14.4-28.2.26), Mojang's version manifest, the Modrinth API.
