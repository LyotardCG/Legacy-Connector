# Worker ngvc, 2026-12-21 night: large generated buildings (GVCReversion2) and the placement self test

- Symptom: suite `gvcr21122` ran out of memory (3 GB) in the 1.12.2 placement self test. One building placed by a player does not (1.8 s, peak 1.8 GB
  of which about 490 MB are the mod's own arrays). Why the whole test filled the heap was not measured; the guess is light work of about 60 buildings
  queued in one tick.
- Since `onBlockAdded` runs for generated blocks (after 0.6.0) the buildings are really built during generation, and the queue for blocks past the 3x3
  region cut them off at 250,000 writes.
- Now: `PackedChunkWrites` (one long per position), limit by memory (64 MB in all, half per generator), a warning with the number of blocks dropped.
  Measured: five reichstags at y 75 waiting at once = 1,048,445 positions, 18.2 MB by our accounting, none dropped; 629,067 positions restored after a
  restart.
- Placement test: level put back after each item (`PlacementBudget`), at most 50,000 blocks per item, spread over ticks.

- Fixed after the run: `PlacementBudget.restore()` put a building's own marker back and so started the building again (NullPointerExceptions in the log),
  and a block that builds and removes itself was counted as failing and tried up to six more times.

## Chunks kept in memory by generation (from the code, both shims)

- A legacy `World` made for a generation region held the region, and with it every chunk around. The cached views of game block entities (chests, spawners, signs a
  generator fills) keep the world they were handed out in, so each kept its region until its own chunk unloaded, and for ever when that chunk was saved
  and dropped before it was finished. Now `core/worldgen/RegionRef` holds a region weakly; the generating thread keeps it (`REGION_VIEW`), later the view answers
  for the full level.
- 1.12.2: views of note blocks and flower pots were never dropped (now weak); entries of generator-spawned entities whose chunk never loaded were never
  dropped for region worlds (now after ten minutes); a region's world used from a server tick answers for the live level, as 1.7.10 already did.
- Beta: the list of generated paintings is limited to the latest 4096.
- Looked at and bounded already: predicted chunks (16), recreateStructures queue (8192), shifted pass writes (65,536), forced chunk tickets, structure guard journal
  (one region), entities remembered per generator thread (512).

## Server checks owed

1. Jars: `test-mods-preflight/1.12.2` (GVCLib 9.4, GVCReversion2 A.8.6). `SEARCH_EXTRA=test-mods-preflight/1.12.2 bash tools/dev/verify.sh gvcr21122`.
   Expected: "1.12.2 item placement" 267 of 267 or close, a line "built something and removed their own block" with about 43 items, no NullPointerException from
   `BlockBuildingReader.onBlockAdded:167` through `PlacementBudget.restore`, no OutOfMemoryError. Control: 9486484fb gave 224 of 267 and the exceptions.
   If exceptions remain with another caller, they come from chest writes refused past 50,000 blocks (test only).
2. Region memory, one 1.7.10 and one 1.12.2 pack with structure generators that fill chests: generate about 2,000 new chunks, let them unload, then
   `jmap -histo:live <pid>` and count `net.minecraft.server.level.WorldGenRegion`. Expected: about one per worker thread. Control: 376e2e425, where the count should
   grow with the chests generated (not measured, read from code).
3. `tools/dev/verify.sh` startup suites of 1.7.10 and 1.12.2: no new "Requested chunk unavailable during world generation" and no hang while generating.

## Open

- A block placed from the queue into a loaded chunk still gets `onBlockAdded` in the live level; a marker that waits there builds its whole building at
  once and loads the chunks it reaches. Not seen with a mod; not changed.
- `EARLY` (chunks whose legacy load event went out early, one number per chunk) keeps chunks that are never finished; small, not changed.

- Contents of waiting block entities (chest loot) and redstone updates are not saved: a server stopped before the neighbouring chunks exist gives empty chests.
- Beta writes are still limited by number (1,000,000), not by memory.
- In one of the three buildings compared, about 81 slabs, stone bricks and coarse dirt had become stone; not explained.
- The slow start of the suite (about 3 minutes) is, by log times and code, the block self test placing the same buildings; not changed here.
- Nothing was looked at in a game client.
