---
name: unfinished-2026-12-13
description: "START HERE when resuming (handoff to a new computer, written 2026-12-12 night): what is merged, what each worker left, Extras repo, what a fresh clone lacks"
metadata:
  node_type: memory
  type: project
  originSessionId: 6e0fd4f3-0073-42b1-a138-9d4607a2616a
  modified: 2026-12-13T04:47:42.372Z
---

Handoff written late on 2026-12-12 so the work can continue on another computer. Supersedes [[unfinished-2026-12-12]].

## State of master

All six worker branches of the 2026-12-12 night run are merged, gated (`tools/dev/gate.sh`: ok) and pushed to `origin/master`:
G10 facades, G11 libraries, G12 measurement (with the `LoadGuard1201` lambda-listener fix), G6 client start-up (`client-batch.sh`), client A notes, the ocean-spawns server scenario. G13 mixin adapters and P1 port-fix generics were pushed before.
Conflicts resolved by hand in that merge: `1201-gaps.md` (both result sections kept), `docker-headless.sh` (master's line; the worker's had a missing space), `LegacyProblems.LOAD_FAILURE` label (master's wording).
**Nothing from that night was tested in a game client or on a server after the merge**; only the offline gate ran on the merged tree.

The branches `archive/2026-12-12/*` on origin (client-a-rendering, g11-libraries, g12-measurement, g6-client-startup, merged-ungated) are fully contained in master now and can be deleted (maintainer's call).

## Where each worker stopped

Each has a notes file in `docs/agent-notes/` with a "Resume here (2026-12-13)" section; read that before the code.
- **G12 measurement** (`worker-g12-1201-2026-12-12.md`): the full unported-mod corpus run on current code was stopped in batch 1; `tools/dev/agent-tasks/1201-unported-ranked.md` (85 of 302 measured: 34 loads / 12 degraded / 32 fails) still mixes older runs. Resume command is in the notes; it needs `test-mods-1201-corpus/` and `test-mods-1201-natives-g12/` (not in git, see below). Part A cases 2, 3 (second half), 4a, 5, 6 not done. Found, not fixed: Spartan Weaponry (`LootBonusEnchantment` removed in 1.21), Aether 1.20.1 (`cumulus_menus:menu` registry not registered).
- **G11 libraries** (`worker-g11-1201-2026-12-12.md`): code-only detector and automatic side-by-side fallback done and unit-tested, never run on a real pack (false-positive rate of `LibraryApiCheck1201` unmeasured: run the planner over the corpus first). Blueprint rows generated, not re-probed (Exquisito, Delightful). Bookshelf: no rows on purpose. Create and Farmer's Delight deferred by the maintainer.
- **G10 facades** (`worker-g10-1201-2026-12-12.md`): finished. Left: TaCZ ConfigTracker/ModConfig preload emulation, Valkyrien Skies login channel, client SearchRegistry, payload sending on unregistered channels.
- **G13 mixins** (`worker-g13-1201-2026-12-12.md`): ranked leftovers at the end of the file.
- **Client A rendering/shaders** (`worker-shaders-2026-12-12.md`, `worker-l2-2026-12-12.md`): Botania 1.12.2 pylons and Betweenlands post-processing seen working in the headless client; Gaia Guardian, NTM shaders, user-attribute draws not seen. Next test sets and the session command are in the resume section.
- **G6 client start-up**: `tools/dev/client-batch.sh` (one batch of 1.20.1 mods: title, world, log); no notes section of its own.
- **Issue queues A-L**: `tools/dev/agent-tasks/issue-queue-2026-12-12.md` lists every open defect by queue; the `[running]` marks are stale (no worker runs). About 99 issues open on 2026-12-12.

Next steps, in order: `bash tools/dev/gate.sh` on a fresh clone; check new issues and comments ([[continue-working-routine]]); resume G12's corpus run and work `1201-unported-ranked.md` top-down ([[1201-scope-unported]]); run G11's planner over the corpus; client-check the night's rendering work.

## Extras repository

`KyleBeep/Legacy-Connector-Extras` (https://github.com/KyleBeep/Legacy-Connector-Extras), branch `main`, everything pushed (last commit 2ef7ea7 "README: say that the Tetra materials feature is not tested in a game yet"). Optional addon for features too invasive for the main mod ([[extras-repo]] has the scope rule). On a new computer clone it next to the main checkout and set the git identity to KyleBeep there too ([[public-identity]]).
- Contents: NeoForge 1.21.1 addon skeleton (`ExtrasMod`, `ExtrasAddon`, `ExtrasConfig` master switch `enabled` plus one key per feature under `[features]`, `Features` registry, `ExtrasFeature`), CI (`.github/workflows/build.yml`), tests `FeatureRegistryTest` (keeps registry, config keys and the README table in step) and `StatsTableTest`.
- One feature: `tetra_materials` (`tetra/TetraMaterialsFeature`, `TetraStatsTable`, `TetraTuning`, `catalog/MetalCatalog`, `pack/MemoryPack`, table `src/main/resources/extras/tetra-material-stats.tsv`, guide `docs/Tetra-Material-Tuning.md`), carried over from maxgamer134's fork (MIT, credited). Compiles, unit tests pass, **never run in a game**.
- Build: JDK 21; in the main checkout `./gradlew apiJar` writes `build/dist/legacyconnector-api-<version>.jar`; in Extras `./gradlew build -PlegacyApiJar=<that jar>` (or copy it into the gitignored `libs/`). Requires Legacy Connector 0.5.6 or newer.
- `docs/feasibility.md`: verdict per feature of the fork's `content-changes` branch (moved / possible / needs new API / needs loader access / left out).
- `docs/api-requests.md`: API requests R1-R6 for the main repo's addon API (API 0.4), **awaiting the maintainer's decision, nothing implemented**: R1 read-only ore dictionary (`LegacyOreDictionary`), R2 tool materials (`LegacyToolMaterials`), R3 legacy IMC hook (`onLegacyInterMod`), R4 version twins as data (`LegacyTwins`), R5 shared recipe inputs (`LegacyRecipeInputs`), R6 loader hook for port fixes (bigger design and security decision). R1 unblocks most of the list (Tetra/Tinkers materials from old mods, machine recipe hub).
- Next there: test `tetra_materials` in a game with Tetra; decide R1-R6; then Tetra extra materials (possible with the API as is, 220 table rows to review).

## What a fresh clone does not contain

- Test mods: every `test-mods*/` folder, `test-mods-issues/<issue>/`, `test-mods-1201-corpus/`, `test-mods-1201-natives-g12/`, `run-perfmods/`, `run*/mods`. Copy them from the old machine or download again (`tools/compat/fetch_probe_mods.py`, issue links).
- `build/devtools/` results (G12's `c1201-u`, `c1201-b`, `g1-results.json`): regenerate with the corpus runner; the ranked list in git keeps the numbers.
- `.claude/agents/issue-worker.md`: copy from `tools/dev/agent-tasks/issue-worker.md`, then restart the session ([[issue-worker-agents]]).
- This memory directory: `docs/agent-notes/` in the repository holds a copy of every file (`MEMORY.md` included); copy the non-`worker-*` files into the new machine's memory directory.
- Repo git identity: `git config user.name KyleBeep` and the noreply e-mail, in both repositories ([[public-identity]]).
- Worktrees under `.claude/worktrees/` (about 200, all old) and the scratch merge worktrees: not needed. Local-only branches with commits that were on no remote were pushed as `archive/2026-12-12-local/<branch>` (deepslate ore variants from 2026-12-11, Realms menu fix from 2026-12-09, lightsabers, two pre-rebase worker branches, `legacy-1.7.10-api-synthesis`); they are not gated and may already be on master in another form: compare before merging.
- The old main checkout sat on the stale branch `fixes-2026-12-09` with two uncommitted edits, both worthless (a stray leading space in `instance-arrays.txt`; an `issue-worker.md` change that master already has). Work from `master`.

## Open questions never answered by the maintainer

- Post the "what was left out of the fork" summary on PR #522 (merged)?
- Add the fork's `forge.png` (LGPL) to `THIRD_PARTY_NOTICES.md` if missing.
- Extras API requests R1-R6.
- A local path with the account name is in two files of the already-pushed `archive/2026-12-12/g12-measurement` branch (scrubbed on master's tip, still in history); deleting the archive branches does not remove it from master's history.
