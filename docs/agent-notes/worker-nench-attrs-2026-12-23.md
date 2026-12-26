# Old entity data and quick_check (nench, branch b21-attrs, 2026-12-23)

Unit tests and `quick_check.py` only; no server, no client.

## Where mods hand over entity data in an old shape

Counted in the local jars (audit, preflight, structs, issues, 1.14.4, 1.20.1 corpus). "Now" is after this branch.

| Place | Jars found | Before | Now |
|---|---|---|---|
| structure files, mobs of the game | 1.12.2: 6, 1.14.4: 3, 1.16.5: 5, 1.17.1: 4, 1.20.1: 36 | the game's data fixer converts them | same |
| structure files, mobs of mods | 1.12.2: 1, 1.14.4: 3, 1.16.5: 1, 1.17.1: 1, 1.20.1: 28 (1067 places) | nothing: the data fixer skips ids it does not know | `OldEntityTags` |
| the same, `forge:step_height_addition` | 33 jars, 2040 entries | became the game's step height, mostly 0 | taken out |
| spawner entries in structures, mobs of mods | 1.20.1: 2 | shape converted, attributes not | `OldEntityTags` |
| JSON files a mod reads itself | Futurepack 1.14.4, Apotheosis 1.16.5, Dungeon Now Loading 1.20.1 | nothing | `OldEntityTags` |
| functions (`summon`, `data merge`) | 1.14.4: 1, 1.20.1: 5, AlienEvo | one attribute with an unquoted name, effect 14 | all |
| code: an entity tag with `Attributes` | Mutant Monsters 1.20.1 | the old mob's attributes won | the mod's win |
| spawner code | 1.7.10, 1.12.2 | own converters | same |
| `AttributeModifiers` on stacks | all | `ItemTagKeys` (1.13.2 on), `PlainItemData`, `ItemTags1122` | same |

One place reads them all: `Entity.load` (`EntityOldTagsMixin`), from a copy, with the present keys beside the old ones. A tag with none of the old keys is passed on as the
same object. It is keyed by the shape, not by the mod: a modern mod's tag has it only if that mod writes the old shape too.

## Open

- EnderIO's soul vial (1.7.10 and 1.12.2, ten jars) reads `Attributes` from a saved mob for its tooltip and finds the present key only: no maximum health there.
- Commands in the 1.7.10 and 1.12.2 syntax run by code (Chance Cubes' Herobrine: `/summon Zombie ...`): no translation of game commands found; not looked at further.
- A mob an upgraded 1.20.1 world saved with `forge:step_height_addition` gets that value as its step height through the alias in `ForgeIds1201`.
- Attribute modifiers in a 1.7.10 spawner entry are dropped (no local jar has one).

## quick_check

- `compile too`: unchanged tests that use a class whose declarations changed (15 for the 181 changed files of batch 21).
- `lambda`: a lambda for an interface of ours that is not functional any more. An argument is reported only when all overloads agree.
- 40 to 47 s for all of batch 21 while other jobs ran, 14 s for this branch.

## Checks owed

Server: a structure with mobs of a mod (Kobolds 1.16.5 or Goety 1.20.1), then `/data get entity` on one: `attributes` as in the file. Client: a mob from a structure walks up a
slab; Apotheosis' brutal spawner on 1.16.5 makes mobs with more health; a creeper that turns into a mutant one keeps the mutant's health.
