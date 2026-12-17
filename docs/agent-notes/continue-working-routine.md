---
name: continue-working-routine
description: "continue working" means check all new GitHub issues and comments first, and mods needed for that work may be downloaded from any website without asking
metadata:
  type: feedback
---

When the user says "continue working" (or resumes the project without naming a task): check all new GitHub issues and comments first, then keep working through them and the backlog ([[open-work-backlog]]). Any mod needed for reproducing or testing may be downloaded from any website; no need to ask.

Issues closed as completed are not to be worked on, even if recently updated. Start with 4 issue workers; on 2026-12-11 the user said "you can make more workers" (said while 4 were running, so more than 4 is allowed when unanswered issues remain; my reading: no fixed cap, but servers are serialized by the lock so many workers queue). Every recently updated open issue should be covered. List issues with `--limit 100` or more: a limit of 60 hid older unanswered ones.

**Why:** the user said on 2026-12-02 that they don't want to repeat this every time.

**How to apply:** don't ask for download permission for test mods. Keep jars in the gitignored test folders (never commit or redistribute them), prefer the original distribution sites (Modrinth, CurseForge, mcarchive) when the file is there, and treat downloads as untrusted files. The permission covers mod downloads, not other outward-facing actions. Don't end the turn just to report (see CLAUDE.md "Do not stop to report").

2026-12-11: a worker's mod download was refused (CurseForge 403, a guessed CDN URL denied by the permission check); the user said "allow them to download from other sources". So tell workers in their prompt that mirrors, CDN links of the exact file, mcarchive and the Internet Archive are allowed, quoting that the owner said so. Also tell them worktrees have no test jars: the main checkout's `test-mods*` and `run-servertest/mods` folders do. And tell workers not to run gates or server tests after every fix, only per larger batch (user, same day).

2026-12-12: the user said "you and all the agents may download any mods needed from any source". So no source restriction at all for test mod downloads, for the lead and for workers; say so in every worker prompt. Same day: the full list of open defects per issue is `tools/dev/agent-tasks/issue-queue-2026-12-12.md` (queues A-L with [running]/[queued] marks); the user wants every defect on every open issue assigned to a worker, and repeated that workers gate/test once per ~10 fixes, never per fix.
