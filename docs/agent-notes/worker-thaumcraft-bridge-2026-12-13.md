# Thaumcraft 4 bridge to Thaumaturge: inventory and blockers (worker, 2026-12-13)

Status: first bridge version implemented (second half of this note). The blocker below was lifted by the lead (Thaumaturge 1.1.1 jar from CurseForge, file 9815157).

## Blocker

- Thaumaturge (NeoForge 1.21.1) is not on Modrinth; CurseForge sits behind Cloudflare (no public file URL). The source is public:
  `github.com/Darkona/Thaumaturge` branch `1.21.1` (fork of leclowndu93150's; mod 1.0.0, NeoForge 21.1.235, about 2100 Java files).
  I downloaded the source zip to `test-mods-issues/thaumaturge/src/` (gitignored area) but the permission system refused running its Gradle
  wrapper (untrusted build script) and probing CurseForge's API. Needed: a built `thaumaturge-*.jar` path from the lead/maintainer
  (or approval to compile the downloaded source with the repo's own toolchain). Without it nothing in `examples/thaumaturge-tc4-api` can be
  compiled or run (the existing example was never compiled either).
- Test jars already on disk (`test-mods-audit/1.7.10`): Thaumcraft 4.2.3.4/4.2.3.5, Automagy 0.26.2/0.28.2, Forbidden Magic 0.575, Thaumic
  Exploration 1.1-53, Thaumic Horizons 1.8.29, Thaumic Tinkerer 2.5 (162/164/508/512), Thaumic Energistics 1.0.0.5/1.1.3.0, Witchery 0.24.1.
  Not found locally: Witching Gadgets, Gadomancy (the NeoForge port exists), Tainted Magic, Thaumic Bases, Electro-Magic Tools.

## Measurement (constant-pool scan of 7 addons, references to `thaumcraft/*`)

| Addon | thaumcraft refs | of which `thaumcraft.api` |
|---|---|---|
| Automagy 0.28.2 | 580 | 200 |
| Thaumic Horizons 1.8.29 | 623 | 222 |
| Thaumic Tinkerer 2.5-512 | 424 | 174 |
| Thaumic Exploration 1.1-53 | 359 | 161 |
| Thaumic Energistics 1.1.3.0 | 283 | 138 |
| Forbidden Magic 0.575 | 257 | 160 |
| Witchery 0.24.1 | 55 | 55 |

Key finding: 6 of 7 addons use Thaumcraft's INTERNAL classes, not just `thaumcraft.api`. Classes used by 6/6 (excluding Witchery):
`Config`, `Thaumcraft` (`Thaumcraft.proxy`), `ConfigItems` (`itemResource`, `itemShard`, `itemZombieBrain`, `itemWispEssence`, `itemInkwell`),
`ConfigBlocks` (`blockMagicalLog`, `blockCosmeticSolid`, `blockCosmeticOpaque`, `blockTable`, `blockJar`, `blockFluxGoo`, `blockFluxGas`, `blockTaint`),
`ItemWandCasting` (`getVis`, `getMaxVis`, `setRod`, `setCap`, `getFocusItem`, `isStaff`, `consumeAllVis`, `getConsumptionModifier`), `CommonProxy`
(`playerKnowledge`, `getPlayerKnowledge`, `sparkle`, `burst`, `blockRunes`). 5/6: `EntityGolemBase`, `ParticleEngine`, `UtilsFX` (`drawTag`,
`bindTexture`), `PlayerKnowledge`. 4/6: `ThaumcraftCraftingManager`, `ItemJarFilled`, `TilePedestal`, `TileJarFillable`, `BlockRenderer`,
`ResearchManager`, `ScanManager`, `Utils`, `ItemWispEssence`.
`thaumcraft.api` hot list (addon count): `ResearchPage.<init>` 54 call sites, `ResearchItem` ctor/`setParents`/`setRound`/`setSecondary`/`registerResearchItem`
(5-6 addons), `ThaumcraftApi.registerObjectTag` 7, `addCrucibleRecipe` 6, `addInfusionCraftingRecipe` 6, `addArcaneCraftingRecipe` 6,
`addShapelessArcaneCraftingRecipe` 5, `ResearchCategories.registerCategory` 6, the primal and compound `Aspect` constants (all 7), `IEssentiaTransport`
(`takeEssentia`, `canOutputTo`, `getMinimumSuction` 5-6 addons), `AspectList` NBT and arithmetic.

Consequence for the design (owner: the user's TC4 jar may be installed as API): reimplementing the internal classes is not realistic. The mechanism
already exists: a provider lists classes in `META-INF/legacyconnector/legacy-classes.txt` and the loader takes them from the user's own jar in
`mods/<version>/api/` (`LegacyApiDonors`; the version folder list already contains `1.7.10`). Plan, not implemented:

1. Rework `thaumaturge-tc4-api` to ship no TC4 classes at build time (today `build.gradle` copies `thaumcraft/api/**` from the jar into the provider jar,
   which is a redistribution problem) and list `thaumcraft/api/**` plus the internal classes above in `legacy-classes.txt`.
2. Library mode for the internals: `ConfigItems`/`ConfigBlocks` fields resolved to the Thaumaturge item/block of the same role (table), TC4 originals
   kept hidden where Thaumaturge has no equivalent; no TC4 world generation, nodes or research book.
3. API mapping in `NativeMethods1710`: recipes to Thaumaturge's crafting/crucible/infusion recipe types, aspect table (TC4 compound aspects to
   Thaumaturge), research entries to the book, `IEssentiaTransport` to Thaumaturge essentia, wand vis to the aura/casting equivalent.
4. Modes for `bridges.thaumcraft1710` (only Thaumaturge, only TC4 = hosted today and unchanged, both = library mode).
Everything unmapped must return a safe value and be listed once in the report.

## Parity table (TC6 bridge, TC4 before, TC4 after)

| Area | TC6 bridge | TC4 before | TC4 after |
|---|---|---|---|
| API classes | from the user's TC6 jar via `legacy-classes.txt` | copied into the provider jar at build time | from the user's jar via `legacy-classes.txt` (`thaumcraft/api/**`) |
| Object aspects of items (`getObjectAspects`) | Thaumaturge index | same | same; `registerObjectTag` of add-on items also written to `base_aspects` data map |
| Entity tags (`registerEntityTag`) | none | none | none (unmapped) |
| Custom add-on aspects | none | none | none; TC4 compounds missing natively split into components (`Tc4Aspects`, 15 aspects) |
| Arcane / crucible / infusion recipes | via TC6 jar data | none | data pack recipes of Thaumaturge's own types (items without a modern form skipped); no research gate; infusion enchantment and NBT-output infusion unmapped |
| Research (`ResearchItem`, categories) | keys to native entries | keys via `Tc4ResearchKeys` | same; add-on research counts as known; no book entries |
| Wand vis | aura helpers | logged, returns false | drawn from Thaumaturge wands (`WandAccess`) |
| Wand caps/rods/foci of add-ons | none | none | none |
| Essentia transport | n/a | none | `IEssentiaTransport` tiles as `EssentiaCapabilities.TRANSPORT` |
| Warp | `WarpHelper` | `WarpHelper` | same |
| Discovered aspects | n/a | false/empty | always true / all aspects |
| Internal classes (`ConfigItems`, `ItemWandCasting`, ...) | listed donors + holders | none | none (needs item/block alias design, see below) |
| Golems, nodes, IRepairable/IRunicArmor/IGoggles/... | partly | none | none: these are plain interfaces the add-on implements; Thaumaturge has its own (`IVisDiscountGear`, `IWarpingGear`, `GogglesAccess`) but no adapter was written |

## Not done (why)

- Aliasing `ConfigItems`/`ConfigBlocks` fields onto Thaumaturge items: a TC4 `itemResource` is one item with metadata values; the 1.7.10 shim has no alias from one legacy item with metadata to many modern items (only `Item.mcc$vanilla`, one item). Needs a core feature (per-metadata alias table on the legacy item), then a table `itemResource meta -> thaumaturge item`.
- Running the donor-listed TC4 internals (`thaumcraft/common/**`): they need TC4's own preInit (`Config.initItems`), which would register a second Thaumcraft.
- Research entries of add-ons in Thaumaturge's book (its research registry is data driven but entries need stages, requirements, icons; a generator is a project of its own).

## Addon acceptance (headless server, Thaumaturge 1.1.1 + Curios 9.5.1 + Lithostitched + provider + your Thaumcraft 4.2.3.5 in mods/1.7.10/api/)

Two defects found and fixed on the way (loader, commit "provider donors of 1.7.10 and older versions become a game library"):
1. Donated classes merged into the native provider's jar were not seen by the legacy add-ons; the add-ons also had been translated while `thaumcraft.api.*` existed nowhere, so `AbsentDependencyStubber` replaced the first reference by `throw new NoClassDefFoundError`. Donors of versions other than 1.12.2 are now translated first, loaded as a game library (`apilib-<id>-*.jar`) and counted as the provider's classes (`ModernLibraries.withJar`) when the add-ons are translated.
2. `MissingLegacyApi` warned about "missing" API classes that a donor supplies.

| Addon | thaumcraft refs (api / all) | Result |
|---|---|---|
| Witchery 0.24.1 | 55 / 55 | links and loads (api only); no bridge recipes (it registers none through the API at load) |
| Automagy 0.28.2 | 200 / 580 | API resolves now; preInit fails at `thaumcraft.common.config.Config` / `ItemHandMirror` (internal) |
| Forbidden Magic 0.575 | 160 / 257 | same: `ConfigItems.itemResource` is null (internal) |
| Thaumic Exploration 1.1-53 | 161 / 359 | preInit fails at `thaumcraft.common.blocks.JarStepSound` (internal) |
| Thaumic Horizons, Thaumic Tinkerer, Thaumic Energistics | 222, 174, 138 / 623, 424, 283 | not run (same internals) |

So in library mode only add-ons that stay on `thaumcraft.api` work today. Add-ons that touch `thaumcraft.common.*` need the internals bridge (item/block aliasing of `ConfigItems`/`ConfigBlocks`, `ItemWandCasting`), listed under "Not done". Not tested in a client.


## Round 2: internals from the donor jar (same setup, Automagy + Forbidden Magic + Thaumic Exploration)

Donor list now `thaumcraft/api/**`, `common/**`, `client/**`, `codechicken/**` (936 classes as a game library). `Tc4Internals` fills `Thaumcraft.proxy`, 111 of 135 `ConfigItems` fields and all 45 `ConfigBlocks` fields with unregistered stand-ins, and builds wand caps/rods (approximate numbers).

| Addon | before round 2 | after round 2 |
|---|---|---|
| Forbidden Magic 0.575 | fails in preInit (`ConfigItems`/`ConfigBlocks` null) | loads through postInit |
| Automagy 0.28.2 | fails in preInit | construct, preInit; fails in init: `ModRecipes.addShapelessArcaneCraftingRecipe` with a stack of a stand-in block (no item, `ItemStack.getItem()` null) |
| Thaumic Exploration 1.1-53 | fails in preInit | construct, preInit, init (its `load` is skipped on a dedicated server by the loader's client-only guard, so its amber rods are never made); fails in postInit on `WandRod.rods.get("AMBER_staff")` |
| Thaumic Horizons, Tinkerer, Energistics | not run | not run |

Bridge result of that run (written/skipped): arcane 9/34, crucible 4/12, infusion 1/13, infusion enchantment 0/8 (not mapped), item aspects 35/19; 30 add-on research entries known. Skipped ones use items that exist only as Thaumcraft stand-ins.

Open: (1) role table stand-in -> Thaumaturge item/block (needs per-metadata aliasing: `ConfigBlocks.blockCosmeticSolid` meta 6 = Thaumaturge `stone_arcane`); (2) TE `load` guard; (3) Thaumic Horizons, Tinkerer, Energistics not run; (4) link check of the donor classes (`checkLegacyMod`) not done separately. Nothing tested in a client.


## Round 3: guard fix, role table, research tree (server run, no client)

Core: `ClientOnlyMethodGuard` no longer drops an FML lifecycle handler (a `void` method taking an `FML*Event`) whole: the guard goes before each client use, so the common work before it runs on a dedicated server. `RenderingRegistry.getNextAvailableRenderId` counts as no client use (the real server's FML had it; Thaumic Exploration's `load` calls it eight times in the middle of its init). Corpus measurement (`GUARD_CORPUS=<dir> ./gradlew :loader:test --tests '*ClientOnlyMethodGuardTest*' -i`, `test-mods-audit/1.7.10`, 828 jars): 63 jars had 77 lifecycle handlers that the old guard turned into an early return. `ItemBridge.aliasBlockItem(block, item)` makes a stand-in block's item a given (per-metadata, `wrapModernSubtypes`) wrapper.

Provider: `thaumcraft4-roles.tsv` (ConfigItems/ConfigBlocks field, meta = Thaumaturge id; 16 fields, 88 metas, 3 ids Thaumaturge lacks); fields typed `Item` get TC4's own class (`itemWandCasting` is `ItemWandCasting`); fields whose class implements a Thaumcraft interface keep their class (itemResource, itemEssence, itemBaubleBlanks, itemInkwell: add-ons cast them), `blockJar` keeps TC4's `ItemJarNode`; `Config.enchHaste/enchRepair` are built; `Tc4Research` registers the six TC4 categories and answers lookups of the 199 TC4 research keys (`thaumcraft4-research-keys.txt`) with placeholder entries.

Run (Thaumaturge 1.1.1 + Curios + Lithostitched + provider + TC4 jar as api library; six add-ons plus AE2 rv3 beta 6 and Baubles; Thaumic Tinkerer 512 contains its KAMI classes, no separate jar):

| Addon | phase reached |
|---|---|
| Forbidden Magic 0.575 | postInit (done) |
| Thaumic Exploration 1.1-53 | postInit (done; the guard fix made its `load` run) |
| Thaumic Horizons 1.8.29 | postInit (done) |
| Thaumic Tinkerer 2.5-512 | postInit (done; needed `Config.enchHaste`) |
| Thaumic Energistics 1.1.3.0 | postInit (done; its log line about "ThE-core" is its own wording) |
| Automagy 0.28.2 | postInit fails: `(ItemJarNode) stack.getItem()` of `new ItemStack(ConfigBlocks.blockJar, ...)` still gets the generic item although `blockJar` is aliased to `ItemJarNode` (the stack constructor for a block does not read `BLOCK_ITEMS`); open |

Bridge: arcane 103/75, crucible 91/5, infusion 57/81, infusion enchantment 0/13 (not mapped), item aspects 274/34: 251 of 425 recipes written (skipped 41%, above the 10% target). The skipped ones use stacks of fields the table lacks, OreDict entries nothing registered, or TC4 items that only exist as stand-ins. A world loaded and the server ran to its autostop; not tested in a client; mods.json entries not written.
