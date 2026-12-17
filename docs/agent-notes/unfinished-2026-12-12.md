---
name: unfinished-2026-12-12
description: "START HERE when resuming after 2026-12-12 — workers paused at night, where each stopped, what is merged and what is not"
metadata:
  node_type: memory
  type: project
  originSessionId: 676aa14b-0627-42b4-82fb-9f034ba4a647
  modified: 2026-12-13T03:03:13.725Z
---

All workers were paused on the maintainer's request late on 2026-12-12 (usage nearly out). Each worker was told to commit and add a "Resume here (2026-12-13)" section to its notes file under `docs/agent-notes/worker-<id>-*-2026-12-12.md`. Read those sections first; verify against `git log origin/master` what actually got merged.

Worker branches (worktrees under `.claude/worktrees/agent-<id>`, branch `worktree-agent-<id>`):
- G12 measurement, `ad4e0f90cb45fcc4f`: unported-mod corpus run on current code (output `build/devtools/c1201-u`), ranked worklist `tools/dev/agent-tasks/1201-unported-ranked.md` (first version mostly from older runs: 85 measured, 34 loads / 12 degraded / 32 fails). Contains a regression fix for `LoadGuard1201` (lambda listeners resolved to abstract Event, commit 37bbc4f17) and a runner fix. Conflicted in the night merge; check it reached master.
- Client A rendering/shaders, `ac332d11b48936c6b`: conflicted in the night merge; check it reached master.
- G6 client start-up, `a8a9ad1490f0c871b`; G11 libraries (code-only detector, automatic side-by-side fallback, Bookshelf/Blueprint rows), `a333b09de60275e04`; G10 API facades, `ad2712cb409cbf269` (finished; left: TaCZ ConfigTracker/ModConfig preload emulation, Valkyrien Skies login channel, client SearchRegistry); dev ocean-spawns scenario `ab18333daa90cb750`. These four were in one gated merge when the session ended.
- G13 mixin adapters and P1 port-fix generics are merged and pushed (49c7e80ac, 116380c47).

Next steps: finish merging what is not on master (merge worktree: main checkout is on stale branch `fixes-2026-12-09`; use a master worktree and `tools/dev/merge-workers.sh --push`); resume G12's run and work the ranked unported list top-down (see [[1201-scope-unported]]); nothing from tonight was tested in a game client.

Extras repo ([[extras-repo]]): pushed to `main` (skeleton, `tetra_materials` feature untested in game, `docs/feasibility.md`, `docs/api-requests.md` with API requests R1-R6 awaiting the maintainer's decision). Local git identity there is set to KyleBeep ([[public-identity]]).

Open questions never answered by the maintainer: post the "what was left out of the fork" summary on PR #522; add the fork's `forge.png` (LGPL) to `THIRD_PARTY_NOTICES.md` if missing.
