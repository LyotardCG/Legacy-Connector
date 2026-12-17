---
name: worker-run-setup
description: How to set up a run of issue workers so they finish queues (agreed 2026-12-11)
metadata:
  node_type: memory
  type: feedback
  originSessionId: 2a5d077b-2159-488b-ae24-fb96e4ec3e7d
  modified: 2026-12-11T18:53:46.795Z
---

On 2026-12-11 the user asked for ways to speed up workers and answered "Do all those" to my list. The agreed setup:

1. Triage first: sort open issues into server-reproducible / client-only / waiting on reporter / not a layer bug / done; only the first two go to workers, the rest get a comment.
2. Shared jar library `test-mods-issues/<issue number>/` in the main checkout (gitignored), filled before an issue is assigned.
3. Queues of two or three issues per worker, and each worker keeps running notes so a replacement does not re-derive the diagnosis.
4. About six workers at once, not ten (eight cores, each worktree needs a full compile). I reduce by not replacing finished workers, not by killing running ones (my choice, the user did not say how).
5. Two headless clients: `LC_SESSION=<name>` on `session.sh`/`survey.sh` gives a second session.
6. Scripted server checks written for an issue are committed under `tools/dev`.

**Why:** workers kept handing back unfinished queues: too many issues each, client-only points, missing jars, waiting behind one server lock.

**How to apply:** set a new run up this way from the start. Related: [[concurrent-test-servers]], [[hand-back-hard-to-reproduce]], [[issue-worker-agents]], [[continue-working-routine]] (its "no fixed cap" reading of worker count is superseded by point 4).
