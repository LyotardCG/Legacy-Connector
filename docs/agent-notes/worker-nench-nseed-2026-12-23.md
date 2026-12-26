# Two worlds, one seed: what is ours, the old game's, the game's own (2026-12-23)

From the first runs of `owed-samegen1122` and `owed-samegen1710`. Nothing here was run in a game; the generators were read decompiled.

| Seen | Cause | Old game | Done |
|---|---|---|---|
| Arcana (DivineRPG 1.4.2.3), 440 of 441 chunks | `provideChunk` draws its rooms from its own `Random(seed)` and never seeds it for the chunk; `populate` does and leaves it somewhere else each time | not `world.rand`: the same world only for the same order of chunk requests, on one thread | `TerrainRandom`: seeded per chunk, independent of the order |
| Aether 1.7.10, 119 chunks | terrain and `populate` seed per chunk. Quicksoil shelves (48 -> 225): `MapGenQuicksoil` overrides `generate` and draws from `MapGenBase.rand`, a `new Random()`. Carved stone (2011 -> 2931): a bronze dungeon more or less, `isBoxSolid` looks at blocks the neighbours may have changed | quicksoil by chance, dungeons by order | nothing |
| Aether 1.12.2, 118 chunks | seeds per chunk, quicksoil as in 1.7.10; the dungeon keeps pieces over several chunks and places them when `isBlockLoaded` says so. Chest loot from a `new Random()` | by order, quicksoil and loot by chance | nothing |
| Apalachia, 111 chunks | seeds per chunk; ores and trees without the offset of 8, so into the chunks before | by order | nothing |
| Slime islands | 1.7.10: size and height from a `new Random()`, whether one comes from FML's chunk random. 1.12.2: all from FML's chunk random | 1.7.10 by chance, 1.12.2 fixed | nothing |
| Overworld, 335 and 334 chunks | open until the control has run, see below | | |

**Overworld.** Read, no cause of ours found: no legacy generator or biome decorator draws from the random vanilla hands a feature (`LegacyGeneratorFeature`,
`LegacyWorldGenFeature`, `LegacyBiomes.decorate` seed their own), vanilla seeds again for every feature, the generated features stand in one list in registration
order, and the biome sources list biomes in a fixed order. Two suites with different mods differ in 335 and 334 chunks, which points at the game itself. That is an inference;
`owed-samegen-control` decides it.

Found beside it: `World.setRandomSeed` seeded the world's shared random on a worker thread while the server thread draws from it (village and temple places);
workers now get a random of their own. No run showed a wrong place because of it.

## Lanes

- Beta 1.7.3, 1.7.10 family, 1.12.2 family: unseeded generators fixed (`ChunkGeneratorB173`, `LegacyChunkGenerator`, `LegacyChunkGenerator1122`). `setRandomSeed`: 1.7.10 and
  1.12.2; Beta not checked.
- 1.13.2 to 1.20.1: not checked beyond 1.15.2's noise generator, which seeds a random per chunk.

## Limits

- The first chunk of a dimension is made twice per start, to see which kind the generator is. One that draws unseeded only in some chunks is taken for one that seeds.
- Only randoms in fields of the generator itself: a map generator with its own unseeded random (quicksoil) stays chance, and a chunk predicted for a far read can
  then differ from the real one.
- `ModernTerrain1710`'s probe of legacy world types calls the provider directly, unchanged.

## Owed

1. Run `owed-samegen-control`; `python tools/dev/verify/world_compare.py record <metrics.json>`; commit `tools/dev/verify/world-control.json`.
2. Run `owed-samegen1710` and `owed-samegen1122` again. Expected: Arcana far below 440 chunks (its `populate` still reaches into neighbours).
