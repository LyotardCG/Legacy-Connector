---
name: merge-before-usage-runs-out
description: Keep worker fixes landing on master continuously (gate + merge as they are committed) so nothing is stranded on branches when usage runs out
metadata:
  node_type: memory
  type: feedback
  originSessionId: 1b1056a4-a36b-4713-ac47-1ab71eb86c7a
  modified: 2026-12-01T17:29:16.101Z
---

When running parallel issue workers, gate and merge their committed work into master quickly and continuously, not only when a worker finishes; workers commit each fix as soon as it passes `tools/dev/gate.sh`.

**Why:** the user said (2026-12-01) "make sure that you quickly gate and merge when usage runs out". On 2026-12-01 three finished fixes from the day before were found stranded on unmerged branches (fix-147-round2 etc.), so reporters retested without them.

**How to apply:** `tools/dev/merge-workers.sh --push <branch>...` (scratch branch, gate, fast-forward master only if it passes) on all running worker branches whenever any worker reports or messages, and before ending a turn. Tell every new worker in its prompt to commit per fix. Related: [[issue-worker-agents]].

On 2026-12-11 the user added: "make sure to routinely merge and push" and "make sure to also comment on everything after pushes". So after each push, post an issue comment for every issue the pushed commits touch (what was fixed, what is still open, what was not tested in a client). Merges run from a separate worktree that has master checked out; a session cron every 30 min worked for the routine.
