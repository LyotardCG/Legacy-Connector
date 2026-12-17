---
name: hand-back-hard-to-reproduce
description: Issues that are expensive to reproduce can skip reproduction; make the fix and hand back to the reporter
metadata:
  node_type: memory
  type: feedback
  originSessionId: 2a5d077b-2159-488b-ae24-fb96e4ec3e7d
  modified: 2026-12-11T18:49:06.384Z
---

On 2026-12-11 the user said: "Issues like 150 can be skipped as long as fix is made and just hand it back to the reporter". Context: #150 NovaCraft's iridium furnace, where a plain server run showed no error and reproducing needed a scripted rig that builds and runs the mod's multiblock; the worker had stalled there.

My interpretation: when reproducing a point needs a custom scripted rig or a long client session, do not spend a worker on reproduction. Make the fix that the code or log supports (or retest on current master), comment on the issue with what was and was not checked, and ask the reporter to retest on the nightly.

**Why:** workers were handing back with queues unfinished because single hard-to-reproduce points ate their context.

**How to apply:** in worker queues, mark such points "fix from the code if a cause is visible, no rig, draft a hand-back comment". The comment must still say plainly what was not tested. Related: [[batch-worker-verification]], [[continue-working-routine]].
