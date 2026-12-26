# Worker nretest, 2026-12-23: #721, the open lanes

Branch `b21-n721b` from c999f958e3. Unit tests only; nothing was run in a game.

- **Old game files by class path.** Scan of the local jars of Beta 1.7.3 to 1.12.2 for constant names given to `getResource`/`getResourceAsStream`. New in
  `ResourceCompat`: `/terrain.png`, `/gui/items.png` (put together from single textures), `/pack.png`, `/font.txt`, `/title/win.txt`, `/gui/unknown_pack.png`,
  `/lang/en_US.lang`; `assets/minecraft/textures/font/*.png` has its old clear pixels. Still null: `/misc/dial.png` (the clock's dial is only in the item frames),
  `/achievement/map.txt`, `/title/credits.txt` (another format), `/gui/crash_logo.png`, `/lang/stats_US.lang`, `/lang/languages.txt` and other languages. In the
  local jars only copies of game classes (Aether 1.0, OptiFine, the Forge jars) read these.
- **Loot modifiers of 1.14.4 to 1.16.5** see iron and gold ore as the ore itself (`OldOreDrops.through`, `LootModifierOldOreDropsMixin`).
- **1.13.2 `HarvestDropsEvent`** was never posted; Forge 25 did post it (`LegacyHarvestDrops1132`).
- **In-place ores.** The stone ore of each pair is in `c:ores`; machines, samples and plants named "ore" get no deepslate form. Open: a 1.13.2 ore has no loot
  table (its drops are code), so its deepslate form drops itself, not the gem.
- **Beta.** Vanilla blocks answer `idDropped`/`quantityDropped`/`damageDropped` as Beta did (`VanillaDropsB173`).
- **Silent writes in 1.13.2** needed nothing: `setBlockState` with flags passes the 1.18.2 stage's row (`WorldMembers1182.setBlock`), the other forms use flags 3.
  Forge recorded block changes during item use in these versions as NeoForge does.
- **Other changed drops.** Handlers and `getDrops` callers of the local 1.5.2 to 1.12.2 jars that name flint, gravel, seeds, apples, sticks, dyes, melon, coal, nether
  wart: each gets the old name and damage from the flattening table (`VanillaFlatteningTest.todaysDropsHaveTheirOldNameAndDamage`). One difference is left as it
  is: 1.7.10's dead bush dropped nothing, today's drops sticks, so Et Futurum's own "sticks from dead bushes" come on top.

## Server checks owed

```checks
check: nretest-721c-1132
jar: 1.13.2 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-a044ba463824daba1/test-mods-1132/xcraft-2.2.0-forge+1.13.2.jar
expect: mods_failed == 0
reject-log: LegacyHarvestDrops1132

check: nretest-721c-1165
jar: 1.16.5 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-a7d38a779570e6693/test-mods-1165/top/curios-forge-1.16.5-4.1.0.0.jar
expect: mods_failed == 0
reject-log: LootModifierOldOreDropsMixin
```
