# Legacy 1.13.2 (Forge 25), alpha, started 2026-12-22

A SOURCE version on the in-place Forge pipeline, the stage in front of [1.14.4](Legacy-1.14.4.md): 1.13.2 -> 1.14.4 -> 1.15.2 -> ... -> 1.21.1.
Measurements, value and what is left: [Legacy-1.13.2-Estimate](Legacy-1.13.2-Estimate.md). Back to [Home](Home.md).

**Early alpha, not a verified mod set.** The survey below was offline (unit tests and link reports). Later client observations covered a machine with a game block entity and a block outline in first and third person; see [the worker's run notes](../agent-notes/worker-nfork-2026-12-22.md). These observations do not establish dedicated-server compatibility or a representative gameplay pass.

## Recognition

- `LegacyVersion.V1_13_2`, `Mc1132Jars` (asked before `Mc1144Jars`; toggle `versions.minecraft1132`, system property `legacyconnector.mc1132`; folder `mods/1.13.2/`).
- Not 1.13.2: Forge 26 or later, a `minecraft` range without a 1.13 version, or classes with names only 1.14 and later have.
- 1.13.2: a range that names 1.13 and nothing newer; otherwise class names 1.14 dropped (100 of the 110 real jars carry one), or the folder. `[25,)` alone decides nothing.
- 1.12.2 jars never reach the question: they have `mcmod.info`, no `mods.toml`.

## Names

Mojang has no mappings for 1.13.2. `:loader:genSrgMojang1132` (`mapping/SrgJoin1132`) joins MCPConfig 1.13.2 with the 1.14.4 names at build time: a member id 1.14.4 kept gets its Mojang 1.14.4 name.
The inputs are pinned by hash and never committed. Reviewed by hand: `forward/1.13.2/class-pairs-hand.tsv` and `member-names-hand.tsv`. A member 1.14 dropped keeps its `func_`/`field_` id, and
the stage's rows are keyed by it. The Python reference of the join is `tools/compat/join_1132.py`; the measuring tool is `tools/compat/delta_1132.py`.

Two defects of the name step (`Mcp1165Names`) were fixed for every version that uses it (1.13.2 to 1.16.5): a mod's own method that gets the same name as a renamed game method is moved aside
(`mod$name`), and jars older than 1.15.2 no longer skip that stage's field renames.

## Stage Y0 (`ForwardStage.Y0_1132`, `forward/1.13.2/`, helpers `org/.../v1_13_2/migrate`)

The most used gaps of the 110 corpus mods:

- Forge 25: `fml.common.gameevent` events, recipe types, `EnumPlantType`, `enqueueWork` and `addScheduledTask` answering Guava futures (`World1132`).
- Levels: `spawnEntity` (client worlds too), player and entity lists, game rules by name, explosions, ray traces with one result class and null for a miss (`World1132`).
- Entities: `motionX/Y/Z`, `width`, `height` and `setSize` (`LegacyEntitySizes`), entity types made from a class (spawn category by class, as 1.13 did), attribute operations as numbers (`Entity1132`).
- Blocks: shapes without a context, `onBlockActivated` with side and three floats, `BlockFaceShape` (as the block's support shape), drops decided in code: `getItemDropped`, `quantityDropped`
  and Forge's `getDrops` answer 1.21.1's `getDrops`, with fortune, silk touch and explosions as 1.13 applied them (`Blocks1132`).
- Containers: `IInteractionObject`, `NetworkHooks.openGui` and `ExtensionPoint.GUIFACTORY` over one menu type of the layer, `legacy_1_13_2` (`Menus1132`, `ClientMenus1132`); inventory fields.
- `ItemFood` as a stand-in class (`Food1132`), recipe serializers that know their name (`Recipes1132`).
- Client: numbered buttons, sliders and text fields, list entries, mouse wheel, `zLevel`, textured rectangles (`Gui1132`), model angles (`Model1132`), `LayerRenderer`, an interface until 1.14 (`Layer1132`),
  sprites registered in the stitch event.

Measured offline over the 110 real jars (`gap1132`, 2026-12-22; no game was run for this survey):

| | Names only | With the stage tables |
|---|---|---|
| All references link | 19 | 34 |
| Unresolved references | 82 | 67 |
| Skipped as engine or library mods | 9 | 9 |
| Distinct missing symbols | 3,323 | 2,737 |

## Limits

- A 1.13.2 block without a loot table (1.13 mods ship none) drops what its class dropped in 1.13: itself, two from a double slab, a sapling from leaves, nothing from glass (`Blocks1132.withoutTable`).
  A data pack's table for the block wins. Leaves of a mod that names no sapling drop an oak's. Not run in a game.
- Skipped among the 100 most used: Forge's old `Fluid`, `FluidStack.getFluid`, the boolean `doFill` (4 to 6 jars): Forge 25 had no working fluid registry, so no game fluid stands behind them;
  `GameSettings.Options` (4 jars), a fixed enum the later option objects do not answer to.
- An ore feature's target predicate cannot be written to data; `field` values of vanilla inventories answer 0.
- World generation, villages and chunk internals are not started (estimate, section 3).

## Testing

`tools/compat/probe.py <dir> --mc 1.13.2`; `./gradlew gap1132` (as `gap1144`); suite `tools/dev/verify.sh mc1132` (not run yet); jars: `tools/compat/fetch_probe_mods.py 1.13.2 test-mods-1132`
(gitignored; more than half are multi-loader wrappers without 1.13.2 code). `Mc1132CorpusNeighboursTest` with `LC_NEIGHBOUR_CORPORA=<dir;dir>` checks that jars of other versions keep theirs.
