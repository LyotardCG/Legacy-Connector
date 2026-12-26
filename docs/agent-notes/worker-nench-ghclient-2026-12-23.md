# Client scenarios on GitHub's runners, round 2 (nench, 2026-12-23, branch b21-ghclient)

How it works: `docs/wiki/Development.md`, "Client scenarios on GitHub's runners". Nothing below has run in a client. The scenarios passed the offline checkers
(`client.py check`, `ci_client.py --check`), their JavaScript parses, and ids, class and method names were read from the mods' jars.

Pinned: 242 scenarios. Group `new`: 57 scenarios in 45 clients. Version words: 1.20.1 68 clients, 1.12.2 38, 1.19.2 29, 1.16.5 26, 1.7.10 18, 1.18.2 11.

## "Owed in a client": what has a scenario now

| Owed | Scenario | What decides |
|---|---|---|
| A generated mod's portal | `infinitevoid1201-portal` (MCreator, 1.20.1), `divinerpg1165-portal` (own teleporter) | dimension, one player, inventory once, back at the same portal |
| Travel to the End by a mod's code | `chancecubes1122-end-travel` (`changeDimension`, `transferPlayerToDimension`) | dimension, platform, inventory |
| Command reward | `chancecubes1122-commands` | names, sizes, passengers, effects of what was summoned; weather |
| Old sound name, old chest picture | `elevator1122-old-names` | the sound event asked for; pixels of the picture |
| Mount under water | `alexsmobs1165-rider-water`, `aether1122-rider-water` | rider falls off; an iron golem keeps its rider |
| Helmet overlay | `gc1122-sensor-overlay` | corners of the screen; the ring and the text need a picture |
| 1.14.4 drawing after the level | `botania1144-world-last` | where on the screen the outline is, for three view directions |
| First Fabric start (round 1 of this branch) | `fabric1201-start`, `fabric1201-start-alone` | mods loaded, blocks, items and recipes registered, models, block entities and their renderers, texture used |

The two pixel scenarios and the sizes 1.12.2 slimes get carry numbers worked out on paper: if one fails narrowly, look at the printed answer before the layer.

## Not possible there

Not on Modrinth for the version needed: Twilight Forest, Betweenlands, CoFH and Thermal for 1.12.2, Thaumcraft, Baubles, Malisis, Galacticraft 1.7.10, Atum 1.12.2.
So `betweenlands316-*`, `thermal1122-jei-placeholders` and `twilight1182-soil-patches` of the contributor's branch are not in this branch; his other four are.
Scenarios with `data:` lines stay out as well.

PlusTiC 9.2.1 and RedPower 2 are on Modrinth only as uploads under projects with few downloads; the hash pins the file, not who made it.
