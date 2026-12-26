# Where a player waits: two logs of the terrain lane reporter (2026-12-22, branch b21-nwaits)

Two client logs of nightly 668, each the first launch after an update: A = slow laptop with 7 legacy mods, B = fast PC. Seconds are A / B, read from
the time stamps and the `[LegacyConnector/Perf]` lines. "Not measured" means the split inside a gap is a guess from the code.

| Seconds | When | What | State |
|---|---|---|---|
| 26.5 / - | first trip into a 1.12.2 dimension | terrain lane check | repaired before (b21-nlanes) |
| 18.1 / 8.4 | first launch of a build, before the loader's first line | `EmbeddedJar` packed the runtime's 15191 entries one by one through the class loader | repaired |
| 11.5 / 2.0 | first launch of a build | translating the jars (ProjectZulu 6.1, Erebus 1.9), about 5 s of it before the first jar is done | normal work, already parallel |
| 4.6 / 1.5 | first launch of a build | jar inspection up to the first bundled library | not split; the library itself comes from `EmbeddedJar`, so a part is gone |
| 7.1 / 2.1 | every launch | asset pack, on the render thread: `Assets1122` 3.4 / 0.87, `ModernizedTextures` 2.0 / 0.58, `Assets1710` 1.5 / 0.2 | textures repaired for the first launch of a build; rest open |
| 6.0 / 2.1 | every launch | preInit, the mods' own work, except the next row | not ours |
| up to 1.9 / 1.6 | every launch, inside preInit | `ModernCrafting.read` + `VanillaRecipes1710.fromPack` (887 recipes) when a 1.7.10 mod asks for the recipe list | open, not measured alone |
| 3.0 / <0.4 | every launch | model baking before the line "drawn by legacy block renderers"; the loop that prints it is a map lookup per state, the time is mostly the bake | not ours as far as the code shows |
| 6.4 / 0.02 | every launch | render thread silent before the Sodium settings line | cause unknown |
| 1.2 + 0.6 / 0.9 + 0.1 | world open + login | data pack built twice at each | open, see below |
| 1.9 | world join, once | stall report: vanilla chunk packets, lighting and a minimap mod in the samples | not ours |
| 0.9 / 0.2 | JEI start (10.5 / 3.0 in all) | our categories, catalysts and the 1.12.2 bridge | small |

"Can't keep up" appears once in A (2.2 s, right after joining), never in B.

## Repaired

- `EmbeddedJar`: reads the entries straight from the carrying jar when its index is the loaded one, compresses on up to 8 threads. On this machine the
  runtime took 8.4 to 9.0 s before and 0.9 to 1.2 s after; same names in the same order, same contents. All versions (loader).
- `ModernizedTextures`: the kept classification of a jar's textures was keyed by the translated jar file, which every build writes anew. The key now is
  the textures themselves (name, size, checksum), the fingerprint table, the ore switch and the bytes of the two matching classes. Used for 1.7.10 and
  1.12.2 family jars; jars translated in place (1.14.4 and later) are not scanned at all, Beta sprites are generated and not kept.
  The first launch with this change still scans once. The gain in the game was not measured.

## Looked at and left

- `PotionBridge.ensure`: an uncontended lock and one or two map lookups per query, 2 of 121 stall samples. Cheap. `idOf` searches linearly, but is not on
  that path. No other version has this class.
- Data pack at login: not reused. In A the pack at world open had 1640 files and the one at login 1655, so a kept copy would have been wrong.
- `Assets1122` block states (2.6 of 3.4 s) run on one thread: they call the mods' own state mappers and share thread locals and the output map. Running
  them in parallel is not safe without splitting the mods' calls from the JSON work. This is the largest cost left at every launch.
- Vanilla recipes: reading and parsing the files could start on another thread when mod loading begins; resolving the items has to stay where it is.
  Measure the two parts first.

## Server checks owed

None beyond the usual suites. The packaged jar's unpacking is covered by the `Check` job **Packaged Jar Smoke Test** (`tools/dev/packaged-smoke.sh`); no
development run or suite uses it. It passed on 4c82bcf92d (run 51238243616: 29, 22 and 27 s to "Done", runtime
unpacked in 1.5 s, read from the jar in all folders), then still without TerraBlender.
