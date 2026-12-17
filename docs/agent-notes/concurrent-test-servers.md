---
name: concurrent-test-servers
description: "Workers may run a few headless test servers at once (three lock slots), not one"
metadata:
  node_type: memory
  type: feedback
  originSessionId: 2a5d077b-2159-488b-ae24-fb96e4ec3e7d
  modified: 2026-12-11T18:47:11.460Z
---

On 2026-12-11 the user said "A few agents can run servers at the same time", after seeing workers idle in a queue behind the single server lock.

My interpretation of "a few": three. The issue-worker instructions (`.claude/agents/issue-worker.md`, `tools/dev/agent-tasks/issue-worker.md`) now use three lock slots: `/tmp/legacyconnector-server.lock`, `.lock.2`, `.lock.3`; one server per worker, unique port per worktree.

**Why:** ten workers behind one lock spent most of their time waiting and handed back interim reports.

**How to apply:** do not tell workers "one server at a time across all workers". The machine has 16 GB and 8 cores and the server heap is 6 GB, so three is my ceiling unless the user says more. The headless graphical client is still one worker only (shared session folder). Related: [[batch-worker-verification]], [[issue-worker-agents]].
