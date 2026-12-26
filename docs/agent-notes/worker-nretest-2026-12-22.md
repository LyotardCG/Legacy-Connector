# Worker nretest, 2026-12-22 (player retest of nightly 658: #714, #703, #707, #665, #706, #667)

Nothing here was seen in a client or run on a server; causes come from the code, the mods' bytecode, the reporter's log, pictures and video.

- #714: 1.8-1.14.4 drew every item model blended (`BlendedBlockItems1122`, the contributor's 0d610b0123, seen in a client by him; 1.13.2/1.14.4 added here).
- #703: model texture coordinates past 16 are cut, 1.12.2 family (`ModelUv1122`); a painting entity made without a world is drawn: 1.12.2 family `PaintingDraw1122`
  (both 0d610b0123, seen in a client by the contributor), 1.7.10 family `PaintingQuads` (mine, not seen).
- #707: the contributor's `CellLight` (seen in a client by him) replaces my own fix; added here: Beta 1.7.3 blocks, whose captured quads can leave the cell too.
- #665: items over a vanilla class the shim lacks claim their numeric id (1.0-1.6.4); `setItem` on a used-up stack reaches the slot (1.0-1.11.2); 1.4.7 stacks
  a GUI changed on the client are sent when it closes (`SharedStacks147`, single-player creative). Grey chalk dust is what 1.4.7 did too.
- #706: models registered per metadata for values no creative tab lists are chosen per stack (`ModelLoader.mcc$unlistedModels`, 0d610b0123). 1.7.10 picks icons by damage already.
- #667: a client write without the "send to clients" flag stays (`core/ClickAim.wrote`); a multiblock's shared box is outlined and hit whole (`LegacyBlockCore.wholeSelection`): d406e75680 and 43a5ea76f3, see `worker-nmalis-2026-12-22.md`.

## 1.7.10 behaviour, not a defect (#667)

The rusty hatch refuses block tops and bottoms (`canPlaceBlockOnSide`: sides 0 and 1 answer false). `onBlockPlaced` adds 8 for `hitY > 0.5`, and
`onBlockPlacedBy` puts the 2 x 2 x 3 cells upwards then, and with the clicked cell on top (two cells below it) otherwise. In a hole one block deep only a click on
the upper half of the side fits; the lower half finds ground and places nothing.

## Second round: the other versions

- Silent block writes of a click (`ClickAim.predicted`, `WorldMembers1182.setBlock`): 1.13.2-1.18.2 fixed. 1.19.2 and 1.20.1 predicted themselves.
- Model coordinates past 16: 1.14.4-1.20.1 read the neighbouring sprite in their own games too (`TextureAtlasSprite.getU` without a limit): unchanged.
- Vanilla entities made without a world are drawn through one of the game's (`DrawOnlyEntities`), 1.7.10 and 1.12.2 families.
- `SharedStacks147` covers 1.3.2 already: its bytecode shares the stack the same way and its mods are hosted as 1.4.7.
- `ItemFirework`/`ItemFireworkCharge` are real shim classes (1.7.10 and 1.12.2 families); a rocket entity of a 1.7.10 mod is the game's rocket.

## Open

- 1.2.5 and older had one world: stacks a GUI writes in survival were shared too. Done 2026-12-22 by worker n11 (`SharedStacks125`), not run in a game.
- Entities made without a world: held items, armour and the 1.7.10 head and body turn are not carried over. Beta not checked.
- 1.14.4: a painting made without a world (today's `Painting` needs a level).
- The see-through texel scan (`BlendedBlockItems1122`) reads the sprites of every cutout block item when models are baked; its time was not measured.

## To look at in a client

- #706: Paint This, brush on a palette colour: the tip shows it. #703: feet, painting item. #707: tall model in the open. #714: stained glass items.
- #667: hatch in a 2 x 2 hole, click the upper half of a side: no cube outline above the lid, still so after clicking around and after rejoining.
- #665: customised rocket and star appear in the result slot; the written paper glints; changes made in the GUI stay in creative. The star shows the colour of its dyes, the rocket flies and explodes.
- A 1.14.4 mod's stained glass items; item frames, boats and mobs a mod's screen draws without a world.

## Server checks owed

Jars are in the gitignored `test-mods-nretest/` of this worktree (from the issues' attachments).

`nretest-mc189`: the suite's line `buildcraft-7.2.8` matches `buildcraft-7.2.8-builders.jar` first when the module jars lie beside `buildcraft-7.2.8.jar`.
The batch 17 run used that wrong jar, and its missing BuildCraft Core was the only failure. The check needs the whole `buildcraft-7.2.8.jar`.

```checks
check: nretest-malisis-loads
jar: 1.7.10 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-a584a306d919a0e02/test-mods-nretest/malisiscore-1.7.10-0.14.3.jar
jar: 1.7.10 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-a584a306d919a0e02/test-mods-nretest/malisisdoors-1.7.10-1.13.2.jar
expect: mods_failed == 0

check: nretest-paintthis-loads
jar: 1.8.9 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-a584a306d919a0e02/test-mods-nretest/paintthis-0.0.3-1.8.9.jar
expect: mods_failed == 0

check: nretest-mc189
suite: mc189
expect: mods_failed == 0

check: nretest-fam147tf
suite: fam147tf
expect: mods_failed == 0
```
