---
name: batch-worker-verification
description: "Issue workers make several fixes, then run the gate and tests once per batch, to go faster"
metadata:
  node_type: memory
  type: feedback
  originSessionId: f84b7b5f-85fe-47a2-9cc7-601d82928132
  modified: 2026-12-03T03:52:51.776Z
---

Parallel issue workers may implement several fixes before verifying: run `tools/dev/gate.sh` and server tests once per batch (about 10 fixes since 2026-12-04), then commit.

**Why:** the user said on 2026-12-02 to do this to speed up progress.

**How to apply:** say so in each worker's prompt; it replaces "gate before each fix" in the agent file. Commits still only after a passing gate, soon after, so merging continues ([[merge-before-usage-runs-out]]). Only assign issues that still need a code fix ([[issue-worker-agents]]).

Repeated on 2026-12-03: agents work on multiple issues first, and the gate and tests run only after several issues are finished, not after each one. Prefer large batches (several issues, about 10 fixes), and the lead merges several workers' finished batches in one gate run.

Refined the same day (2026-12-03): workers commit finished work right away without waiting for the gate or tests, run those in the background and keep working on the next issues; failures get follow-up commits. This replaces "commit only after a passing gate" for worker branches. The lead's merge-workers.sh gate still protects master.

Repeated again on 2026-12-03 (second run), and it covers the lead too: "both you and the agents should only run gates when multiple fixes have been made".

Changed on 2026-12-04: the batch size is about 10 fixes per gate/test run (said by the user mid-run; put "about 10" in worker prompts).

2026-12-12 (user): "Headless runs should only be run at the very end and do all the mods in one go per agent." So each worker fixes its whole queue from code and logs first, then does ONE headless run (server and/or client) at the very end with all its queue's mods loaded together, not a run per issue or per fix. Put this in every worker prompt. (My reading: if mods of different legacy versions or conflicting mods cannot share one instance, one run per version group is the fallback; the user did not say.)
