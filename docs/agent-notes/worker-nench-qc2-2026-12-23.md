# nench, 2026-12-23: quick_check lists, commands from code, step height of upgraded worlds (branch b21-qc2)

Coding only: javac and unit tests, no Gradle, no server, no client.

- `quick_check.py`: `targets` (stand-in-mixin-targets.tsv against the compiled stand-ins), `helper` (helpers of the forward tables exist and have the row's
  descriptor), `check_runtime_resources.py --before-build` (a file a whole-folder copy of build.gradle will bring counts as present; the gate stays strict).
- Commands run by code: both shims looked only into the map of legacy commands, so every command of the game did nothing. Now the game's dispatcher runs them, translated
  (wiki Bridges, "Commands old mods run from code"). The unit tests parse the results with the game's own commands.
- Counted in the local jars (literal lines): 1.12.2 summon 81, setblock with metadata 4; 1.7.10 summon 25. 1.14.4: 37 `give` with a tag (2 jars), 16 `ActiveEffects`;
  1.20.1: 100 particle lines with options (4 jars), 35 stacks in entity data (7 jars).
- Step height: `OldEntityTags.upgradedAttributes`.

## Open

- To see in a game: a Chance Cubes reward (1.7.10 and 1.12.2), a quest with a command reward, a give of a 1.14.4 mod, an upgraded 1.20.1 world with a saved mob.
- Client mods that send a command as chat (`sendChatMessage("/give ...")`): cannot be told from typed text, untouched.
- `getCommandManager().getCommands().get("time")` is still null for commands of the game.
- 1.12.2's own `CommandGive` class (a mod calling it directly) drops damage and tag.
- In-place lanes: a line built with string concatenation is converted only as far as its constant parts are whole; `Fireworks` of a stack becomes custom data.
