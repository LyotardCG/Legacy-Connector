# Worker queue G leftovers, 2026-12-13

Machine: Windows, one shared server lock (waits of 20 to 30 minutes were normal). Jars downloaded into the main checkout's gitignored
`test-mods-issues/233` (IC2 Classic 1.12.2-1.5.15, CurseForge file 8153677) and `test-mods-issues/383` (cofh_core 11.0.2.56,
thermal_expansion 11.0.1.29, thermal_foundation 11.0.6.70 for 1.20.1). CurseForge lookups work through `https://api.cfwidget.com/<project id>`
and `https://edge.forgecdn.net/files/<id/1000>/<id%1000>/<name>`.

Probe scripts (run with `-PserverTickScript=<absolute path> -PserverTickScriptFrom=399`; `tick` counts from the first run, so 100 means tick 499):
`tools/dev/server-scripts/ic2classic-233-probe.js`, `thermal-383-probe.js`. Note: the script path must be absolute (the server's working
directory is `run-subtest`).

## #504 IC2 2.8.221-ex112 without BuildCraft

Nothing open after the last comment (2026-12-12 comment says the absent-class stubber fix is on master; commit 6ce196596). Not re-run here.

## #233 IC2 Classic 1.12.2

- Bronze shovel recipe: FIXED (commit "recipes with the mod's own matching see the input at every offset of the 3x3"). Cause: IC2 Classic's
  `AdvRecipe.matches` slides the pattern over the 3x3 but does not mirror; its shovel pattern is `" B"/" S"/" S"`, so it only matches with the
  ingot in column 1 or 2. 1.21 hands recipes the trimmed input and the layer put it in the upper left of the 3x3 (column 0). Server probe before:
  spade NO RECIPE; after: `ic2:itemtoolbronzespade`. Pickaxe and sword crafted before and after; the axe pattern is `BB/SB/S` (stick left, not
  mirrored in IC2), my mirrored test layout correctly found nothing (that is 1.12 behaviour).
  This is a defect class: any mod recipe class that overrides `matches` and has a leading blank column or row was uncraftable.
- The recipes of such classes report `minecraft:air x0` from `getResultItem` (type `legacyconnector:legacy_custom_1122`, a `CustomRecipe`): recipe
  book and JEI cannot show their result. By design ("Special, so recipe books and viewers leave it to the mod's own JEI wrappers"); IC2 Classic's own
  JEI plugin should list them. Not checked with JEI.
- Deepslate ores: placing the four `ic2:blockmetal*_deepslate` blocks keeps the state; drops and pick-block give the deepslate variants (the
  "reverts to the standard ore" point is gone). Machine processing was fixed before (2026-12-12).
- Boats low in the water: the earlier probe said server physics equals 1.12; remaining part is rendering, needs a client (side-view screenshot).
- Needs a client (not judged): sap and sapling textures, tnt entity duplicate texture, machine meters and particles, shield textures, upgrade slot
  gui texture, door window, laser colour, nuke lag (no way to reproduce on a server in reasonable time).

## #383 Thermal on 1.20.1 (Jade items, search bar)

- Server probe (`thermal-383-probe.js`, 23 Thermal machine/dynamo blocks placed): `level.getCapability(Capabilities.ItemHandler.BLOCK|FluidHandler.BLOCK|
  EnergyStorage.BLOCK, pos, null)` answers `ManagedItemHandler`, `ManagedFluidHandler`, `EnergyStorageCoFH` for every machine that has the
  respective inventory. So the bridge in `Forge1201Runtime` works and Jade's capability query (null side) finds the inventories. The cause of Jade
  not listing items is therefore NOT the capability; needs a client with Jade (what does the Jade overlay show, any Jade log lines).
- Search bar: all 383 Thermal/CoFH items build their tooltips on the server except 17 that read the client-only `I18n` (an artifact of the
  dedicated server, fine on a client); item names come out normal ("Blast Chiller"). The creative search reads these tooltips, so nothing
  explains the stricter search from the layer side; not decidable without a client (what exactly was typed, what vanilla creative search shows).

## #342 GTCE JEI

The reporter's screenshot shows JEI's "This recipe crashed" page for `gregtech:gregtech_chemical_bath`. JEI logs the exception in the client log
(`[JEI]` error with the stack); we have no such log and no JEI in the server runs. `Jei1122Bridge` fluid slots reviewed again (init with capacity and
overlay null, setFluidRenderer, role detection), nothing wrong found by reading. Needs the client log lines.

## #289 / #345 Candy World

Nothing open server-side (break overlay is vanilla 1.21 behaviour; mob spawning, cookie ore confirmed on 2026-12-11).

## #295 CustomOreGen 1.12.2

Left: world generation speed compared to the original and the config screen (slow toggles, Advanced Options not toggling): client or timing
measurements against a legacy install; not tried (jar not fetched, no reference for the speed). Wireframe and button resize were fixed earlier.

## #245 LOTR (1.7.10)

Nothing new: remaining LOTR work is tracked in #370; the 2026-12-11 comment names what to test in a client.
