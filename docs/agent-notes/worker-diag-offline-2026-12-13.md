# Worker notes: offline diagnosis audits (2026-12-13)

Built: shim liveness index (`generateShimIndex` also writes `legacyconnector/shim-liveness.txt`), translation-time audit
(`loader/.../audit/*`), report section + `logs/legacyconnector-audit.json` (bundle), `tools/compat/audit_report.py` + probe worklist,
`docs/wiki/Diagnostics.md`. Switch `-Dlegacyconnector.audit=false`.

Measured (current base, 11 jars of test-mods-issues): per jar 1-129 distinct findings (OS.jar 24 overrides, Betweenlands 129);
a 30-finding sample: 23 real leads, 7 benign (constants, metadata, config GUI) -> allowlist/const kind added.
Old-state check (07aa5770c^ built in a scratch worktree, index+liveness regenerated): `WorldProvider.getLightBrightnessTable` is dead
(no entry) and `Entity.chunkCoordX` has no read/write entry, so a mod overriding/reading them is reported. NOT caught:
`Entity.getBrightnessForRender` (#316; shim particle/layer code calls it, so it counts live: the liveness is receiver-insensitive).
Not covered by shape: members missing in the shim (`ItemSeedFood.onItemUse`: that is the link check's domain).

Old versions: 1.4.7/1.5.2/1.6.4 jars from mcarchive audited (test-mods-audit/, gitignored). Beta 1.7.3 and 1.2.5: no jars fetched (mcarchive
very slow), the audit runs on whatever the transformer yields; unmeasured.

Left: allowlist is small (seeded from the samples), grows with use; era table has one entry; 1.20.1 lane equivalent only described.
