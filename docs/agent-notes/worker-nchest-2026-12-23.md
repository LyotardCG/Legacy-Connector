# Worker nchest, 2026-12-23: the waiting dungeon chest

The scenario `aether1122-waiting-chest` answered "none in 3600". From reading the generator, the chests are not lost; the search looked in the wrong place.

- The 1.12.2 dungeon asks `isBlockLoaded` for every block. What lies in a missing chunk stays in the mod's own maps (`replacement` holds the chests) and is
  placed when a later chunk is populated. By then the chest's chunk is there, so `DeferredGenWrites.TILES` never held a chest of a missing chunk. The old
  logs fit: chests entered the queue a row or two after the sweep had passed their chunk.
- The search now accepts a chest held by the mod or by the queue, and its answer has counts: treasure chests (one per dungeon), chests that stand, chests
  seen in the queue, blocks the mod holds, `DeferredGenWrites.stats()`. The reload step is gone for 1.12.2: 1.12 forgot the mod's maps at a restart too.
- 1.7.10 asks nothing and writes straight away, so its chests do wait in the queue: same search, with the counts, reload kept.
- Found on the way: a finished chunk that leaves reach and comes back before it is unloaded posts no `ChunkEvent.Load`, so blocks waiting for it stayed out
  until a real reload. `DeferredGenWrites` now also listens to `ChunkTicketLevelUpdatedEvent`.

Run: the queue's unit tests, a syntax check of the scenarios' JavaScript. No game was started.

## Server checks owed

None on a server. Client scenarios: `aether1122-waiting-chest`, `aether1710-waiting-chest` (the second is not in the group `default`).
