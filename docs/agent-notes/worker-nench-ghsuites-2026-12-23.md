# Suites on GitHub's runners (nench, 2026-12-23, branch b21-ghsuites)

How it works and how to pin a suite: `docs/wiki/Development.md`, "Suites on GitHub's runners". The workflow has not run yet: neither the build nor a
server start on a runner was tried. Tested offline: unit tests, all manifests against the suite files, download and hash check of the 15 default suites,
`verify.sh --list` on downloaded folders, the verdict and log trimming on finished logs of the main checkout.

## Table

Fenced owed checks: 73 in the notes, 13 of them are answered by the default suites. "Text" = only free-text "Owed" sections name the suite: a person reads
the report for those.

| Suite | Jars on Modrinth | Owed checks |
|---|---|---|
| owed-modrinth (new, no baseline) | 6 of 6 | jojo-loads, lycanites-resource-urls, nretest-721c-1132, nretest-721c-1165, ntc3-1710-popular |
| mc189 | 10 of 10 | n714-old-hooks-mc189, nretest-mc189; text n151, n673, n673b |
| mc194 | 11 of 11 | n714-old-hooks-mc194; text n151 |
| mc1112 | 9 of 9 | n714-old-hooks-mc1112 |
| mc1144 | 6 of 6 | lanes-1144; text n1144, n1132 |
| mc1152 | 5 of 5 | n1152-control |
| mc1152-content | 16 of 16 | n1152-content |
| old147a | 12 of 12 | old147a |
| mc1132, mc1144b | 6 of 6, 5 of 5 | text (never run) |
| mc172, old147b, ic2classic1710, worldtypes189-bop | 15, 12, 1, 1: all | text n172, n151, n189 |
| solid1144 | 11 of 11 | text; without its tick script (`GRADLE_EXTRA`), so loading only |
| mc1165-content1, thermal1201, ... (not in the default) | all | suites of n1201srv's text; content1 also answers nretest-721c-1165 |
| mc1102 | 12 of 13 (MCMultiPart) | n714-old-hooks-mc1102 not judged |
| old152a | 8 of 9 (bcmod) | old152a not judged |
| smoke-launch-versions | 12 of 19 | launch-versions not judged |
| smoke-small1710, smoke-launch-mixinbooter, fam164myst | 3 of 6, 1 of 2, 1 of 2 | not judged |

The other owed checks need jars that are not on Modrinth as these files (Baubles, Botania, Thaumcraft, CodeChickenLib, CoFH, Tinkers', Forgelin, ...).

Seen on the way, not changed: `picker.VERSIONS` has no 1.8.9 and no 1.17.1, so the picker does not treat those as version folders when it infers versions.

## Could the client scenarios run there? (feasibility only, nothing built)

Probably yes for scenarios that check by JavaScript, no for shader looks. `tools/docker/Dockerfile` already is the needed environment (Ubuntu, Xvfb, Mesa llvmpipe,
`LIBGL_ALWAYS_SOFTWARE=1`, GL 4.5 / GLSL 450 override), `client.py` has its Linux branches (`kill_java.py`, `/proc/meminfo`), and `quick-shots.sh` is bash and
starts java directly with `ALSOFT_DRIVERS=null` and volume 0. The client heap is 3G by default. None of this was run on Linux by me.

Missing:

1. The apt packages of the Dockerfile on the runner, `Xvfb :99 ... +extension GLX` and `DISPLAY`. `docker-headless.sh` itself is not usable (zsh, Colima).
2. `python` on the path (`quick-shots.sh` calls it for the performance mods; not reached with `NOPERF=1`). `run-perfmods/` is gitignored: start with `NOPERF=1`; pinning
   those jars like the suites' is a second step, and Sodium/Iris on llvmpipe is untested.
3. Pins per scenario: the same manifests, keyed by scenario; `client.py` then reads the folder through `SEARCH_EXTRA`. 21 of 560 scenarios need only
   jars already pinned for suites.
4. Time: llvmpipe is slow. `expect` retries for 15 s and world entry waits 8 minutes (`VERIFY_WORLD_TIMEOUT`); fixed `wait`s may be too short. Measure first.
5. The same judge as for the servers (exit code, crash report, missing `report.txt` = failure; `client.py` prints SKIP for a missing jar, which must not pass).
6. Screenshots show the mods' textures. Under the present rule (nothing of the jars' content leaves the runner) they stay there; the maintainer would have to decide otherwise.
   So scenarios judged by looking at a picture are of no use there.

First scenarios, in this order: `thermal1201` (3 expects, 7 jars), `quark1165-realistic` (5) and `lootr1165-lid` (4) for 1.16.5, `supplementaries1201-quivercaps` (4),
`farmersdelight1201-soupstack` (2), `quark1201-goattrough` (2), `forestry147-jei` (1, needs JEI) for the oldest lane. Begin with one, `thermal1201`, to learn the time per start.
