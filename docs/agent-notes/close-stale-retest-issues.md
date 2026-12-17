---
name: close-stale-retest-issues
description: Issues waiting over a week on a reporter retest get closed with a reopen-by-comment note
metadata:
  node_type: memory
  type: feedback
  originSessionId: 2a5d077b-2159-488b-ae24-fb96e4ec3e7d
  modified: 2026-12-11T20:08:10.709Z
---

On 2026-12-11 the user said: "Close any issues that have been waiting on reporter retest for over a week with a comment saying reopen if needed. Make sure the reporter can reopen themselves."

How it was done: add label `closed: awaiting retest`, close as completed with a comment telling the reporter to simply comment; `.github/workflows/reopen-on-reply.yml` reopens the issue and removes the waiting labels when the issue's author comments (tested on a throwaway issue). A reporter cannot use the Reopen button on an issue a maintainer closed (my understanding of GitHub's rule, not checked against the docs), hence the workflow.

Correction from the user the same day, after I closed 24 and had to reopen 14: "anything that still had open issues should still stay open, it was just for issues that had all issues fixed that we could without reporter feedback". So close ONLY when every point we can fix without the reporter is fixed; an issue whose maintainer comments still list a "Still open" defect stays open, even if the last comment asks the reporter for a log. Check the whole maintainer comment history for a "Still open" list that later fixes did not cover, not only the last comment.

My rule for "waiting over a week": the maintainer commented after the reporter's last comment, the first such comment is 7+ days old, and no maintainer comment with new fixes was posted in the last day (those reporters were just given something new to test). Not for the maintainer's own tracking issues.

**Why:** 80 of ~115 open issues were waiting on reporters, hiding the workable ones.

**How to apply:** as part of the continue-working routine ([[continue-working-routine]]); the status label stays on the closed issue, so the site keeps the mod's rating ([[issue-status-labels]]).

Added by the user on 2026-12-11: "If you have 100% confirmed they're fixed you can close them yourself." So an issue whose reported problems were all confirmed fixed (seen working in a game client, or otherwise certain) can be closed as completed without waiting a week or asking; still add the `closed: awaiting retest` label so the reporter's comment reopens it. My reading: a server-only or build-only check of a visual/gameplay defect is not 100% confirmed.
