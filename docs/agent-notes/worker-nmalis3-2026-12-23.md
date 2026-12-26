# Worker nmalis3, 2026-12-23: background event, vanilla command classes, old `/give` lines

Branch `b21-nmalis3`, from batch 21 `3647d200ef`. Coding only. The last plain javac run stopped on classes missing
from an old class path (none of its errors named a line of this change), so nothing here is compiled to the end and no unit test ran; no server or client.

## Was it still open?

| gap | state before |
|---|---|
| background event, 1.13.2 to 1.20.1 | open for every screen but plain menus: NeoForge 21.1 has the event, but only `Screen.renderBackground` posts it |
| background event, 1.12.2 | done for containers, open for books, signs, command blocks |
| `DrawScreenEvent.Pre`, 1.7.10 | open: the class was there, nothing posted it (Forge 1.7.10 has no background event) |
| `CommandGive` and others called directly | open: damage and tag dropped, run as the server; most other vanilla command classes were synthesized stubs |
| `getCommands().get("give")`, 1.7.10 and 1.12.2 | open: null |
| `getRoot().getChild("give")`, 1.13.2 to 1.20.1 | not affected (the game's own dispatcher) |
| a "/" line sent as chat | closed already in all lanes; its old arguments were open |

## Notes

- The layer's event is a class of its own (`ContainerBackgrounds.Drawn`), so modern mods hear nothing new. In-place mods get a real
  `ScreenEvent.BackgroundRendered` handed over in their priority; other listeners of the bus do not see that object.
- A modern screen that draws the gradient and then the plain background in one frame gives legacy listeners both.
- Direct `execute` runs with permission level 2 or the command's own, whichever is higher. `CommandKill` of 1.7.10 ignores arguments, as it did.
- Not done: 1.12.2's `CommandEvent` for the game's own commands (1.7.10 has it); the protected helpers of `CommandScoreboard`; `testfor` and
  the like into `execute if`; numeric ids of mods' own enchantments in 1.7.10 lines.
