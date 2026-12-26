# Worker nsec: file names and unpacking

- Names from archives, manifests, saved data and packs become files through `loader.ArchivePaths` (loader) and `core.SafePaths` (runtime; it cannot see the
  loader's class, `SafePathsTest` compares the two). Unpacking goes through `loader.ArchiveBudget` (1 GiB per entry, 2 GiB per archive).
- `ContainedDeps` are unpacked only for jars accepted as legacy mods.
- `RemoteControl` and the script consoles are left out of the release jar; `checkReleaseClasses` (part of `check`) and `bundleJar` verify it.
- The bug report bundle shows only launch options of an allow-list and masks server addresses (`BugReportBundle`).

## Server checks owed

```checks
check: contained-deps-load
jar: 1.12.2 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-audit/1.12.2/EnderCore-1.12.2-0.5.76.jar
expect: mods_failed == 0
reject-log: is not a usable file name
control-log: Loading \d+ legacy mod
```
