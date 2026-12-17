---
name: issue-status-labels
description: "Raise an issue's compatibility status label when a fix lands; no reporter confirmation needed"
metadata:
  node_type: memory
  type: feedback
  originSessionId: 2a5d077b-2159-488b-ae24-fb96e4ec3e7d
  modified: 2026-12-11T19:43:05.529Z
---

On 2026-12-11 the user said: "edit that compatibility label when you fix issues. For example if you fixed a crash, up it. If you fixed a failure, up the label. If you fixed most of the issues from partial, up the label. We don't need user confirmation for these things as we know for sure when they are fixed".

The labels (`status: crashes`, `status: fails`, `status: loads`, `status: partial`, `status: works`, plus `awaiting retest`) are what the compatibility site shows for the mod (`tools/compat/build_reports.py` reads the label first).

**Why:** the site showed stale "crashes"/"fails" for mods fixed weeks earlier, because the status waited on the reporter.

**How to apply:** whenever a fix for an issue is on master, in the same step as the comment: remove the old `status:` label and add the better one (crash fixed -> at least `status: loads`, or `partial`/`works` if that is what is now known; load failure fixed -> `status: loads` or better; most points of a partial fixed -> `status: works`). Do not wait for the reporter. My own limit, not the user's: only raise it for what our own test (server run, client run, or a clear code-level fix) covers, and say in the comment what was not tested. Keep one `status:` label per issue. Also set the planning status field ([[issue-status-field]]). `gh issue edit <n> --remove-label "status: fails" --add-label "status: loads"`. Related: [[hand-back-hard-to-reproduce]].
