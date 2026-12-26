# Worker nmalis, 2026-12-22: #666 (Galacticraft Legacy), #667 (MalisisDoors)

Not compiled by this worker: the build turn was cancelled in favour of the lead's batch17 gate.

Diagnosed from the mods' code, the reporters' logs and pictures. No game server and no game client was run.

| Point | Cause | Fix | 1.7.10 (and hosted 1.0 to 1.7.2) | 1.12.2 (and hosted 1.8.9 to 1.11.2) | Beta | in-place 1.14.4 to 1.20.1 |
|---|---|---|---|---|---|---|
| #666 planet screen counts 0 of an item the player has | a mod's client player class, swapped in through `AbstractClientPlayer(World, GameProfile)`, was tied to an empty stand-in player, so its inventory, abilities and food were not the player's | the constructor takes the viewed player | fixed | not affected: `Entity(World)` takes the view, inventory is read from the current player | not affected: no such view | not affected: the game's own classes |
| #666 planet screen scrolls by itself | the per-tick `handleInput()` of a screen was never called; the mod's override sets the scroll distance back to 0 there | hosts call it before `updateScreen()`, and a plain screen that overrides it gets its mouse events inside it, once a tick, as in the original; old wheel turns are dropped when a screen opens over the game | fixed | fixed (`handleInput`; its `Mouse` shares the 1.7.10 wheel) | fixed (`tickInput`) | not affected: modern input callbacks |
| #667 "Create door" does nothing | the client ignored `player.openContainer = container`, and the client closed the server's container when no container screen existed yet; the messages of the mod then named a wrong window id | the assignment makes a real client menu; the server's id waits up to 40 ticks for it; the server asks a container without a listener for changes each tick | fixed | fixed (assignment; the wait existed) | not affected: opens real menus on the server, plain field | not affected: the game's own menus |
| #667 item jumps back into the slot | a mouse movement in the same frame as a click was read as that click again | the event being dispatched is the one read | fixed | not affected: own event state | not affected: no held click | not affected |
| #667 mixed block shows one material when placed | (1) most probable for the picture: the block taken in the mixer existed only on the client (row above), the server placed the planks it had; (2) a renderer that keeps `Tessellator.instance` in a field drew into the render thread's object from the chunk mesh threads, its quads were lost | (1) row above; (2) a kept instance draws into the calling thread's own | fixed | not affected: no block drawing through a kept Tessellator on mesh threads | not affected: capture is static and per thread | not affected |

Limits:

- Part (1) of the mixed block is inferred from the picture (ordinary planks with ordinary shading) and the code, not reproduced.
- The door factory of the mod itself also needs a movement type and a sound type chosen in its first tab before it creates a door; both are empty in the reporter's picture.
- `ManualOpenWait` moved from `v1_12_2/client` to `core/client`; both versions use it.

If a point still fails, ask the player for `latest.log` of the session (for the mixed block the lines with `LegacyConnector/ISBRH`).

The player's answer of 19:45 (#666):

- Creative: the screen asks the client player (`capabilities.isCreativeMode`) before it sends anything, and that player was the empty stand-in, so the
  answer was no. Same cause as the count of 0; the server's player class was already tied to the real player.
- Panning: the mod adds the scroll distance to the map position in every frame and clears it in `handleInput()`. Without that call every drag added a
  speed that never went away, also a click with a small movement. Position scale and first click are right (the first movement only stores the position).
- The video was downloaded but not viewed (no decoder on this machine).
- Container screens that override `handleInput()` still get mouse events at once, not in the tick.

## The rusty hatch (#667): d406e75680 and 0f07b7dd52 joined

- Same two defects, two implementations. Kept: d406e75680 (the server sends what a click writes without flag 2; a selection box that leaves its cell is hit
  and outlined whole), because its author ran it in a client (12 of 12 cells on both sides) and other players get the cells too. Removed:
  `ClientPrediction.wrote` and `LegacyBlockCore.cellOfHit` of 0f07b7dd52. Kept from there: the 1.12.2 write path for tile entity states, now also sent, and
  the 1.12.2 shape sampling.
- The server send covers clicks on a block (`ClickAim`), not silent writes while breaking a block or using an item in the air; the removed one covered
  every write the client predicted. No mod is known to need it.
- Not related to the double click fix (4675da7d0b): that one is about mouse events in screens.
- Door Factory, Block Mixer and mixed block write with flags 2 or 3, so silent writes are not their cause; only the multi-block cells use flag 1.
- ece38309f9 (picked): a click on a larger box names the cell the look meets it in, else the server refuses it. 1.12.2 had the same defect for a
  `getBoundingBox` larger than its cell and has the rule now (`core/WholeBox`, shared); its blocks with their own ray trace are cut to their cell already.
  Beta had it for a block with its own selection box and has the rule too. 1.13.2 to 1.17.1: real, their servers had no such check
  (`core/FarClicks`, batch 21); 1.18.2, 1.19.2 and 1.20.1: not affected, their own servers refused such a click.
- 1.12.2 boxes of several cells are sampled per cell (own ray trace), so the outline there is still per cell. Beta sends every write. 1.14.4 to 1.18.2: open, not checked further.

## In a client (lead or reporter)

- #666: rocket or creative planet screen: counts of the items in the hotbar; drag the map once, let go: it stands still.
- #667: Door Factory: fill all slots, choose movement and sound, "Create door"; pick items up while moving the mouse; mix two blocks, take the result, place it: both materials are blended.
- A container mod opened by hand (for example the IC2 BatBox): first values still show.

## Server checks owed

```checks
check: nmalis door and planet mods still load
jar: 1.7.10 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-issues/667/malisiscore-1.7.10-0.14.3.jar
jar: 1.7.10 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-issues/667/malisisdoors-1.7.10-1.13.2.jar
jar: 1.7.10 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-issues/666/Galacticraft-1.7-3.0.12.504.jar
expect: mods_failed == 0
expect: verify_errors == 0
```
