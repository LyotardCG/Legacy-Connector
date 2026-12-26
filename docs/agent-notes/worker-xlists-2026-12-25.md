# Worker xlists, 2026-12-25 (#744, #751)

Offline only: compile and JUnit through `jc.sh`; no gate, server or client run.

## Done
- #744, last checklist: `verify.sh --list` test, `LegacyBlocks.readAs` contract test, Mixin audit inventory. The audit found UniDict's
  `isModLoaded` hook on a class without the method (now `UniDictVillagerTradeGuardMixin`).
- #751 resource reload: served textures, vanilla icon names and post shader results are asked again after a reload.
- Stub ledgers: 62 bundles of open issues read. LWJGL `Timer` and `DungeonHooks.addDungeonLoot` rows are from older builds (both exist now).
  Left: fixed-function GL (`glShadeModel`, `glLight`, `glLightModel`, `glAlphaFunc` outside GUI masks: XyCraft, Hardcore Ender Expansion, CoFH),
  1.4.7 `MinecraftForgeClient.registerRenderContextHandler` (RedPower), a few NEI helpers (`ItemStackMap.wildcard`, `MultiItemRange.add`).

## Client scenarios owed (GitHub, client-scenario.yml; none run)
- `fisk1710-pack-override`: control is the first answer (`served legacyconnector:domain/...`); if the game already has the file, it proves nothing.
- `save-reload-1710`, `save-reload-1122`.
- Already there for #751's 1.16.5 item: `obj1165-models`, `layers1165-player`, `fog1165-exp`, `fog1165-mods`.

## Open #751 points that could still be done offline
- Dec 20 / Dec 22 / Tinkers note reconciliation (maintainer paperwork).
- Fixed-seed worldgen suite (cross-chunk structures, village pieces, dimension re-entry).
