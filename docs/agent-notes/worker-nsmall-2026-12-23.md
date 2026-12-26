# Leftovers of #732 and #733 (branch worktree-agent-adac8f7d343c54f04)

Nothing here ran in a game. Compiled with javac against old class folders, tests with a standalone JUnit runner; no gate, no Gradle.

- 1.5.2 textures: `Assets1710.partIcon`, `classTexture152`, `legacy/1.5.2/texture-renames.txt` (made by comparing the pixels of the 1.5.2 and 1.7.10
  client jars). Left out: dye and skull item classes, whose 1.5.2 constants a mod rarely inherits; `BlockFurnace`, `BlockDispenser`, `BlockGrass` and
  the like have no constant textures in the shim for any version.
- Tick callbacks: `core/LegacyTickTurns` is the one place that puts a tick call off while the mod generates. `run` keeps the call, `runNow` refuses it
  (Beta: the call needs the player and frame of the moment).
- Beta armour: `ArmorMaterialsB173.ownTexture`, asked at draw time.
- `S34PacketMaps`: `bridge/Maps1710`, channel `mcc|map1710`. Item frames: 1.6.4 and 1.7.10 compare with the vanilla map item (read in the client
  bytecode; Forge's patches do not change it), so a mod's map was a flat item there too. No fix needed.
- Unpacked mod in `mods/`: `DirectoryMods.packUnpacked`.
- `getLoadedChunk` (1.12.2) is null on the server thread for a chunk that is still being generated although its Load event went out early. That differs
  from 1.12.2, but the chunk is a worker's then and must not be handed out, and no wrong result of it is known. While populating, the four chunks 1.12.2
  had are answered. Not changed.

Watch for: tick handlers of 1.3.2 to 1.6.4 mods with an own dimension running a few ticks late while chunks generate; leather-type armour of 1.7.10 mods
now has the overlay pass.

## Server checks owed

```checks
check: nsmall-152
suite: fam152mfr
expect: mods_failed == 0
expect: crash_reports == 0
control: blocks_ok > 0
```

## Client checks owed

- A 1.5.2 bow without own pulling icons, drawn (`advgenetics164-bow-static` is the 1.6.4 counterpart); leather-type armour, spawn eggs and potions of a mod.
- Beta armour with `IArmorTextureProvider`, worn.
- A 1.7.10 mod map that sends `S34PacketMaps` itself, in hand.
- A 1.5.2 zip unpacked into `mods/`: the start screen names the folders, the mod loads.
