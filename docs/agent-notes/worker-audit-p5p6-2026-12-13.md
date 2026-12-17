# Worker notes: audit packages P5 (dimension/provider hooks) and P6 (fluid tank interfaces), 2026-12-13

Gate green (compile, index, check). No server run, no audit rerun (usage cut-off; not verified in a game or on a server).

P5
- Teleporter 1.7.10: base placeInPortal now runs 1.7.10's flow (placeInExistingPortal, else makePortal + placeInExistingPortal; not in dim 1), so subclasses that override only the two hooks work. 1.12.2 base already did.
- removeStalePortalLocations: WorldServer.mcc$rememberTeleporter (Forge customTeleporters, bounded 64) + `DimensionHooks1710/1122` tick every 20 ticks over the world's and custom teleporters.
- canRespawnHere / getRespawnDimension: NeoForge `PlayerRespawnPositionEvent` (only when no valid bed): same level when the provider allows, else getRespawnDimension (overworld = native). Dimension type `bed_works` = provider.canRespawnHere (bed explodes natively). 1.7.10 shim default fixed (true except Nether/End).
- findClosestStructure: World.findClosestStructure asks a mod chunk provider that overrides it (ClassValue check), else the modern locator (`mcc$locateStructure`); ChunkProviderServer forwards. /locate stays native (modern structures only).
- recreateStructures 1.7.10: ChunkEvent.Load of non-new chunks queued, drained 8/tick on the server thread under the provider's generation monitor, only when the provider overrides it. 1.12.2: not done (lane replay exists; load-from-disk hook left).
P6
- 1.7.10 IFluidHandler adapter already honours canFill/canDrain/tank info; 1.6.4 ITankContainer already adapted (Liquids164). 1.12.2: isFluidValid also needs IFluidTankProperties.canFill().
- Remaining tank-object members (getFluidAmount, getInfo, ILiquidTank, index fill/drain, canDrain) allowlisted with reasons.

## Server verification (2026-12-13, headless, 1.7.10 with OreSpawn/Aether/Twilight Forest/Caveworld, 1.12.2 with Erebus)

- Respawn without a stored bed: `missingRespawnBlock` is false then, so the hook keys on `getRespawnPosition() == null`. Aether (canRespawnHere false) dies to the overworld, Twilight Forest and OreSpawn dims (true) respawn in place at a safe spot; overworld/Nether/End unchanged. Aether bed explodes (bed_works false), others do not.
- `recreateStructures` on a restarted world: 768 chunks drained, 69 ms in total, worst chunk 30 ms (log line every 128 chunks).
- Erebus 1.12.2: `transferToErebus` from y=100 arrives at y=100 (the #526 height fix is intact). A tank whose `canFill()` is false reports `isFluidValid == false`.
- Caveworld (#485): `World.removeEntity` discarded the player (the portal removes, revives with `isDead = false`, places), now a no-op for players; `World.getSeed` ignored the provider, so Cavenia's data (boss flag) never loaded and `getPossibleCreatures` returned null; vanilla item flattening made Caveworld's postInit (32767 damages per item) take minutes.
