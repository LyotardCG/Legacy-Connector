# ntc3, fifth round: potion fluids in JEI, eyes in a fluid, Ctrl pick, helmet overlays (2026-12-22)

Branch `b21-ntc3b`. Compiled with javac, unit tests and offline link checks as named below. Nothing ran in a game or on a server.

## #311: which Thermal recipes count as a use of a plain potion fluid

Read from the bytecode of the reporter's versions (Expansion 5.5.7.1, Foundation 2.6.7.1, Innovation 0.3.6.1, Dynamics 2.5.6.1, Cultivation 0.3.6.1).

- **None is a real use.** 3326ac1482 would still have kept the plain fluids: the Fluid Transposer has one recipe per tank item (reservoir, phial, hypoinfuser, quiver, watering
  can, ...) and one for all florbs, whose slots cycle through every registered fluid. The other fluids counted as other ingredients. b732e0e52e judges both sides apart.
- Bottle, splash, lingering and tipped arrow fills, the Refinery and the Imbuer use tagged potion fluids only (they skip the empty type). The hidden stack has a subtype of its own,
  so these stay.
- Innovation's potion crafting recipe has no fluid ingredient; Innovation and Cultivation have no JEI plugin; Dynamics' only category is covers.
- JEI 19.27.0.340 has every method used. The reporter runs 19.76.1.484, which was not read.
- Limit: a recipe that takes several fluids and a container and gives a container back is taken for a fill page, even if another item is among its outputs.

## Ctrl and pick block

1.12.2 only: vanilla got it with 1.8. The placing half (`ItemBlock.setTileEntityNBT`) existed. One local jar calls `Minecraft.storeTEInStack` itself.

## Unresolved and stubbed members, by number of mods

Source: the stored link results of 2026-12-13 over the local jars, less what the shim has now. No vanilla, Forge or FML member is named by more than five mod families, most by one.
Done: `renderHelmetOverlay` (never called in any lane up to 1.16.5), `RenderLiving.canRenderName`, `FMLServerHandler.getSavesDirectory`, `Sys.is64Bit`, `displayGUIWorkbench`,
`getGameProfiles`; 1.12.2 `setPermissionLevel`, `renderMob`, `setDrinkingPotion`.

Left:
- Harmless as they are: `isSnooperEnabled` (false), `RenderGlobal.onEntityCreate/Destroy` (empty in 1.7.10 too), `getSigningCertificate`, `NetworkDispatcher.get` (null, its callers check).
- 1.12.2, two families each: `LanServerDetector$LanServerList`, `Minecraft.getFrameTimer` and the subtitle fields (a library's HUD elements), `KeyBindingMap.map` (mixins of key mods),
  `B3DLoader.INSTANCE`.
- 1.12.2, one family each: packet getters (a server client mod), `RenderChunk`/`VisGraph` internals.
- 1.7.10: `ServerData` from and to NBT, `EntityClientPlayerMP.closeScreenNoPacket/sendHorseInteraction`, `RenderManager.getDistanceToCamera`, the lists of the resource pack screen.

## Lanes of the helmet overlay

1.7.10 and 1.12.2 families 6c5b84c218, 1.13.2 to 1.16.5 db75d950fa. From 1.17 the mod overrides the extension's own method, which NeoForge still calls with the same five arguments.
Which old Forge first had the hook (1.4.7 to 1.6.4) was not looked up; a jar without it is unaffected.

## In a client

- 1.12.2: Thermal with JEI: no plain "Potion" fluids in the item list, potion bottle fills still shown.
- A gas mask, sonar goggles or sensor glasses (1.7.10) draw over the view in first person and not with F1; GregTech helmets (1.12.2).
- Custom NPCs (1.7.10) show their names.
- 1.12.2, creative: Ctrl and pick on a filled chest-like block, place it: the contents come along.
- A spawner minecart (1.12.2) shows its mob.

## Server checks owed

```checks
check: ntc3-saves-directory
jar: 1.7.10 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-audit/1.7.10/IGW-Mod-1.7.10-1.1.12-34-universal.jar
jar: 1.7.10 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-audit/1.7.10/BluePower-1.7.10-0.2.954-universal.jar
jar: 1.7.10 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-audit/1.7.10/extrautilities-1.2.12.jar
expect: mods_failed == 0
reject-log: (VerifyError|NoClassDefFoundError|NoSuchMethodError)
control-log: Loading \d+ legacy mod
```
