# ntest: regression suite false alarms (2026-12-21/22)

Done and gated: gone blocks split by why (`blocks_lost` compared), test spawns shielded, picker prefers a match at the start of
the name, NEW/FAIL name what failed, `out_of_memory` and unnamed jars fail, API-only archives are a note and get a loader line.
Server: dep164e 76 fell, 1 flowed, 0 lost; smoke-small1122 twice 20 entities alive with identical outcomes (block count 1350/1348:
a Quark rope and pressure plate are "without support" in one run only, inside the tolerance, not looked into).

Left, after 0.6.1:
- Re-record. Run first without `--update`, read `blkLost` and the notes, then:
  `bash tools/dev/verify.sh --update dep164e dep164b old164c old152c ie1122 botania-on-1710 smoke-small1122 tc4`
  (botania-on-1710 and infinity also pick another jar now). The other suites with blocks or entities only gain the new
  metrics by `bash tools/dev/verify.sh --update`; until then `blocks_lost`, `stand_ins` and the entity shield are not compared.
- `worldtypes1122-quark` counted 0 blocks in the 0.6.1 pre-flight (baseline 882): look at it, do not record it.
- Drop `SUITE_SLACK` in verify.py once smoke-small1122 is re-recorded (it already stops applying to such a baseline).
- `core/PlacementBudget` (worker ngvc) could cap what a block builds in BlockSelfTest; not wired.

2026-12-22: launch-twice smoke suites (e6827fc6b) and `tools/dev/owed_checks.py` (format in BRIEF.md) built; neither run on a server.
The picker could prefer the newest build of a library: it would change 36 picks in 21 suites, so do it right before a re-record.

## Server checks owed

The launch suites need their jars first: copy this worktree's gitignored `test-mods-launch/` into the main checkout. Not expressible as
checks: (1) `git diff e795ba89f e795ba89f^ -- loader/src/main | git apply`, then `smoke-launch-mixinbooter` must FAIL on launch 1;
(2) remove `modsDir.resolve(Mc1152Jars.FOLDER), ` from `scannedFolders` in `LegacyModLocator`, then `smoke-launch-versions` must FAIL on
launch 2 (BetterBurning). Restore with `git checkout -- loader/src/main`. The loader's API-only report line (fam164myst, the mystcraft-api
zip) has only a unit test.

```checks
check: launch-versions
suite: smoke-launch-versions
search: C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-af8097b8a3f2579e2/test-mods-launch
control-log: Loading \d+ legacy mod

check: launch-mixinbooter
suite: smoke-launch-mixinbooter
search: C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-af8097b8a3f2579e2/test-mods-launch
control-log: Loading \d+ legacy mod

check: api-only-note
suite: fam164myst
expect-log: (?i)mystcraft-api.*only API code
```
