---
name: issue-status-field
description: "Keep GitHub's issue status (Backlog/Todo/In progress/In review) set on every issue; how to set it by API"
metadata:
  node_type: memory
  type: feedback
  originSessionId: 2a5d077b-2159-488b-ae24-fb96e4ec3e7d
  modified: 2026-12-11T19:33:24.222Z
---

On 2026-12-11 the user showed GitHub's issue status dropdown (Backlog, Todo, In progress, In review; close as Done / Not planned / Duplicate) and said "Set these for each issue".

Mapping I used (my interpretation, the user did not define it): In progress = a worker is assigned now; In review = a fix or answer is posted and the reporter has to retest or reply; Todo = workable (server- or client-reproducible) but unassigned; Backlog = large feature work or undecided.

**Why:** the user wants the issue list itself to show where each issue stands.

**How to apply:** when assigning an issue to a worker set In progress; when commenting a fix or hand-back set In review; when a worker drops it unworked set Todo. API: GraphQL `setIssueStatus(input:{issueId, statusId})`; status ids come from `repository.planningStatuses` (Backlog IS_kgAC, Todo IS_kgAD, In progress IS_kgAE, In review IS_kgAI, Done IS_kgAF, Not planned IS_kgAG, Duplicate IS_kgAH on KyleBeep/Legacy-Connector); read with `issue{status{name}}`. Related: [[continue-working-routine]], [[worker-run-setup]].
