# Worker notes: audit package R1, tile entity / container / extended-state plumbing (2026-12-13)

Most tile entity hooks of the brief (canUpdate, shouldRefresh, onChunkUnload, invalidate/validate/onLoad, receiveClientEvent, update packets,
updateContainingBlockInfo) are already forwarded by `Legacy1122BlockEntity` / `LegacyBlockEntity` and are not in the audit lists; the open R1
members were these.

| Member | Result |
|---|---|
| 1.7.10 `Container.putStackInSlot` / `putStacksInSlots` | FIXED: `LegacyMenu.setItem` / `initializeContents` (client, server packets) call the mod's override (`LegacyHosts.overrides`, cached per class); shim `putStacksInSlots` now loops through `putStackInSlot` as vanilla did. The shim base stores into the slot and never returns to the menu: no loop. State id kept in step. |
| 1.12.2 `Container.putStackInSlot`, `setAll` | FIXED: `LegacyMenu1122.setItem` / `initializeContents`, same pattern (per-class `ClassValue` of override flags). |
| 1.12.2 `Container.canDragIntoSlot`, `canMergeSlot` | FIXED: `LegacyMenu1122.canDragTo` / `canTakeItemForPickAll` (1.7.10 already did this). |
| 1.12.2 `Slot.isSameInventory` | FIXED: `LegacySlot1122.isSameInventory` forwards between legacy slots. |
| 1.12.2 `Slot.getBackgroundSprite` / `getBackgroundLocation` | FIXED, client only, unverified: `LegacySlot1122.getNoItemIcon` asks the mod's override (sprite icon name, atlas). |
| 1.12.2 `TileEntity.setWorldCreate` | FIXED: `TileEntity.create` and `TileEntityBridge1122.createAndLoad` call it before `readFromNBT` (vanilla `TileEntity.create`). |
| 1.12.2 `IWorldEventListener` (onEntityAdded/Removed, notifyLightSet, markBlockRangeForRenderUpdate, sendBlockBreakProgress, playRecord, playSoundToAllNearExcept, broadcastSound) | FIXED for the shim World API paths (listener loops added) and entity add/remove from the host join/leave events (`EventBridge1122.worldListenerEntity`, only when the level's view exists and has listeners). Native block-break progress, light and sounds from non-legacy sources do not reach listeners (LEFT). |
| 1.12.2 `IUnlistedProperty.getName/getType/isValid/valueToString` | BENIGN: `getExtendedState` is called by `Models1122`; values are read by property identity from the mod's own model code. The metadata is only used by Forge for registration and validation. |
| `Slot.onCrafting(ItemStack)` (both) | BENIGN: vanilla `Slot` calls it only from `onSlotChange` and the crafting-result slots, which the shim has. |
| 1.7.10 `Container.retrySlotClick`, `getSlotFromInventory`, 1.12.2 `TileEntity.getDisplayName`, `hasFastRenderer`, `canRenderBreaking`, `rotate`, `mirror` | LEFT: no vanilla-1.21 route found in this pass (rendering, structure placement). |

## Verification (2026-12-13, after merging master with NeoForge 21.1.268)

Audit (`checkLegacyMod -PcheckJson`, override-never-called findings of these members; before = sweep JSON, after = this branch):
AE2 rv6 (canDragIntoSlot 1, putStackInSlot 1, getBackgroundLocation 1, getBackgroundSprite 1, isSameInventory 2, Slot.onCrafting 1) -> 0;
Charset Lib (setWorldCreate 1, IWorldEventListener 8) -> 0; Thaumcraft (putStackInSlot 1, onCrafting 1, setWorldCreate 1) -> 0;
Botania r1.10 (setAll 1) -> 0; AE2 rv3 (putStackInSlot 1, putStacksInSlots 1, onCrafting 1) -> 0; AgriCraft (putStackInSlot 1) -> 0;
EnderIO 1.7.10 (putStackInSlot 1, putStacksInSlots 1, onCrafting 1) -> 0. (onCrafting is allowlisted, the rest is now called by the layer.)

Server probes: `tools/dev/server-scripts/r1-1122-probe.js`, `r1-1710-probe.js` (run-r1-* dirs, ports 25961/25962). Results in the report.
