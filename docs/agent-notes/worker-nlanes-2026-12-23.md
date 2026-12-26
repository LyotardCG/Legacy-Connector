# The lanes left open by #721 (2026-12-23, branch nlanes)

Coding only: javac against the game with the access transformer applied, and 35 unit tests in 9 classes (all pass); no Gradle, no server, no client.

| Point | Beta 1.7.3 | 1.8.9 to 1.12.2 | 1.13.2, 1.14.4 | 1.15.2 to 1.20.1 |
| --- | --- | --- | --- | --- |
| Mob without a renderer | fixed: nearest base-game class, at the latest the biped | done in #721 | fixed: nearest superclass of the game's | not affected: the old game had no fallback; the layer draws nothing instead of crashing |
| Renderer registered by class | - | - | fixed: the stand-in that draws nothing kept the late renderer out until a resource reload | not affected: registered by type |
| Stack of size 0 as an ingredient | not affected: `RecipesB173.stackIngredient` takes id and damage | fixed for 1.8.9 to 1.10.2; since 1.11 such a stack is empty in the game too | not affected (empty since 1.11) | not affected |
| A mod's own drop call on iron or gold ore | ids as in Beta (the ore block); the block's own drop is the native one | done in #721 | not affected: `getDrops` answers today's loot table, raw metal | not affected, the same call |
| Place in the recipe list | the list is empty, no index to keep | fixed for 1.8.9 to 1.11.2: `set` keeps the place | not affected: recipes have names | not affected |
| Tile entity on a metadata change | fixed: id and other metadata removes and adds the block again; an id over itself changes nothing | fixed: `shouldRefresh` is asked for the same block too | not affected: no metadata | not affected |

- `shouldRefresh`: Forge's default for a mod's tile was "every other state". The layer replaces the tile only when the block makes another class (or none) for the
  new state, as for 1.4.7: a new tile of the same class would lose its state where the mod sends no packet.
- `getRecipeList().add` while a server runs: the snapshot ends with one entry for the modern recipes, so an index taken from `size()` then is one too high. Left alone.
- Evidence for the drops: of 420 jars of 1.14.4, 14 name `Block.getDrops`; the five read (of Botania, Futurepack, Industrial Foregoing, Refined Storage, Lycanites Mobs) hand its answer on or look at
  its kind only. No jars of 1.13.2 and 1.16.5 were at hand to scan.

## Server checks owed

```checks
check: nlanes-1122
suite: mekanism1122
control-log: Loading \d+ legacy mod
reject-log: shouldRefresh.*failed

check: nlanes-189
suite: mc189
control-log: Loading \d+ legacy mod
reject-log: shouldRefresh.*failed

check: nlanes-1102
suite: mc1102
control-log: Loading \d+ legacy mod

check: nlanes-1112
suite: mc1112
control-log: Loading \d+ legacy mod

check: nlanes-b173
suite: b173-redpower
```

On a client: a 1.14.4 mod with mobs (they were invisible before the first F3+T by the code), a Beta mod with a mob that has no renderer, `aether1122-waiting-chest`.
The suite `b173-content` (mods with mobs) covers the Beta mobs better but has no pinned jars.
