# Coremod gaps worker, 2026-12-12

Branch commits (see git log): player swap slots, entity swap generalisation (1.12.2), Galacticraft 1.12.2 places (gravity living key, rain, helmet damage),
1.7.10 item ray trace place, coremod loader (notch stubs, exit request recorded).

What was stale in the state files (checked against the code before working): the 1.7.10 travel hooks, `World.func_72856_b`, `Entity.func_70070_b`, RotaryCraft's
furnace, INpureCore's logger and the per-version scan filter were all done already; `coremod-sites-1710.md` has a "Round 6" section with what was and was not
done.

Not done and why:
- Server half of the sky-light brightness lookups (Fisk `getSkyBlockTypeBrightness`): client hook class, the modern query is an interface default method.
- CoFH `Container.mergeItemStack`: engine fix (the modern menu does it natively).
- CodeChickenCore/NEI transformers without a CCL jar: needs CCL's `asm` package (see coremod-structural-additions.md).
- Player swap: 1.7.10 `isClientWorld` (shim answers the opposite of the legacy method), 1.12.2 `clonePlayer`/`setPortal` (no local override).
- Non-player swaps: 1.7.10 (no entity type to legacy class table); mobs' hurt and ride (subclass overrides would run their remainder twice).

Design notes: `PlayerSwapRuntime.pending` hands the modern arguments of a dispatch to the shim's super call (portal); `ClassSwaps.NON_PLAYER` keeps the entity
handlers dormant unless a swap names a non-player class.

## Continuation ("coremod improvements" queue, same day)

Done (each its own commit, gate before the last):
- Player swap slots: 1.7.10 `isClientWorld` is now correct in the shim (`!level.isClientSide()`, the legacy meaning: true on the logical server; `EntityAgeable.onLivingUpdate`
  was written against the old inverted answer and is flipped with it) and is the SERVER_WORLD slot; 1.12.2 `copyFrom` (CLONE, `SwapGuard.forward` in `EntityPlayerMP.copyFrom`)
  and `setPortal(BlockPos)` (PORTAL, replays `setAsInsidePortal` with `PlayerSwapRuntime.pending`) are slots.
- 1.7.10 non-player swaps: `VanillaMobViews.legacyClass` is the entity to legacy class table (inverse of the typed view chain), `Entity(World)` adopts the view binding,
  `EntityBridge.create` asks `PlayerSwaps1710.view`, a join listener builds the view; dormant unless `ClassSwaps.NON_PLAYER`. Mob hurt/ride: `PlayerSwapMobHurtMixin` /
  `PlayerSwapMobRideMixin` sit at the head of every vanilla class that overrides `hurt`/`rideTick` (javap of the 1.21.1 classes), so the forward runs the modern method once.
- Galacticraft 1.12.2 client places: fog colour, sky colour, lightmap sun brightness, third-person distance (see Coremods.md, `coremod-sites-1122.md`). Gated only.

Not done and why:
- CodeChickenCore/NEI transformers without a CCL jar: NEI and CCC always ship with/need the CodeChickenLib jar, which puts the real `codechicken.lib.asm` on the coremod
  class path; a clean-room reimplementation of thousands of LGPL lines has no user it would serve. Left as documented.
- Galacticraft orientCamera tail (GL modelview), lightmap colour channels (`getColorRed/Green/Blue`), rain particles, footprints renderer, `getRenderPosY`, `isGrating`,
  `renderLiquidOverlays`: legacy GL / chunk-mesher state, no 1.21.1 place that is not a rewrite of the renderer; untestable without a client.
- Fisk `getSkyBlockTypeBrightness`: the modern query is the `BlockAndTintGetter.getBrightness` interface default (a mixin cannot inject into it; adding an override to
  `Level` would not reach Sodium's own light cache, the standard pack's renderer). Left.
- CoFH `Container.mergeItemStack`: engine fix, the modern menu does it natively.

Server runs (one slot each, own `run-swap`/`run-swap17`):
- Galacticraft 1.12.2 alone with `tools/dev/class-swap-1122-probe.js`: all SWAPTEST lines as in the earlier worker's run (real ServerPlayer view is GCEntityPlayerMP; shift in the air
  keeps the lander, on the ground lets go; move, hurt, spectator, knockback dispatched), no "coremod hook failed", no mixin failure. The run found one defect in this
  session's work, fixed before the last commit: `PlayerSwapMobHurtMixin` named `hurt` without a descriptor and Mixin matched `EnderDragon.hurt(List...)` (fatal at start); the
  inject now has the explicit descriptor and EnderDragon is not a target. The new client places (fog, sky, lightmap, camera) are client mixins/events: not loaded on a server.
- Galacticraft 1.7.10 (GTNH 3.3.13) + GalaxySpace: boots, mobs self test and stop clean; no class swap is recorded for it (it uses PlayerAPI-style hooks), so the 1.7.10 swap
  adapter (isClientWorld slot, non-player swaps) is still exercised only by the compile/gate. GalaxySpace fails its init for missing GTNH libraries (unrelated).
- Not run in a client: fog colour, sky colour, lightmap brightness, camera distance places.
