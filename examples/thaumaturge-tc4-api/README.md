# Thaumcraft 4 addon API for Thaumaturge

This optional NeoForge mod answers the Thaumcraft 4.2.3.5 public API (`thaumcraft.api`) that translated Forge 1.7.10 addons call with the native Thaumaturge (the Thaumcraft 6 port for NeoForge 1.21.1), the way `examples/thaumaturge-tc6-api` does for 1.12.2 addons. It is a standalone build (the root Gradle build does not include it). Its jar holds only its own code: no Thaumcraft class is committed or packaged.

## Install

1. Put this jar, Thaumaturge (with Curios and Lithostitched) and Legacy Connector in `mods/`.
2. Put your own Thaumcraft 4.2.3.5 jar in `mods/1.7.10/api/`. It is translated at launch and never loaded as a mod; the classes listed in `META-INF/legacyconnector/legacy-classes.txt` (`thaumcraft/api/**`) are added to this provider (loader `LegacyApiDonors`).
3. Put the Thaumcraft 4 addons in `mods/1.7.10/`.

| Pack contents | What happens |
|---|---|
| Thaumaturge + this provider + Thaumcraft 4 in `mods/1.7.10/api/` | Addons use the API through Thaumaturge (below). Thaumcraft 4's own content does not exist. |
| Thaumcraft 4 in `mods/1.7.10/` (no Thaumaturge) | Today's hosted mode: the real Thaumcraft 4 runs unchanged. |
| Thaumaturge and the real Thaumcraft 4 in `mods/1.7.10/` | The provider stands down (`legacyconnector-legacy-api-for`): two Thaumcrafts run side by side, each with its own content. Use `bridges.thaumcraft1710.enabled=false` or remove one for a single Thaumcraft. |

`bridges.thaumcraft1710.enabled=false` switches the bridge off.

## Build

```sh
./gradlew apiJar bundleJar    # at the repository root: gives build/libs/*-runtime-only.jar
./gradlew -p examples/thaumaturge-tc4-api build \
  -PtranslatedTc4=/path/to/Thaumcraft-1.7.10-4.2.3.5.jar.translated.jar \
  -PlegacyRuntime=/path/to/build/libs/legacyconnector-...-runtime-only.jar \
  -PthaumaturgeJar=/path/to/thaumaturge-1.21.1-NeoForge-1.1.1.jar
```

The translated Thaumcraft jar comes from `./gradlew checkLegacyMod -PkeepDir=<dir> -PlegacyJar=<Thaumcraft jar>`. All three jars are compile-only.

## What maps

| Thaumcraft 4 API | Thaumaturge |
|---|---|
| `getObjectAspects`, `generateTags` | the item aspect index; aspects keep their tag (`Tc4Aspects` in the main build maps TC4 tags to native ones; the fifteen compounds Thaumaturge dropped are split into native components) |
| `registerObjectTag` of addon items | `data/thaumaturge/data_maps/item/base_aspects.json` (data pack) |
| `addArcaneCraftingRecipe`, `addShapelessArcaneCraftingRecipe` | `thaumaturge:arcane_workbench_shaped` / `_shapeless` recipes (vis = sum of the primal costs, no crystals, no research gate) |
| `addCrucibleRecipe` | `thaumaturge:crucible` recipes |
| `addInfusionCraftingRecipe` | `thaumaturge:infusion` recipes (instability kept) |
| `addWarpToPlayer`, `addStickyWarpToPlayer` | `WarpHelper.addWarp` (normal, temporary, permanent) |
| `isResearchComplete` | native completion when the key resolves (`Tc4ResearchKeys`); research an addon registered itself counts as known |
| `consumeVisFromWand`, `consumeVisFromWandCrafting`, `consumeVisFromInventory` | vis stored in Thaumaturge wands (`WandAccess`), taken from the first wand that holds the whole cost |
| `hasDiscoveredAspect`, `getDiscoveredAspects` | every aspect counts as discovered |
| tiles implementing `IEssentiaTransport` | `EssentiaCapabilities.TRANSPORT` capability (`Tc4Addon`) |

Not mapped, answering with a safe default and listed once in the log (`Thaumcraft 4 bridge: ...` line at load complete): `generateVisEffect`, `getStackInRowAndColumn`, `registerEntityTag`, `addInfusionEnchantmentRecipe`, infusion recipes with an NBT output, `ResearchItem` entries (kept in the API's own lists), addon aspects that Thaumaturge does not have, recipes whose items belong to Thaumcraft 4 itself, wand caps, rods and foci of addons.

Thaumcraft 4's internal classes (`thaumcraft.common.*`, `thaumcraft.client.*`, `thaumcraft.codechicken.*`) also come from your jar (`legacy-classes.txt`) and load as code only: Thaumcraft's own mod class never runs, so none of its content, world generation or book exists. What that leaves empty is filled at start (`Tc4Internals`, `Tc4Roles`, `Tc4Research`): `Thaumcraft.proxy` is Thaumcraft's own common proxy object; the item and block fields of `ConfigItems` / `ConfigBlocks` are unregistered inert stand-in objects (the original class of that name where it builds without arguments, in whichever `thaumcraft.common` package it lives), so an add-on can build stacks, compare them and cast them; `thaumcraft4-roles.tsv` maps 49 of them (per damage value) onto Thaumaturge's items (`LegacyItems.legacyItemOf` / `setBlockItem`), the ones whose class add-ons cast (`itemResource`, `itemEssence`, ...) keep it and their recipe inputs are translated through the same table; the six research categories exist and the 199 research keys of Thaumcraft 4 answer with an empty `ResearchItem`; enchantments (`Config.enchHaste`...) and wand caps/rods are built with approximate numbers. Not done: foci, wand rods and caps of add-ons, golem parts, wisp essence, crystal blocks and tube meta values that Thaumaturge has no item for (recipes using them are skipped and listed in the log by field name), infusion enchantment recipes (Thaumaturge has no infusion enchantments), `ItemWandCasting` and the research manager as working code (they run Thaumcraft's original, which knows nothing of Thaumaturge), and anything that needs Thaumcraft's aura nodes, golems or foci. Server-tested only (headless server, no client): Automagy, Forbidden Magic, Thaumic Exploration, Thaumic Horizons, Thaumic Tinkerer and Thaumic Energistics (with Applied Energistics 2) load and reach postInit with the bridge; add-on recipes: arcane 155/23, infusion 107/31, crucible 96/0 (written/skipped). Nothing was checked in a client.
