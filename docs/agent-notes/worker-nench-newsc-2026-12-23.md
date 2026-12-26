# Failures of the first run of the new client scenarios (nench, 2026-12-23)

Branch `b21-nench5`. Runs read: 51281881053 (57 scenarios, dc8999cd6a), 51285318778 (master f110722875), 51309111862 (37f26adce2). Nothing here ran in a
game after the changes.

| Scenario | At fault | Cause and change |
|---|---|---|
| securitycraft1122-watched-chunks, securitycraft1122-feed-server | layer | A far chunk that the watch itself has to load was never sent. `ChunkMap.onChunkReadyToSend` runs inside the chunk's ticking future; `FarChunkSets.ready` asked `getChunkToSend`, which answers null until that future is complete. Came with 4fed851dd0, which stopped passing the chunk on. "holds 30" was no limit: `/forceload` covers 4x3 chunks, with their loaded border 6x5 = 30, and only chunks loaded before the watch arrived. The ready chunk is passed on again, also to 1.16's tracked chunks |
| botania1165-terra-pick | test client | The game mines only while the mouse is grabbed, which a hidden test client never does: `attack` pressed the key and nothing was hit. `MinecraftTestWindowAttackMixin` counts the hidden client as focused |
| botania1144-world-last | pin | The fragment `Botania` matched aiotbotania, an add-on. Now `Botania+r1.11`; `suite_jars.py check` and `ci_client.py --check` refuse a pin whose fragment stands only inside a longer word |
| lootjs1182, lootjs1192 | scenario, 1.18.2 also ours | The player was dead (fall from y 150), so `/loot` gave nothing; b21-n724b cured the scenarios. After that 1.18.2 showed a real defect, see round 6. Both pass now |
| ie1165-wire-unload | race, not changed | No commit between the crash and the passing run touches it. The wire packet asks for model data of a connector whose own `onLoad` has not run: 1.21.1 delays `onLoad` to the next block entity tick, Forge 1.8.9 to 1.16.5 ran it when the chunk packet made the block entity. A frame drawn in between crashes. Cure to try: after `ClientChunkCache.replaceWithPacketData` run `onLoad` of the waiting block entities (`Level.freshBlockEntities`) whose mod was written for 1.16.5 or older |
| adastra1201-clouds | none | passes on master |

Groups: `default` got the passed scenarios that cover what it lacked (28 clients, about 130 runner minutes, 28 on the clock); the other passed ones are the new
group `more` (18 clients, 80 and 17). Five passed ones whose text batch 21 changed since (he633-blind, -portal, -sprint, -injections, lucraft635-probe) stay in `new`.

## Round 6 (b21-nench6)

When Forge called `onLoad`, read in the patches of its userdev jars (1.8.9, 1.9.4, 1.10.2, 1.11.2, 1.12.2, 1.13.2, 1.14.4, 1.15.2, 1.16.5, 1.17.1, 1.18.2, 1.19.2, 1.20.1):

| Forge | Placed block | Loaded chunk |
|---|---|---|
| 1.8.9 to 1.10.2 | at once (`Chunk.addTileEntity`) | at once |
| 1.11.2 to 1.16.5 | at once (`World.addTileEntity`); while block entities tick, after that pass | the same |
| 1.17.1 to 1.20.1 | at once (`LevelChunk.addAndRegisterBlockEntity`) | next tick (`freshBlockEntities`) |
| NeoForge 21.1 | next tick | next tick |

- `core/JoinOrder` (no game classes, `JoinOrderTest`) keeps this order; `core/BlockEntityJoins` binds it to the level. A block entity told by the layer never
  enters NeoForge's list, so it is not told again. Off the level's own thread everything stays with NeoForge.
- 1.8.9 to 1.10.2 tile entities that join during the block entity pass wait for its end like 1.11.2's; their Forge told them inside the pass.
- 1.12.2 family: data read into a host after it was told (structures, `/setblock` with data) now goes into the same tile entity, and a tile entity set
  in another's place is told `onLoad` itself; before, only the delayed call made both work.
- 1.7.10 has no `onLoad`; `validate` runs when the host takes the tile entity (`LegacyBlockEntity.attach`), not delayed; so does the Beta 1.7.3 one (`LegacyB173BlockEntity.attach`, `cancelRemoval`).
- `ie1165-wire-unload` provokes the race: both chunk packets are handled again and the connectors' model data asked for with no tick in between.
- botania1165-terra-pick was the scenario's mistake: a Terra Shatterer that is switched on uses mana every tick, so 10,000,000 is below rank B when it is swung.

KubeJS 1802 and LootJS 2.7.7 (1.18.2), read in the jars, NeoForge's sources and the tables. `lootjs1182`, `kubejs1182-reload` and the control `lootjs1192` passed
in a client on GitHub (b21-next80, fd28327f23):

- `lootjs1182` "rules 0" (cured): LootJS posts its event from a `@Redirect` of `ArrayList.forEach` in `LootModifierManager.apply`, which NeoForge does not call. LootJS 1.19.2
  injects at `RETURN` instead, so it passes. No other jar of the workers' test folders (2436 different file names) hooks that class.
- Tag scripts: KubeJS 1802 builds the event name from `TagLoader.directory` (`tags/items`), which is `tags/item` in 1.21.1. KubeJS 1902 uses the registry key. Cured too.
- Hooks that look whole: script load on `/reload` (`MinecraftServer`, the same hook as 1902's, which works), at world start (`WorldStem.load`, `C` row), recipes
  (`RecipeManager.apply`), tag registries (`TagManager.createLoader`), loot tables (`LootTables.apply`, `LegacyLootData`).
- `kubejs1182-reload` (new) checks tags and a recipe of a script after `/reload`. The client and suite artifacts now hold KubeJS's own log lines, cut before any JSON.
