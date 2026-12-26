# Worker nench, PortalMod 1.3.2 (1.16.5), second report of #727 (2026-12-23)

Branch `b21-i727b`. Coding only: no Gradle, server or client was run.

## Chunk build failed (AntlineBlock.getShape casts the getter to Level)

- 1.16.5 did not avoid the cast by its cache: the antline does not occlude (`noCollission`), so its shapes are not cached and vanilla would ask with the
  render region too. The game's renderer (1.16.5 and 1.21.1) calls `Block.shouldRenderFace` only for a side whose model has quads that may be culled.
  Sodium's `BlockOcclusionCache.shouldDrawSide` is asked for all six sides of every block before the quads are read (stack of the report).
- Fix: `ShapeGuard1201.fallback` (every in-place version, 1.13.2 to 1.20.1). A shape method that throws when asked with a renderer's view
  (`BlockAndTintGetter` that is no `LevelReader`) answers the empty shape: no side is culled. In a level or a generation region the exception goes on.
- Outline: `getShape` with the client level and the player's context has no fault in the code; the mod has no highlight handler. Not seen in a client.

## Multi-blocks cannot be placed

- All of them ask `ModUtil.canPlaceAt`: `... pos.getY() < level.getMaxBuildHeight() && pos.getY() >= 0`. The reporter's world is flat (surface y -60).
- Fix: loader `PosHeightChecks` (1.13.2 to 1.17.1 with `v1_16_5/migrate/BuildHeight1165`, 1.8.9 to 1.12.2 with `v1_12_2/bridge/BuildHeight1122`).
  Rules in the class comment and in `docs/wiki/World-Generation.md`. 1.7.10 has had `BuildHeightRewriter` for its `(world, x, y, z)` methods.
- Every check the pass finds in the local jars was then read (next section).
- Not covered: a height copied to a local first (`int y = pos.getY(); if (y < 0)`).

## The rewritten checks, read one by one

The pass was run over the local jars (1.17.1, 1.16.5, 1.12.2) and the condition with its surrounding lines was read in the decompiled method: 214 checks,
109 different ones (106 windows, and three methods read in full). 208 are still rewritten.

| | Checks | What they are |
|---|---|---|
| (a) right with the level's height | 172 | grass and moss spread (`y >= 0 && y < 256 && !isBlockLoaded`), falling blocks (three checks each), falling entities that give up above `256`, vines (`y < 255`), teleports to the ground, return portal searches, placement and use checks, fluid and light queries, path starts |
| (b) no effect | 36 | features and structure code (`while air, down, y > 0`): a generation view keeps 0..256 (they follow the level only when a sapling or an item runs them in the live world); a fertilizer check that only applies in the Nether |
| (c) wrong or doubtful, keep the old numbers | 6 | see below |

(c), each with a rule in `PosHeightChecks` and a test:

- section array: Satako `setBlockStateSilently` (2), `chunk.getBlockStorageArray()[y >> 4]` behind the check;
- packed dimension: EnderIO `MaterialCraftingHandler.onWorldTick` (2), `pos = key.down(dimension * 256)`, `0..255` means "a fire of this dimension". With
  -64..319 a fire of one dimension would have been handled in another. This one was found only by reading;
- a search for the ground every tick: Create `ChromaticCompoundItem.onEntityItemUpdate` (1), Draconic Evolution `TileReactorCore$Roller.update` (1). Not
  wrong in itself: a compound dropped over a beacon below y 0 stays without effect, as before.

Patterns looked for and not found in these jars, guarded and tested all the same: index computed from y, `ChunkPrimer`, y as a byte (`(byte)`, `& 255`),
"position is unset" (`BlockPos.ORIGIN`, constant `new BlockPos`).

Found by the same reading: the first version asked any level at hand. In eight return portal searches (`Teleporter.placeInExistingPortal(entity, yaw)`)
that was `entity.world`, the world the entity leaves. The pass now asks the level the position is read from. So checks on an inherited field
(`this.world` of a path navigator, node processor, world provider: 23 checks) follow the level too; before they had no effect. The 1.12.2 path point
key uses `y & 255`; two heights 256 apart do not meet in one path.

Costs that stay: a return portal search reads 257 x 257 columns once per arrival without a known portal, 64 blocks deeper in a world that goes to -64.
Not handled: `y < 1` beside `y > 256` in falling entities (another constant): they still give up after 100 ticks below y 0.

## Shape crash with Sodium in the shim versions (code read, not run)

- 1.8.9 to 1.12.2: not affected. `Legacy1122BlockCore.getShape` asks the mod's `getBoundingBox` through a read-only view, and an exception (the mod casts the
  view to World) is caught in `legacyBox`; the static shape answers. 1.12.2's renderer handed out a ChunkCache too, so such a cast failed there as well.
  Ray traced and collision-box shapes are only asked with a level. At most three log entries per block.
- 1.7.10 family (1.2.5 to 1.7.10): not affected. With a getter that is no `LevelReader` a block with changing bounds answers a full block without
  running mod code; the selection box is only asked with a level.
- Beta: not affected. `queryShapeLocked` catches the exception and answers the static shape.

## To run

Scenario `portalmod1165-place` (group `new`; Sodium, Iris, ImmediatelyFast).
