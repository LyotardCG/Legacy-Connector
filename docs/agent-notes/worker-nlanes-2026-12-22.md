# Terrain lane check without a wait (#723), 2026-12-22

`LegacyChunkGenerator1122` blocked the first trip into a dimension while it tested whether several generator instances build the same terrain.
Now: `core/worldgen/TerrainLaneCheck` (the check in slices, in moments without chunk generation, 60 s limit), `TerrainLaneAnswers` (the kept
answer) and `TerrainLaneKey` (what it depends on). Description: `docs/wiki/Mod-Dimensions.md`, "Parallel terrain for 1.12.2 dimensions".

Decisions:
- A kept "yes" is used at once, but the check still runs in the background until three sessions agree: one session's check can miss a race.
- Config files of mods made for 1.21.1 are left out of the key (bookmarks and search histories change in every session).
- "Too slow", "failed" and "cancelled" are never kept.

Not affected: 1.7.10 family and Beta (one provider instance under a lock), 1.13.2 to 1.20.1 (no second instances). The 1.7.10 modern terrain probe
(`ModernTerrain1710.probe`) also builds sample chunks before the first one, but only when `worldgen.modernDimensionTerrain` is switched on; left as it is.

## Server checks owed

`lanes-kept` starts the same world three times. If launches 2 and 3 only read chunks that launch 1 saved, no terrain is built, no line is
logged and the check fails without a defect: then enter the dimension by hand at a new place in the second session.

```checks
check: lanes-check
suite: erebus1122
expect-log: 1\.12\.2 dimension 66: terrain is built by up to \d+ generator instances at once \(checked in \d+ ms of quiet moments
reject-log: terrain is built by one generator instance: the check failed

check: lanes-kept
suite: erebus1122
launches: 3
expect-log: 1\.12\.2 dimension 66: terrain is built by up to \d+ generator instances at once \(checked in \d+ earlier session

check: lanes-shared-state
jar: 1.12.2 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-issues/316/TheBetweenlands-3.9.6-universal.jar
alone: yes
expect-log: terrain is built by one generator instance: \d+ of \d+ test chunks came out different
reject-log: terrain is built by up to
```
