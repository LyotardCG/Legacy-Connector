# Worker orespawn, 2026-12-13: #516 points 13-17 and #501 InventoryPlayer (code only, gate, no server or client run)

No OreSpawn jar was available on this machine (none downloadable without a CurseForge key), so nothing was run.

Fixed from code:
- 15: 1.7.10 `ItemSeedFood.onItemUse` plants the crop (vanilla rules). The 1.12.2 `ItemSeedFood` already had it.
- 17: `RendererLivingEntity.doRender` reads `shouldRenderPass` as flags: `(r & 240) == 16` calls `func_82408_c` and draws the pass again,
  `(r & 15) == 15` draws it twice more with the scrolling glint (additive, depth EQUAL, texture matrix), as 1.7.10 did.
  Not seen in a client.
- 16: the loader clears alpha 1..25 pixels (below the 0.1 alpha test) of legacy `textures/items/*.png`, so the held-item model builds
  its walls next to them. Not seen in a client; other item textures lose only pixels that were invisible under 1.7.10's alpha test.
- 14: `World.setBlock` in a generation region schedules the first fluid tick of a vanilla liquid that has an open side (1.7.10
  `onBlockAdded` did it). Source of the isolated sources not identified; this covers every generator. Not run.
- #501: `new InventoryPlayer(null)` (1.12.2) is a detached 41-slot inventory with NBT in 1.12.2's format; 1.7.10 already built a
  detached modern inventory but its NBT save/load needed a registry access from the player and failed; now legacy format.

Not fixed / left:
- 13: villagers. `StructureVillagePieces.mcc$build` already settles one villager per house (`mcc$settle`) for legacy-layout villages
  (those whose start has a chunk manager, which `MapGenVillage.Start` gives). If the reporter still sees none, check in a run whether
  `mcc$settle` finds a floor (searches ground-1..ground+2 within 3 of the piece centre, once per piece, in the chunk holding the centre)
  and whether `VillagerBridge.spawn` throws. The branch for stand-in (modern) villages spawns none, by design (modern villages bring their own).
- UltimateFishHook error, frogs/goldfish after the water-creature fix, vanilla hostiles in Mining: need the OreSpawn jar and a log.
  Hostiles come from the mod's own biome spawn lists; 1.7.10 spawned them too if the lists hold them.
- #501 point 5 (glass in held item models): not looked at.
- 1.12.2 `World.setBlock` has the same missing fluid tick; not changed.

## Second pass (runtime, same day)

Jar: CurseForge project 1376885 "Orespawn Archive" (api.curse.tools lists it; edge.forgecdn.net/files/7176/34/OS.jar; mod id OS, classes danger.orespawn,
it logs as orespawn@1.7.10.20.3). `test-mods-issues/516/OS.jar` in the main checkout. The CurseForge site and cfwidget are blocked / 404 without a key.

Server runs (headless, OreSpawn alone, `-PserverScript` console): see the final report of the worker for counts.
- 13 villagers: dim 82 (Villages) 15 villagers in 11x11 chunks, 72 in 21x21; works at runtime. Not a defect on this build.
- UltimateFishHook NPE: `angler` is null; the entity self test spawns every type without an angler. 1.7.10's own code (`field_146042_b.getCurrentEquippedItem()`
  at the top of onUpdate) throws the same. Only a hook without an angler (loaded from a save, `/summon`) does it. Not fixed.
- Frogs/goldfish: Utopia (80) with a real player: 5-7 frogs after 600 ticks, killing them respawned 5-7 and one goldfish; no flood. Frogs are a water-creature spawn
  entry (weight 5, 4-6), goldfish a cave-creature (ambient) entry of weight 1.
- Mining dim (81) hostiles: the provider uses the vanilla extremeHills biome (`WorldChunkManagerHell`), whose spawn lists hold the vanilla monsters
  (BiomeGenBase constructor). 1.7.10 spawned them too. Not a defect.
- 14: dim 81 within 3 chunks of the player: 4503 sources, 15 with an air side, all lava at y=10 in the terrain fill (provideChunk writes the chunk arrays; no
  tick in 1.7.10 either). Scheduling one tick makes them flow. Sources placed by populate are settled. 1.12.2 `World.setBlock` now ticks as well.
- 18-21 fixed from code (gate only, 21 not run on a King/Queen).
