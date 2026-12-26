# More suites and a client pilot for GitHub's runners (nench, 2026-12-23, branch b21-ghsuites2)

Continues `worker-nench-ghsuites-2026-12-23.md`. Nothing here ran in a game: jars downloaded and hash checked, picks, headers, verdicts and scripts' presence tested offline.

## Suites `owed-*` (input `owed` runs them all)

| Suite | Answers | Differs from the note |
|---|---|---|
| owed-void-generators | n307 end-void, divinerpg-1710 | AutoRegLib instead of Chickens (only brings the 1.12.2 layer up) |
| owed-denied-kinds | n307 denied-kinds | same jars |
| owed-decoration1710 | n307 flowers-1710 | Baubles Expanded for Baubles |
| owed-surface1122 | n307 surface-1122 | same jars |
| owed-sweep1122 | nench-b21 weapon sweep | same jar |
| owed-item-data | nfork item-data-round | same script, two small carrier mods |
| owed-solidity1144 | n1144's text on `solid1144` with its script | same jars |
| owed-codechicken1710 | ntc3 lwjgl2-classes; lanes-smoke-1710 in part | CodeChickenLib 1.1.7 (unofficial), Baubles Expanded; no Thaumcraft |
| owed-etfuturum1710 | ntc3-1710-shim, the `LivingPackSizeEvent` half | no Farseek, so `StartupQuery` stays open |
| owed-libraries1122 | contained-deps-load; lanes-smoke-1122 in part | EnderCore 0.5.78 for 0.5.76; no Botania, Baubles, Redstone Flux, CoFH Core |
| owed-lanes1165 | lanes-1165 in part | newer builds of 4 of the 8 mods |
| owed-factorization152 | nold-factorization in part: loads, field found | alone; the content counts of `old152c` stay open |
| owed-hooks1102 | n714-old-hooks-mc1102 in part | no MCMultiPart |
| owed-old152 | n11 old152a in part | no bcmod |
| owed-launch-versions | ntest launch-versions in part | other small mods for 1.6.4, 1.10.2, 1.16.5, 1.20.1; no 1.2.5, 1.3.2, Beta |
| owed-mixinbooter1122 | ntest launch-mixinbooter | Fermium Mixins for So Many Enchantments |

"In part": a PASS there does not settle the note's check; keep it on the list for the named rest.

Not on Modrinth in any version for that Minecraft version: So Many Enchantments (6 checks), AbyssalCraft (2), The Betweenlands (2), Twilight Forest and Erebus 1.12.2 (4),
Thaumcraft (3), Malisis (2), Galacticraft, CoFH and Thermal Expansion 1.6.4, DivineRPG 1.4.7, Blue Power, Extra Utilities, Billund, Growthcraft, mystcraft-api, the 1.0 to 1.3.2 and Beta
sets, the packs hos1122-* and ms1122-*. Tinkers' Construct and Ender IO are there, but no owed check needs them outside those packs.

## Client pilot

`docs/wiki/Development.md`, "A client scenario on GitHub's runners (pilot)". 27 scenarios are pinned (`tools/dev/verify/jars/client`). Start `thermal1201`; look at the
time from "Run the scenario" to the first `expect line`. Untested guesses: Mesa's speed against fixed `wait`s and the 15 s of an `expect`, the 25 minutes allowed until the world, 4 GB free memory.

## mc1112 run of 2026-12-21 13:18

BrandonsCore 1.11.2 failed: its proxy hit a `VerifyError` (`ServerPacketHandler` not assignable to the synthesized `codechicken/lib/packet/ICustomPacketHandler`), since the NEI bridge's
CodeChickenLib stand-in shadowed the real CodeChickenLib of `mods/1.11.2/`. The run was at 2714ce4ad1 (after 01ff1c8797, which brought it in). Cured by c1ff80f291; three later
runs that contain it (86ae130bab, eefd767e38, 376e2e425e) have 0 failed mods and 0 verify errors.
