# Worker nretest, 2026-12-23: #721 (Thaumcraft 3.0.3 for 1.4.7), second retest

Branch `b21-n721` from 3ea32e158e. Read from the mod's bytecode, the reporter's log and NeoForge's code; nothing was run in a game.

- **Crash on a recipe click.** The mod's copy of the font renderer reads `/font/glyph_sizes.bin` by `Class.getResourceAsStream`; the layer had the file only as a
  pack resource. `ResourceCompat` now answers old game paths (root names up to 1.5.2, `assets/minecraft/...` from 1.6 on) from the client's files and the
  rebuilt unicode pages, for `Class` and `ClassLoader`, streams and URLs. Not covered: Beta's `/font.txt`; a 1.6+ mod that reads
  `assets/minecraft/textures/font/ascii.png` by class loader still gets today's picture (white where transparent) because the file is on the class path.
- **Ghost logs.** While an item is used on a block NeoForge records the server's block changes and forgets them, clients untold, when the use answers "pass".
  The axe does its work and returns false. Items of versions before 1.7 (Forge did not record then) get their changes carried out in full (`CapturedUse`); every
  other lane that writes through `ClickAim.wrote` (1.7.10, 1.12.2 family, 1.14.4 to 1.18.2) at least sends the blocks.
- **Native clusters.** `Block.getDrops` showed raw iron and raw gold; it now shows the ore block (`OldOreDrops`), as does `HarvestDropsEvent` in 1.7.10 and
  1.12.2, where an untouched one turns back into raw metal. `Block.getDrops` also honours the Fortune level (it was ignored), and the 1.7.10 event says Fortune
  and Silk Touch. 1.12.2's `Block.getDrops` had the old drops already.
- **Deepslate forms and tags.** An ore with a renderer of its own that answers `renderAsNormalBlock` false was not taken for a full cube, so it had no
  deepslate form; an ore the mod never put in the ore dictionary had no tag. The opaque cube decides now, and every ore with a deepslate item is in `c:ores` and
  `c:ores_in_ground/*`. No metal tag (`c:ores/<name>`) is guessed. Chunks that exist keep their stone ores.

## Server checks owed

```checks
check: nretest-721b
jar: 1.4.7 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-a258062ee099daff8/test-mods-i721/dl/Thaumcraft.zip
expect: mods_failed == 0
expect-log: 1\.7\.10 deepslate ore items: [1-9]
reject-log: No deepslate variant for
```
