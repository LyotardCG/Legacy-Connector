# Worker notes: runtime diagnostics ledgers (2026-12-13)

Branch `worktree-agent-adda0ab86c3b0c74b`. Page for readers: `docs/wiki/Diagnostics.md` (runtime side only; the offline loader worker's page was not on this base, so it was created with these sections only: merge by adding their section).

## What was built

- One table, not a parallel system: `core/degraded/Degraded` (the "Degraded behaviour" summary) got ledger categories (`Category(label, Ledger, logLimit)`), a first-occurrence stack per entry (`Entry.detail`), weighted adds (`add`, `set`, `thrown`), flush hooks, `snapshotCounts`, and `summaryLines(n, detail)`. `Ledgers` is the facade the layer calls (`swallowed`, `stub`, `missReflection`, `missClass`, `missName`, `packetDropped`, `sampled`, `count`). `LedgerSwitches` reads `diag.*` from `LegacyConfig` once.
- Report: `LegacyProblems.writeReport` appends "Runtime diagnostics ledgers" before the "Runtime problems" section (which stays last, `from_client.py` reads it to the end). Bundle already carries `legacyconnector-degraded.txt`; probe `.txt` files are added by `BugReport.addProbeFiles`.
- Ledger 3: `core/worldgen/GenAudit` (per-thread counters flushed once per generator run) wired into the 1.7.10 and 1.12.2 `World` shims (`setBlock`, `setBlockState`/`mcc$writeState`, tile entities, entity spawn), `LegacyGeneratorFeature`, `LegacyGeneratorDeepFeature`, `WorldGenBridge.decorate`, `WorldGenBridge1122.runOne`.
- Ledger 4: `core/degraded/RenderAudit` (first 5 calls of each renderer class), wired into 1.7.10 entity/tile/item renderers, the 1.12.2 tile entity renderer, the ISBRH empty-bake case, and shader uniform misses in `LegacyPrograms`.
- Probe: `core/report/ProbeCommand` (`/legacyconnector probe`), `ProbeText` (helpers, tested), `ProbeClient` (model and renderer, integrated server only), `ProbeKey` (F7, screenshot to `screenshots/`).
- `tools/dev/triage_bundle.py`.

## Decisions and traps

- Stub and miss census attribute the calling mod by sampling the stack at calls 1, 2, 4, 8 ... and every 65536th (a stack walk per call is too dear); totals per key are exact, attribution approximate for keys several mods hit.
- Ledger categories log at most `logLimit` lines in total (3; 0 for swallowed and never-posted events) so a run adds a handful of latest.log lines.
- `Degraded.set` is for derived facts recomputed at each write (never-ran generators, never-posted events); it can also remove the entry when the fact is no longer true.
- The bundle zip is text-only (it reads and redacts files as UTF-8): the probe screenshot PNG is not added to it.
- Event "never posted" is a hint: a bus whose events are dispatched through `listenersFor` invokers (not `post`) would show false entries.

## Not done

- Spawn audit call sites (heading `SPAWN_AUDIT` and API exist); `/legacyconnector trace`; render audit extras listed in the wiki page; 1.12.2 entity/item renderer sampling; client parts not run by this worker (probe key, screenshot, `ProbeClient`, render audit).
