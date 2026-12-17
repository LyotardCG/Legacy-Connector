---
name: extras-repo
description: "Legacy Connector Extras: separate optional-addon repo for features too invasive for the main mod; where it is, what it holds, what is pending"
metadata:
  node_type: memory
  type: reference
  originSessionId: 6e0fd4f3-0073-42b1-a138-9d4607a2616a
  modified: 2026-12-13T04:47:48.629Z
---

The maintainer created `KyleBeep/Legacy-Connector-Extras` on 2026-12-12 ("Addon for Legacy Connector including extra, optional additions"): https://github.com/KyleBeep/Legacy-Connector-Extras, branch `main`. It is for anything that is "a bit too much" for the main mod and better as an optional download for players.

Local clone: a folder `Legacy-Connector-Extras` next to the main checkout (`~/IdeaProjects/Legacy-Connector-Extras` on the first machine). Commit there as KyleBeep ([[public-identity]]; the identity is per repository).

State on 2026-12-12 (all pushed): addon skeleton with a master switch and one config key per feature, CI, one feature `tetra_materials` (carried over from maxgamer134's fork, untested in a game), `docs/feasibility.md` (which fork features can live in Extras) and `docs/api-requests.md` (requests R1-R6 for the main addon API, awaiting the maintainer's decision). Build: `./gradlew apiJar` in the main checkout, then `./gradlew build -PlegacyApiJar=<jar>` in Extras. Details and next steps: [[unfinished-2026-12-13]].

**How to apply:** when a feature changes other mods' content, balance or original behaviour (the fork's `content-changes` material: port fixes, Tetra/Tinkers materials, shared machine recipes, Thaumcraft 4+6 merge, version twins, Pehkui/Sable patches), propose it for Extras instead of rejecting it or putting it in core. Build it on the Addon API (`docs/wiki/Addon-API.md`); Extras never touches shim or core internals. My interpretation, not yet confirmed by the maintainer: which of those items actually go there is their call. See [[no-per-mod-code]].
