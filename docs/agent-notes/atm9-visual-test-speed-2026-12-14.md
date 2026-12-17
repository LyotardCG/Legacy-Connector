# ATM 9 visual test speed (2026-12-14)

Goal: make the graphical test of a whole pack fast, with the same results. Pack: All The Mods 9 (1.20.1), 436 jars (279 NeoForge
1.21.1 jars at the top of `mods/`, 157 Forge 1.20.1 jars in `mods/1.20.1/`), on the shared Windows desktop, no performance mods
(`NOPERF=1`; the pack has Embeddium, Sodium needs a newer NeoForge than this build), superflat world, 640x360, 6 blocks and 6 items per mod,
`shotSkip=mahoutsukai,mininggadgets:renderblock`, `-Xmx10G`.

Command (one line, no Gradle per run): `PACK=<ATM 9 game folder> NAME=atm9 NOPERF=1 SKIP=mahoutsukai,mininggadgets:renderblock tools/dev/pack-shots.sh`.

## Before / after

| phase (seconds from JVM start)          | before (run of 2026-12-13, Gradle `runScreenshotTest`) | after (pack mode, warm cache, kept world) |
|-----------------------------------------|------------------:|------------------:|
| mods constructed (first resource reload) | 81               | 77                |
| title screen                            | 150               | 171               |
| data packs loaded                       | 367               | 186               |
| player joined                           | 398               | 203               |
| first screenshot                        | 421               | 225               |
| test finished                           | 846               | 326               |
| block showcase, per shot                | 3.95              | 0.79              |
| item page, per shot                     | 2.17              | 0.66              |
| **total**                               | **845**           | **338** (wall time of the script, from launch to exit) |

A second warm run after the id-order change took 308 s (joined at 188 s, 142 shots in 98 s).

The "before" time to the title screen did not include the second, rolled-back resource reload: it ran during the data-pack phase (see
below). Cold first run of the pack mode (new game folder, empty shared cache, the world created): mods constructed at 130 s, title screen at
257 s. Translation itself is a small cost: about 15 to 20 s of translation threads for the jars not cached.

## Where the time went and what changed

1. **Recipe serializer recursion (core fix, 1.20.1 layer).** `RecipeSerializerCompat` read JSON and network data through the serializer's
   virtual `codec()` / `streamCodec()`. For a mod subclass of a vanilla serializer those are the translator's overrides, which call the mod's
   `fromJson`, which calls `super.fromJson`, and so on until a `StackOverflowError`. 417 recipes of Dank Storage, LaserIO and Corail Woodcutter
   failed that way at about half a second each: about 200 s per data-pack load. Now the vanilla class's own codecs are used. The next gap showed
   up once those recipes parsed: a subclass of `ShapedRecipe.Serializer` without `toNetwork` found no inherited stream codec (1.21.1 keeps the
   shaped/shapeless codecs in static constants), and the recipe sync packet failed to encode, which disconnected the player. `RecipeCompat`
   now also takes a vanilla superclass's codec constants.
2. **Second resource reload.** In a development game Jade checks that every plugin config key has a translation and throws an `AssertionError`
   when the first screen opens (`config.jade.plugin_pipez.pipe` in ATM 9). Minecraft then rolls the resource packs back and loads everything a
   second time (about 80 s). Test runs mark the check as done (`compat/jade/JadeDevCheck`); a production game never runs it.
3. **Fixed waits.** Every showcase and item page waited fixed tick counts (about 50 + 15 + 12 ticks per showcase). Now the test waits until
   the chunks around the camera are present and drawn, the placed blocks have reached the client, the camera has arrived, or the inventory holds
   exactly the given items, each with a logged cap (`legacyconnector.shotPace=ready`; `fixed` restores the old counts). PNG encoding moved off
   the render thread.
4. **One command for a pack.** `tools/dev/pack-shots.sh` mirrors the pack (hard links, only changed jars), captures the java command once,
   keeps a world per mod set, checks free memory, runs the client hidden, muted and below normal priority, stops it on a failure marker, a
   stall or a time limit (its own process id only), and prints `tools/dev/perf/shot_timeline.py`.
5. **Comparable runs.** The blocks and items of each mod were sampled in registry `entrySet()` order, which follows identity hash codes and
   changes every launch. Now the sample uses registry id order, so two runs of a mod set show the same blocks and items.

## Results compared

- Missing model and texture reports (distinct `BlockStateModelLoader` / `ModelBakery` / `ModelManager` warnings): 2956 in the new run, the same
  2956 lines as the 2026-12-14 02:44 run, plus 10 Nether's Delight fungus colony lines that only the older run has (fixed on the base branch
  after it: descriptor-changing method references).
- Shots: 142 (63 block, 78 item, 1 hud) against 144; the two missing are Hyperbox's (see below).
- Screenshots looked at by eye (Mekanism block showcase, Mekanism item page): the same framing, lighting, HUD and inventory as before. Before
  the id-order change the two runs had shown different samples, so a pixel comparison of old and new shots is not possible.

- A warm run with the old fixed waits (`PACE=fixed`, same build) took 783 s: 3.95 s per block shot and 2.31 s per item page, so the waits
  alone account for about 330 s of the run. It showed exactly the same 63 block showcases as the ready-paced run before it, and the Mekanism
  showcase looks the same under both paces. Only the held item and items dropped on the ground differ, because the kept world collects them
  across runs.

## Found on the way (not fixed here)

- Hyperbox (1.20.1) fails to construct in this game folder: `commoble.infiniverse.api.UnregisterDimensionEvent` is missing because Ars
  Nouveau 1.21.1 bundles native Infiniverse 2.0.1, which wins over Hyperbox's bundled 1.20.1 copy. The quarantine leaves Hyperbox out on the
  next launch. In the reference folder it had loaded.
- 588 other recipe parse errors remain (e.g. Nether's Delight cutting recipes: `Not a JSON object: "minecraft:warped_fungus"`); they cost
  little time.
- ATM 8 (1.19.2) was not run: on this base the 1.19.2 forward stage works offline only (the loader does not detect 1.19.2 jars).

## Not verified

- Only on Windows, one pack, without the performance mods; the terrain tour (`TOUR` > 0), entity, village and GUI scenarios still use their old
  fixed waits and were not timed.
- The Dank Storage / LaserIO / Corail Woodcutter recipes now parse and sync; using them in game (crafting the Dank upgrade, the woodcutter)
  was not tried.
- After the merge of upstream master (d21bc79bf): item shots use upstream's double chest (54 slots, fixed waits of about 55 ticks per page)
  instead of the survival inventory with the "inventory holds the given items" ready wait, which was removed. The block showcases keep the ready
  waits, the id order, `shotSkip` and the per-mod spread. The chest pages were not timed or looked at.
