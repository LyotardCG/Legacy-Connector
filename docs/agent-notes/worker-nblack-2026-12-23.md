# Black world and hang in the frustum search (nightly 709), 2026-12-23

Cause NOT found. `client/CameraWatch` logs the wrong number at the next run (logger `LegacyConnector/Camera`).

## Ruled out by reading (first person, no portal)

- LucraftCore `CameraSetup` (scale by 1 / size): no legacy frame is open there, `RenderContext.pose()` is null and the GL calls do nothing. (So a shrunk player's view is not scaled: a gap of its own.)
- LucraftCore karma, SpeedsterHeroes `CameraSetup`, HeroesExpansion `FOVModifier`: do nothing without the effect, the ability or the bow.
- 1.12.2 coremod camera places: answers are checked for finite numbers. PymTech's coremod is sound only.
- PortalMod `getProjectionMatrix` hook: the same formula as the game's. NEW since nightly 663 (dropped there, applied in 709, e20861fbec).
- `PortalCamera` calling `Camera.setup`: the nested event is stopped by `LoadGuard1201`.

## Not checked

- AdvancedRocketry 2.0.0-17 and IronMan beta 1.2.6: jars not here (2.1.4-9 was read instead of the first).
- PortalMod third person: `EulerConverter` runs there also without a portal.
- Nightly 709 log: the first try did not hang (it ticked and paused), so its culling frustum was good. A NaN in `player.bob` (from a NaN movement)
  would do exactly that: it reaches the drawing matrix, not the culling one.

## Client checks owed

- The reported mod set: join a world, look for `LegacyConnector/Camera` in the log.
- Probe: `Java.type('org.kylebeep.legacyconnector.client.CameraWatch').describe()`.
