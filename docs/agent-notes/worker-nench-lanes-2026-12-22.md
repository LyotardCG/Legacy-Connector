# Lanes left "not checked" on 2026-12-21 and 2026-12-22, settled (worker nench, branch b21-lanes)

Sources: the commit messages and notes of both days on master (123c5afd97) and the branches b21-n189, b21-n1201srv, b21-n1144, b21-n1152, b21-n11, b21-ntc3,
b21-ncopy and worktree-agent-a129d13eb4a58de7c. "Not affected" is from reading our code unless a row says otherwise. Nothing here was gated, run on a server
or seen in a client. The commits were compiled with javac outside Gradle.

## Fixed

| Commit | Defect (first fix) | Lanes fixed now | Test |
|---|---|---|---|
| 1d21c01be5 | settled water and lava read as the flowing block (#717) | Beta; metadata both ways too | unit |
| 03bb4c8ae3 | burn times (b470615f33) | Beta `AddFuel` and wooden blocks; 1.7.10 and 1.12.2 families: mods' wood-material blocks and wooden tools | unit |
| b30036bcac | `RenderGlobal.cloudTickCounter` | 1.7.10 family | compiled only; new phantom field, needs the shim index |
| 9ba81dbda1 | spawner names (5e77326abc) | Beta: "PigZombie" threw in world generation | unit |
| 12c4f2f21f | `preparePlayerToSpawn` (19e16db5a5), armour changed in a callback (a070e9de37) | Beta | compiled only |
| 78312b6f3a | creative tab look (49ff5ce272, ee28c05130) | 1.13.2 to 1.19.2 | unit |
| 842cda35ca | half see-through texels: ee1df986db and 46616e349f both ran for one block and hid its opaque texels without Sodium | 1.8.9 to 1.12.2; with Sodium also 1.7.2, 1.7.10, 1.13.2 to 1.16.5. In batch 21 the contributor's `FaintCutout` is the one kept, `HalfCutOutBlocks1122` is gone | unit |
| 5d8789564f | a projectile's last tick on the client (bf551fd9a6) | 1.13.2 to 1.16.5 (1.13.2 by analogy) | unit, version rule only |
| 18d6310afb | `updateAllPlayersSleepingFlag` (ncopy's audit) | 1.7.10 family. The 1.12.2 family's sleeping count and `Chunk.addEntity` in batch 21 are ncopy's (no second join event) | compiled only |
| fce9086dbb | `Chunk.addEntity` posted a second join event; an entity added without the event missed the dimension's gravity | first: 1.7.10 family; second: 1.12.2 family | compiled only |
| eee6ab1b2d | spawn switches (2d72ad726e) | Beta `World.allowSpawning` | compiled only |
| 424cba8de2 | the second pass of an entity renderer (`renderMultipass`) was never run: water inside modded boats, missing see-through parts | 1.9.4 to 1.12.2, 1.14.4; 1.13.2 through 1.14.4's rows (same SRG ids) | unit, table rows only |
| 66f2ff0c5a | the second pass with Iris installed: Iris holds all entities until just before the water, so the boat's depth box came first | the same lanes | unit, bookkeeping only |

## Not affected

| Defect | Lane | Why |
|---|---|---|
| 57a831bf43 explosion | Beta | the constructor does not detonate, `doExplosionB` does, once |
| a651da30cc renderer exception | Beta | a failed capture affects that mesh only |
| 849407cd06 NBT arrays | Beta | `NbtByteArray` keeps the mod's array |
| 209f36c690 right click on a mob | Beta | hosts pass the click to `interact`; hosts of direct `LivingEntity` subclasses were not each looked at |
| bf551fd9a6 projectile | Beta | the impact runs on the server only |
| 19e16db5a5 sound manager | Beta | public writable field |
| 0909c5aa8f, 730fb244fb, 36dcedbcfb, cb25fdd8d4 | Beta | no enchanting, no zombie villagers |
| 49ff5ce272, ee28c05130 tabs; 6a27cfbb5b; 666f9cf6d7; b7065956f6 | Beta | no such API |
| 0cc495a14d half texels | Beta, 1.6.4 and older, 1.17.1 and newer | cut at 0.1 (Beta's own limit not measured) |
| ccfe96e911, baa91551c9 screens from a right click | Beta | they run on the server and write back; screens opened by a key were not checked |
| `Chunk.addEntity` | Beta | its `Chunk` has no such method |
| b7065956f6 fluid tags | 1.7.10, 1.12.2 | `FluidStack.tag` is a live field |
| `cloudTickCounter` | 1.12.2 | has it |
| tab look | 1.20.1 | own builder |
| f83d70915f `renderBg` | 1.16.5 | no such row left in its table |
| 819b5ffc62 far clicks | 1.13.2 | covered by `FarClicks` on b21-n1144 and b21-n1152 (not on this branch) |

## Found, not fixed

- Beta: an entity a screen draws that was never spawned is not drawn (`ClientGuiB173.entity`; dee56b260c, bf8542d270). No caller in the 85 local archives: only
  Aether's inventory draws an entity, and that is the player.
- Beta: `WorldRenderer` has no `ticks`, `renderClouds`, `renderSky`; `PlayerEntity` has no `openCraftingScreen`, `openFurnaceScreen`, `openDispenserScreen`,
  `openEditSignScreen`, `spawnItem`, `dropSelectedItem`; no chat packet class (0429db044e); `TextRenderer` has no width array (abb752b532).
- Beta: the positional `getLightValue(view, x, y, z)` exists, but nothing asks a mod's override. No override and no caller in the 85 archives.
- 1.7.10: `Render.shadowSize` changes (718db90247); no mod known.

- 1.14.4: Custom Player Models hooks the armour layer (`AbstractArmorLayer.render`, `renderArmorPiece`) in 1.14's shape and wants 1.14's GL drawing. One mod; open.

## Second round: the rows that were "not checked"

"No caller" means none in the local jars: 420 for 1.14.4, 380 for 1.20.1, 1425 for 1.12.2, 828 for 1.7.10, 85 for Beta, 19 for 1.11.2. For 1.15.2 there are only
2 local jars and for 1.16.5 to 1.19.2 none, so "no caller" says little there.

| Defect | Lanes | Result |
|---|---|---|
| 36dcedbcfb own enchanting table | 1.14.4 to 1.20.1 | not affected: mods extend or mix into the game's own `EnchantmentMenu` (two 1.20.1 jars have mixins on it, no 1.14.4 jar) |
| ce0f9448be library signatures | 1.14.4 to 1.20.1 | no evidence, no caller found; `IOUtils.closeQuietly` and `memFree(PointerBuffer)` have rows |
| larger click boxes (nmalis) | 1.13.2 to 1.20.1 | 1.13.2 to 1.17.1 covered by 819b5ffc62 (`FarClicks`); 1.18.2 to 1.20.1 not affected, their own server refused such clicks |
| 36e0793fc4 tier tag identity | 1.14.4, 1.15.2 | no caller of `Tier.getTag` (four 1.20.1 jars have one) |
| dd54daf22f climate edits | 1.14.4, 1.15.2 | no evidence, no caller found |
| eaa289c250 old hook shapes | all | 1.7.10 and Beta not affected (the shims have their own shapes); in-place covered by 22bee22298 and `BlockOverrides1152Pass`. `dead_overrides.py` again on 1.14.4 and 1.20.1: the second pass above was the one new defect |
| 0058900fb0 projectile owner null | 1.18.2 to 1.20.1 | not affected: `setOwner` ignored null there as 1.21.1 does |
| 5c460a689a layers at client setup | 1.7.10, 1.12.2 | not affected: 1.7.10 has no layers, 1.12.2 reads the legacy renderer's layers while drawing |
| 2d72ad726e spawn switches | 1.14.4 | not affected: the same members as 1.15.2, whose rows apply |
| 39eef63a12 advancements from JSON | 1.12.2 and older | not affected: the 1.12.2 shim has `Advancement.Builder.deserialize`, older versions have no advancements. 1.14.4 and 1.15.2 stay open by its own message |
| ef6fec740f | 1.12.2, 1.7.10 | no caller of `func_77518_a` or `func_77516_a` |
| 2166bab944 | 1.12.2 and older | not affected: that pass is in-place only |
| 5bd3c2a502 / 87502be0a9 version detection | 1.13.2 / 1.16.5 | not affected: 1.13.2 is refused when a jar uses names 1.14 added; a 1.16 build with a 1.15 range is found by its 1.16-only classes. 1.17.1 and newer: see the third round |
| 47db5f4f5b | 1.20.1 family | not affected: one version's folder per run; offline check only |
| #633 teleporter | 1.13.2, Beta | Beta has no such API; 1.13.2 goes through the 1.15.2 row, not run |
| 64377e657f statistics; a2e5f3f570 food | Beta | not affected: the lists are filled and counted; food heals and shrinks the stack at once |
| item data tags, item views (nfork) | Beta | not affected: Beta stacks have no NBT |
| d971d88d2b texture of a dropped file | 1.12.2, Beta | not affected: 1.12.2 has no such lookup, Beta uploads a GUI texture once and keeps it |
| 03976a2513 | 1.11.2 | no evidence, no caller found |
| 941cefb66b, 75e8e57e8e, b0c97ea4b1, f7f60d842b | 1.13.2 (inherits) | of their 122 rows, 57 name a member 1.13.2 has under the same SRG id with the same parameters (12 of these differ in a renamed class only), 14 name members it does not have, 51 are Forge or library names the tables cannot answer |
| b1d29774f9, eef0b4cd29, d79c2402cd | 1.13.2 | no rows in the 1.14.4 and 1.15.2 folders to inherit |

## Third round: the rest of the list

| Defect | Lanes | Result |
|---|---|---|
| nmalis: silent writes during a click | 1.14.4 to 1.18.2 (1.13.2 inherits) | fixed already by another worker: `WorldMembers1182` calls `ClickAim.wrote`, `PredictedPacketsMixin` marks the packets |
| nmalis: outline of a box larger than its block | 1.13.2 to 1.20.1 | not affected: the mod's own shape is the game's shape and is outlined whole; only the shims cut it |
| 87502be0a9 version detection | 1.17.1, 1.18.2, 1.19.2 | the same slip is possible by reading: a closed range of the older version decides alone, whatever the classes use. No local jar has it (363 with a range, most of them for 1.20.1). Left alone |
| 610ab0216d repeated methods | in-place, Beta | no evidence: no local jar builds classes from the methods of an interface the layer provides (the ones that define classes are script engines and MixinExtras); no Beta jar defines classes |
| 916aa71d22 `Fluid.animateTick` | 1.13.2 and older | 1.13.2: the same SRG id as 1.14.4, so 1.18.2's row applies. 1.12.2 and older: no such class |
| 4aa39a2aa3 a mod's own biomes | 1.14.4 | every member of `Biome` and its nested classes that the 420 jars name exists in 1.21.1 or has a row (compared by name, not by descriptor). Not run |
| 451915447f stubs | 1.12.2 family | `GameSettings.difficulty` answers the world's difficulty; the other members exist in 1.0 to 1.6.4 only |
| 9db69f9112 HUD rows | in-place | not affected: the game counts the rows. NeoForge adds the armour row only with armour on; Forge added it always (from memory), so an icon can sit one row lower, over nothing |
| fc2cc99ffa coremod key | in-place | not affected: 1.7.10 coremod site |
| 6a27cfbb5b wheel in mouse events | in-place | not affected: from 1.13 on the wheel has an event of its own |
| 0be20f662f held item | in-place | nothing to carry: that commit is a test |
| 19796dc8f8 left-over classes | 1.4.7, Beta | none in the local jars (41 and 85 archives, same rule). 1.5.2 and newer use SRG names, which cannot be taken for another class |
| 2708401869 archive without a mod | all others | not affected: `LeftOutJars` gives a line for every other folder |
| states before `Blocks` | Beta | not affected: `World` answers ids and `Block.BLOCKS` is read live, no kept answers |
| armour offsets (#722) | 1.13.2 to 1.15.2 | not affected: `LegacyArmorPose` is used by the two shims only |
| sprite dependencies (#722) | 1.13.2 to 1.15.2 | no evidence, no caller found (1.14.4: no sprite class overrides `getDependencies`) |
| 3bb48f0cf2 item model without a file (#316) | 1.13.2, 1.14.4 | `ForgeBlockstates1144` can write such a parent, but the mod's own loader is asked before any file, so nothing is hidden. The 10 such files in the local jars name missing models of the mod itself or of Forge |
| the same | 1.15.2 to 1.20.1; 1.7.10; Beta | not affected: no item models from blockstates; the shims name their own or the game's models |

Read for the second pass (Iris 1.8.14-beta.1, Sodium 0.8.15, both from `run-perfmods`):

- Sodium replaces the block entity loop and the terrain layers, not the order: AFTER_BLOCK_ENTITIES comes before the water.
- Iris swaps the buffer source for the whole level, with or without a shader pack. Its `endBatch(type)` does nothing and `endLastBatch()` has nothing to end;
  all entities are drawn at the "translucent" step, after AFTER_BLOCK_ENTITIES and before the water. `endBatch()` draws them early.
- Iris draws its shadow map before the sky, so no pass is collected from it.

## Still open

- #721 (old font and resource paths): branch b21-n721 had no commit yet, so the other lanes could not be compared.
- Far chunks for Beta: with nfork.

## Shared files, for the merge

`Tabs1192` (1.13.2 to 1.19.2), `LateProjectileRemoval`, `FaintCutout`, `RenderGlobal`, `World`, `Chunk` and `EntityBridge` of 1.7.10, `World` of 1.12.2, `World` of Beta,
`LegacyEntityRenderer1122`, `Render1144` and the two 1.14.4 tables (`mc-calls.tsv`, `mc-bridges.tsv`). New: `client/SecondPasses`.
18d6310afb and 03bb4c8ae3 change the two shims; the still-liquid rule of the shims was not touched.

## Client checks owed

- Oven door and stained glass on 1.12.2, 1.7.10 and 1.16.5, each with and without Sodium.
- A creative tab with its own search bar and image on 1.16.5. A mod's projectile with impact particles on 1.16.5.
- Sleeping through the night in a mod's own bed on 1.7.10 and 1.12.2.
- Beta: a dungeon with a pig zombie spawner, a mod's fuel in the game's furnace, a mod's armour taken off by its own callback.

- A modded boat on water, 1.12.2 and 1.14.4 (Biomes O' Plenty): no water inside the hull, and the boat itself still drawn. Each with and without Sodium, and once with a
  shader pack. The order against Sodium and Iris is read from their bytecode, not seen.

## Server checks owed

```checks
check: lanes-b173-small
suite: b173-small
expect: mods_failed == 0

check: lanes-b173-content
suite: b173-content
expect: mods_failed == 0

check: lanes-smoke-1710
suite: smoke-small1710
expect: mods_failed == 0

check: lanes-smoke-1122
suite: smoke-small1122
expect: mods_failed == 0

check: lanes-1144
suite: mc1144
expect: mods_failed == 0

check: lanes-1165
suite: mc1165
expect: mods_failed == 0
```

# Fourth round (branch b21-lanes4, merged since 6050a21d14, up to a337f0360e)

Changed. Unit tests and `quick_check.py` only; nothing was run in a game.

| Merged fix | Lane | Result |
|---|---|---|
| bb484e2cac drawing after the level | 1.14.4, 1.13.2 | was missing: the event has no pose there. `v1_14_4/client/RenderWorldLast1144` turns the GL model-view for the listeners |
| the same | 1.15.2 to 1.17.1; 1.7.10, 1.12.2; Beta | the pose covers it; already turned; no such event |
| 3c4726da76 mob colours | 1.14.4, 1.13.2 | `getOverlayColor` had no row; the white part shows now, a coloured one does not |
| the same | 1.15.2 and later | not affected: `getWhiteOverlayProgress` |
| 3e54ce39cd GuiCheckBox | 1.13.2 | Forge 25's constructor with an id: row added, no local user |
| 82a2e12068 spawner data | 1.13.2 to 1.17.1 | data a mod loads into a spawner in the shape before 1.18 was refused and nothing spawned (Dungeon Crawl 1.14.4's armed spawners): `SpawnerOldDataMixin` |
| the same | 1.18.2 and later; Beta | not affected: the present shape; Beta not checked |

Settled without a change:

- 1.7.10 `LegacyChunkGenerator`: one provider under locks, no parallel lanes, so no lane check. `ModernTerrain1710.probe` runs at server start or first use, only
  with `worldgen.modernDimensionTerrain` on (off by default). The 1.15.2, 1.16.5 and Beta generators have no second instances.
- `CapturedUse`: 1.13.2 shares the 1.18.2 rows; Forge 1.19.2 and 1.20.1 captured changes as NeoForge does.
- Raw metal through HarvestDropsEvent: Forge never posted it in 1.14.4 and 1.15.2.
- `isSkyColored` 1.14.4: the one mod that answers false (The Midnight) draws its own sky.
- `getServerSupplier`: only a 1.14.4 mod calls it in the local jars.
- Empty item tag (6534118372): 1.13.2 shares `ItemStackNbt`; the two shims hold the mod's own tag.
- n189's round (careers, missing mappings, JEI 2/3, connection models, 64 KB methods, renamed members): lane lines read; the in-place lanes have the missing
  mappings event through the 1.18.2 rows. Nothing else to settle.

Open, or with others:

- 1.13.2's RenderWorldLastEvent measured from the entity's feet, the event now from the camera. No local 1.13.2 jar listens.
- 1.13.2 (Forge 25) did post HarvestDropsEvent; the layer does not. No local jar.
- Raw metal in `Block.getDrops` of 1.13.2 to 1.16.5, class path files in later lanes: nretest.
- `getSpawnPosInChunk`, `getValidSpawnPosition`, `mayRespawn` of 1.14.4/1.15.2 and leaves' drops on 1.13.2: ncopy. Riding and travel 1.7.10/1.12.2: n1152. Beta: n11.
- Attribute names in spawner data of 1.13.2 to 1.15.2 (`generic.maxHealth`) are not renamed.

quick_check in CI: first step of the `check` job. A pull request is compared with its base commit and fails on a finding; a push only gets a warning. Without a build
the runtime resource check is skipped, without a game jar the mixin target check. Tried in a clean clone on Linux (WSL Ubuntu, Python 3.12): 20 s for batch 21. The
workflow itself has not run.

Client checks owed: XNet, Botania or Ping on 1.14.4, turning the camera while something is drawn in the world (once with Sodium and Iris); Tropicraft 8's creeper about to
explode. In a world with Dungeon Crawl 1.14.4: a dungeon spawner spawns its armed mobs, and no "Invalid SpawnData" in the log.
