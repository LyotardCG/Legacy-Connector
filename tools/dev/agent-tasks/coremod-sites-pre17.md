# Coremod hook replay for 1.6.4, 1.5.2, 1.4.7, 1.2.5 and Beta 1.7.3

Status (2026-11-15): the three lists are replayed through the 1.7.10 engine (`CoremodSites`); no new places were needed for the jars on the test machine.

## How it fits

- The pre-1.7 layers run on the 1.7.10 shim and platform (`LegacyMods.family` is "1.7.10"), so `CoremodSites.load()` already reads all
  `coremod-hooks-<mc>.txt` lists, `ready()` waits for their mods, `bind()` finds the hook class in the translated mod and `report()` counts them (one
  start-up line for all versions; the hook method is found by name and size when a parameter class was renamed by the forward layer).
- What was missing was the KEY: places are keyed by 1.7.10 class and method names; the lists of 1.4.7 name flat `net/minecraft/src/<Name>` classes and the
  ones of 1.5.2/1.6.4 name classes the forward tables rename. `loader/.../transform/PreSeventeenKeys` (called by `CoremodHookScan.write`) rewrites every
  Minecraft class in a site key and a hook descriptor through `ForwardRenames.map` (flat names, 1.5.2 and 1.6.4 class renames). Method names stay SRG
  ids as scanned: methods that exist in both versions have the same id (`EntityPlayer.func_71065_l` is the same in 1.6.4, 1.5.2, 1.7.10); a renumbered method
  is reported as "no place yet", never mis-replayed. `TRANSFORMER_VERSION` 67 rewrites the lists.
- `CoremodSites` itself is untouched.

## Hooks found (jars of `test-mods-164/-152/-147`, vanilla client jars of the exact official files)

`CoremodHookProbe` (`./gradlew probeCoremodHooks -Psites=true -PvanillaJar=client-<mc>.jar -PlegacyJar=...`) and a server run with the jars.
Coremod jars present on the machine: CCC (all three), NEI (all three), OpenModsLib/OpenBlocks, Resonant Engine, Universal Electricity, TreeCapitator,
IC2 (1.6.4), TConstruct (1.6.4), AE rv14, Evoc, PowerCrystalsCore, immibis core/microblocks (1.5.2/1.4.7), CustomPlayerModels, BufferFix, MiscPeripherals, Xcraft.

| MC | Transformer | Site (1.7.10 names) | Hook | Place |
| --- | --- | --- | --- | --- |
| 1.6.4, 1.5.2 | OpenBlocks `OpenBlocksClassTransformer` | `EntityPlayer.func_71065_l()Z#after:aload 0` | `openblocks.Hooks.isInBed(EntityPlayer)Z` | `CoremodSites.IN_BED` (replayed) |
| 1.6.4 | NEI `NEITransformer` | `Block.<init>(ILMaterial;)V#replace:<init>()V` | `IDConflictReporter.blockConstructed(Block,I)` | `CoremodSitesWorld.NATIVE` (2026-12-10): block ids are registry names, the id facade hands out ids that never clash |
| 1.4.7 | Xcraft `OreTransformer` | `Block.func_71893_a(...)V#after:aload 2` and `#tail` (joined to 1.7.10 `func_149636_a`) | `OreHarvest.begin/end` | `CoremodSitesWorld.HARVEST_START` / `HARVEST_END` (2026-12-10, `BlockHarvestHookMixin` on `Block.playerDestroy` + the shim's base `Block.harvestBlock`) |
| 1.4.7, 1.5.2, 1.6.4 | CustomPlayerModels (client) | `RenderPlayer`, `EntityRenderer`, `TileEntitySkullRenderer`, `GuiScreen` GL and screen calls | `CPMASMClientHooks.*` | none (client rendering of a skin mod) |
| 1.6.4 | Evoc, PowerCrystalsCore, Resonant, OpenModsLib `MapGenStructure`, NEI GUI classes | inline rewrites, added methods, no static hook call | - | nothing to replay (structure list only) |

No hook of CodeChickenCore, TreeCapitator, BufferFix (1.4.7 `TcpConnection`: inline) or immibis was a static call.

## Server run (1.6.4 + 1.5.2 + 1.4.7 jars, port 25594)

"Legacy coremods put 22 hook(s) into their Minecraft's classes; 1 hook method(s) are replayed at 1 place(s) of the modern game, 19 place(s) have no equivalent
yet"; "A coremod hook failed": 0. (22 counts a hook once per version list; the mixed 1.4.7/1.5.2/1.6.4 test directory shows each version's transformers run
over every pre-1.7 vanilla jar, since one coremod class loader serves the three versions: a 1.4.7 mod's hooks are listed under 1.5.2 and 1.6.4 as well.
Unrealistic for a real pack, which has one Minecraft version.)

## Round 2 (2026-12-10): renumbered methods, 1.2.5 and Beta 1.7.3

- **Renumbered methods.** MCP renumbered most of `Block` and `Item` for 1.7 (`Block.harvestBlock`: `func_71893_a` in 1.4.7 to 1.6.4, `func_149636_a` in
  1.7.10; `BlockFire.updateTick` `func_71847_b` -> `func_149674_a`), so a pre-1.7 hook there never met the 1.7.10 place of the same method.
  `loader/.../mapping/PreSeventeenMethods` (called first by `PreSeventeenKeys.toSeventeen`) joins every `[owner.]func_N(desc)` of a site key to the
  1.7.10 id by class (forward class renames), MCP name (the version's `methods.csv` and the forward member renames) and descriptor, from the
  `legacy/<id>/notch.txt` tables of both versions. It rewrites only when exactly one 1.7.10 method matches; an id that exists unchanged in the 1.7.10 class
  stays, and a pre-1.7-only method (`Block.<init>(I...)`, `BlockFire.func_71932_i(World,III)` whose 1.7.10 counterpart takes a `ForgeDirection`) stays
  and is reported as before. Checked offline on the tables: `Block.func_71893_a` (1.6.4 and the flat 1.4.7 name) -> `func_149636_a`,
  `BlockFire.func_71847_b` -> `func_149674_a`; `EntityPlayer.func_71065_l`, `Item.func_77648_a`, `World.func_72835_b`, `replace:func_70097_a` unchanged.
- **New place:** `CoremodSitesWorld.HARVEST_START` (`Block.func_149636_a ... #after:aload 2`, where the base harvest loads the player for the mining stat)
  and `HARVEST_END` (`#tail`). Values: block, world, player, x, y, z, metadata. Modern place: `Block.playerDestroy` head/tail (`BlockHarvestHookMixin`;
  vanilla blocks and legacy blocks that keep the base harvest; the metadata comes from the broken state since the block is gone by then) and the shim's
  `Block.harvestBlock` (a legacy block's own harvest that calls the base one). Exactly one of the two runs per harvest. 1.7.10 lists reach it too.
- **NATIVE:** NEI's `Block.<init>(ILMaterial;)V#replace:<init>()V` id clash reporter.
- **1.2.5 and Beta 1.7.3: 0 hooks by mechanism.** Neither era had coremods: FML's loading plugins (`IFMLLoadingPlugin`, class transformers) arrived
  with FML for 1.3.2; Forge 3.x (1.2.5) and ModLoader / Forge 1.0 (Beta) had none, and the loader scans no list for them (`LegacyModLocator`: 1.7.10,
  1.6.4, 1.5.2, 1.4.7, 1.12.2). Their equivalent, jar mods' edited game classes ("base class edits"), are whole-class replacements, dropped and reported
  ("Dropped N modified Minecraft class(es)", [Legacy-1.2.5](../../../docs/wiki/Legacy-1.2.5.md), [Legacy-b1.7.3](../../../docs/wiki/Legacy-b1.7.3.md));
  class "the transformer replaces or empties a whole method / whole-class replacements" of [Coremods](../../../docs/wiki/Coremods.md). A 1.2.5 jar renamed
  to 1.4.7 carries no coremod either. Beta rule (shared legacy APIs, original callbacks, never by mod identity) is untouched: nothing here is Beta-specific.
- **Counts.** No pre-1.7 coremod jar is on the 2026-12-10 machine, so nothing was re-scanned; the counts are those of the round-1 lists above, re-sorted.
  Round 1's server run (the three versions' jars together, each version's transformers run over every pre-1.7 vanilla jar) counted 22 hooks, 1 replayed,
  19 places without equivalent; the per-key list of CPM was not recorded, only its four classes.

  | MC | Hook transformers with static calls | Replayed | Native | No equivalent (documented class) |
  | --- | --- | --- | --- | --- |
  | 1.6.4 | OpenBlocks (in bed), NEI (`Block.<init>`), CPM (client) | OpenBlocks: `IN_BED` | NEI id clash reporter | CPM: legacy GL state / player model posing |
  | 1.5.2 | OpenBlocks (in bed), CPM | OpenBlocks: `IN_BED` | - | CPM, same |
  | 1.4.7 | Xcraft (2 keys, harvest bracket), CPM | Xcraft: `HARVEST_START` / `HARVEST_END` (new) | - | CPM, same |
  | 1.2.5 | none: no coremod mechanism | - | - | base class edits: whole-class replacements |
  | b1.7.3 | none: no coremod mechanism | - | - | base class edits: whole-class replacements |

  Every recorded pre-1.7 key is now replayed, native or in a documented class. CPM's places (`RenderPlayer`, `EntityRenderer`, `TileEntitySkullRenderer`,
  `GuiScreen` GL and screen calls) are client-rendering hooks of a skin mod that hand over the legacy GL matrix and model: class "legacy GL state and vertex
  buffers". The round-1 entries without static hook calls (Evoc, PowerCrystalsCore, Resonant, OpenModsLib, NEI GUI classes, CodeChickenCore, TreeCapitator,
  BufferFix, immibis) stay "nothing to replay".

## Left

- (Done, commit aa5e4c53c, checked 2026-12-12: each version's classes are shown only to the transformers of that version's jars, `Transformer.mc`.)
- Places for pre-1.7 only methods (`World.getBlockId`...) if a mod's hook there ever has a modern meaning.
- A re-scan of 1.5.2 and 1.4.7 when official files exist (see round 3: none of the wanted mods has a 1.5.2/1.4.7 file on CurseForge), and of NEI 1.6.4 with
  CodeChickenCore 1.6.4 (not on CurseForge either).
- IC2 and AE rv14 (1.6.4) listed in the round-1 probe but their transformers changed none of the vanilla classes there (not tried on a server run; TConstruct confirmed in round 3).

## Round 3 (2026-12-10): offline re-scan of 1.6.4 with downloaded jars

The jars came from their official CurseForge file pages, into the gitignored
`test-mods-164/` of the main checkout, never committed: `OpenBlocks-1.2.9.jar` (file 2232524), `OpenModsLib-0.5.1(1).jar` (2232523),
`NotEnoughItems-1.6.4-1.6.1.9-universal.jar` (2207574), `TConstruct_mc1.6.4_1.5.5.7.jar` (2201640). Not available from official sources: CodeChickenCore
1.6.4, NEI/OpenBlocks for 1.5.2 and 1.4.7, IC2 and Galacticraft 1.6.4. `test-mods-152/` and `test-mods-147/` stay empty. Vanilla: the 1.6.4 client jar of the
local launcher library (SHA-1 1703704407101cf72bd88e68579e3696ce733ecd, Mojang's official file); nothing else downloaded.

Run (offline, no game): `./gradlew probeCoremodHooks -Psites=true -PvanillaJar=<minecraft-1.6.4-client.jar> -PlegacyJar=<the four jars>`, and once without
`-Psites` for the full diff.

| Jar | Transformers | Minecraft classes changed | Static hook keys | Result |
| --- | --- | --- | --- | --- |
| OpenBlocks 1.2.9 | `OpenBlocksClassTransformer` | `EntityPlayer` | 1: `EntityPlayer.func_71065_l()Z#after:aload 0` -> `openblocks/Hooks.isInBed(EntityPlayer)Z` | replayed (`CoremodSites.IN_BED`; same id in 1.7.10, the join leaves it) |
| OpenModsLib 0.5.1 | `OpenModsClassTransformer` | `MapGenStructure`, `EntityPlayerSP` listed, but no instruction changed (its movement callback and MapGenFix found no injection point in these vanilla classes) | 0 | nothing to replay |
| TConstruct 1.5.5.7 | `AccessTransformers`, `ASMInterfaceRepair` | none (access changes and interface repair of mod classes only) | 0 | nothing to replay |
| NEI 1.6.1.9 | none ran: `NEICorePlugin` needs `codechicken.core.launch.CodeChickenCorePlugin` (CodeChickenCore, not available) | - | (round 1, with CCC: `Block.<init>(ILMaterial;)V#replace:<init>()V`) | `NATIVE` (id clash reporter) |

OpenModsLib's include transformer also adds `IInventory`/`ISidedInventory`/`IFluidHandler` to OpenBlocks tile entities (mod classes, applied at translation;
three `@IncludeOverride` classes fail with "no interface implements it" and are left as they were: a structural matter of the mod set, not a hook site).

**Counts after round 3**

| MC | Source | Hook keys | Replayed | Native | Documented |
| --- | --- | --- | --- | --- | --- |
| 1.6.4 | re-scan (4 jars) + round-1 NEI/CPM records | 1 scanned (OpenBlocks) + NEI 1 + CPM (client, per-key list not recorded) | OpenBlocks `IN_BED` | NEI | CPM: legacy GL state |
| 1.5.2 | round-1 records only (no jar) | OpenBlocks 1, CPM | `IN_BED` | - | CPM |
| 1.4.7 | round-1 records only (no jar) | Xcraft 2, CPM | `HARVEST_START`/`HARVEST_END` | - | CPM |
| 1.2.5 | mechanism | 0 | - | - | base class edits |
| b1.7.3 | mechanism | 0 | - | - | base class edits |

No new key: nothing to add beyond round 2.

**Key and table checks with the official client jars** (the coordinator then also placed `client-1.6.4.jar`, `client-1.5.2.jar`, `client-1.4.7.jar`, from
Mojang's piston-meta manifest, in `test-mods-164/152/147`; their SHA-1s equal `VanillaJar.SHA1S`). Every class of each jar has a `C` line in
`legacy/<id>/notch.txt` (1.6.4: 1562 of 1562, 1.5.2: 1544 of 1544, 1.4.7: 1408 of 1408), so the scan's SRG names cover the whole game. The method join
(`PreSeventeenMethods.join`) over every method each version declares:

| MC | Methods | Same id in 1.7.10 | Joined to a new 1.7.10 id | No 1.7.10 counterpart |
| --- | --- | --- | --- | --- |
| 1.6.4 | 10892 | 6449 | 1714 | 2729 |
| 1.5.2 | 10308 | 5659 | 1648 | 3001 |
| 1.4.7 | 9084 | 5158 | 1310 | 2616 |

Spot checks: `KeyBinding.isPressed` `func_74509_c` -> `func_151468_f`, `Minecraft.displayGuiScreen` `func_71373_a` -> `func_147108_a`, `Block.harvestBlock`
-> `func_149636_a`. The unmatched ones are mostly classes 1.7 rewrote (`NetHandler`/`NetClientHandler`/`NetServerHandler`, `TcpConnection`, the Realms screen,
`ChatMessageComponent`) and the numeric-id methods of `World`; a hook there stays "no place yet". Without such a join about 1300 to 1700 methods per version
(13 to 16%) could never have met a 1.7.10 place.
