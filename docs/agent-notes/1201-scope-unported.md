---
name: 1201-scope-unported
description: "1.20.1 lane is scoped to mods without an official NeoForge 1.21.1 build, ranked by popularity; no row-by-row API/mixin work otherwise"
metadata:
  node_type: memory
  type: project
  originSessionId: 676aa14b-0627-42b4-82fb-9f034ba4a647
  modified: 2026-12-13T02:45:51.985Z
---

Decided by the maintainer on 2026-12-12 (answered "yes" to my proposal): the 1.20.1 lane targets only mods that have no OFFICIAL NeoForge 1.21.1 build (their words: "without an official build i mean"; unofficial or third-party ports do not take a mod out of scope). Mods with a native build get one report line ("install the 1.21.1 build") and count as neither pass nor fail. Remaining fixes are driven by a list of unported mods ranked by Modrinth downloads (`tools/dev/agent-tasks/1201-unported-ranked.md`, being produced by a worker that night; verify it exists). Headline metric: "loads and reaches a world", with degraded features listed per mod.

**Why:** three workers independently found the remaining 1.20.1 failures are a flat long tail (no cause shared by more than ~4 mods), and the lookup table `tools/compat/native-modrinth.tsv` showed about three quarters of probed 1.20.1 jars already have a 1.21.1 build. Safety nets merged that night (load-failure containment, graded soft links, data/shader containment) make "loads minus a feature" the realistic bar.

**How to apply:** do not assign workers to row-by-row API tables or mixin target rows for 1.20.1 unless a ranked unported mod needs it; fixes stay generic (see [[no-per-mod-code]]). Library policy from the same night: code-only libraries run side by side automatically; bridges only for big stateful ones; Create and Farmer's Delight bridges are deferred. Related: [[1201-support-plan]].
