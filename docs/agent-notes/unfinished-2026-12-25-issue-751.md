# Issue #751: direct work and remaining acceptance (2026-12-25)

Baseline: `3e127cb02a`, branch `task/issue-751-direct`. This is a local review; the GitHub checklist was not edited. BuildCraft Silicon, suite SKIP reporting, preflight review and host-isolation review were already checked on GitHub when inspected.

## Recommended checklist updates after the documentation lands

- **32/40:** README, store descriptions, roadmap and status pages distinguish the 432-jar ATM9 client world load from the pinned migration smoke test, and 1.7.2 offline link checks from the `610ab0216` dedicated-server run. Standalone 1.0/1.1 and 1.3.2 are limited headless samples; 1.13.2 has only the specific client observations cited in its status page. None are stable support claims.
- **33:** the old bot-branch decision note now documents `site-data`; check publication, not the branch choice, if results go stale.
- **39:** the proposal reconciliation below can be checked as reviewed. No Extras gameplay was rerun.

## Addon API / Extras (39)

Read the current [Extras request record](https://github.com/KyleBeep/Legacy-Connector-Extras/blob/master/docs/api-requests.md) against the [public API](../wiki/Addon-API.md), not just the proposal text at the top of that record.

| Request | Current disposition | Remaining acceptance or decision |
|---|---|---|
| R1: ore dictionary | API 0.4 `LegacyOreDictionary`; see matrix for version and texture limits. | Extras material/recipe consumers with real hosted ores. |
| R2: tool materials | API 0.4 `LegacyToolMaterials.of`; Tinkers-specific registries are not part of this general API. | Check material stats and repair items in the real consumer. |
| R3: IMC | API 0.4 `LegacyAddon.onLegacyInterMod`/`LegacyImc` in `INTER_MOD`. | Prove the target consumes the intended message during the real lifecycle. |
| R4: twins as data | Core has internal `LibraryTwins`; no public `LegacyTwins.twinOf/pair` contract in the API inventory. | Decide whether to expose read-only data or allow contributions; neither is needed to claim core's existing pairing. Placement stays core-owned. |
| R5: generated recipes/shared inputs | API 0.5 `LegacyRecipes.sameThing` and `resultAs` cover translated recipes; Extras can ship its own data pack. | Test shared inputs with real producers/consumers; do not assume the API rewrites other mods' own data packs. |
| R6: translation hook | Loader API 1.0 `LegacyClassPatcher`, PR #556 / nightly 461. The old `JarPatch` sketch was not the interface that shipped. | No new hook needed for this request. Any wider extension scope is a separate maintainer decision. |

## Audits and regressions not equivalent to client passes

- **08:** see [client events](../wiki/Legacy-1.20.1-Client-Events.md#issue-751-constructor-overlay-and-camera-boundaries). A pure matrix regression is not an overlay event-bus scenario.
- **25:** the synthetic coremod site test distinguishes an unbound site from a callback whose return must be combined with the host value. Offline Mixin triage can distinguish absent index entries and missing selectors, not whether an actual target class loaded or an injector ran. In the next game-level check first log class load for the intended side, then log one callback invocation, then assert callback inputs and the visible result. Only after an observed callback can a wrong result be classified as a behavior failure.
- **35:** the [older-version handoff](unfinished-2026-12-18-older-versions.md) already contains server suite results; its 1.5.2 skin fallback has unit evidence only. The [1.16.5 handoff](unfinished-2026-12-18-mc1165.md) has a Botania screenshot pass, but lists the Gaia shader and early player renderer layers as needing a targeted rerun. The [shader/VFX handoff](unfinished-2026-12-18-shaders-vfx.md) records real shader packs and a driver compile census; the GL_POINTS world-gen graph was not observed. These are starting points, not item-by-item closure of the handoffs.
- **36:** [open points](open-points-audit-2026-12-20.md), [owed server checks](owed-2026-12-22.md) and the [Tinkers' client retest](tinkers-construct-client-retest.md) are distinct queues. `3dc640000f` converted n172/n151/n714/n716 requests into `checks` blocks, not execution evidence. `0a2a108e84` and `8b988b634b` land follow-up #151 changes but are not blanket clearance of its remaining behaviors. `d3ba41adb1` records 1.20.1 Tinkers' gameplay fixes; the guidebook opened on `ticfix9`, while the affected EMI recipe page still needs its own retest. Cross-check the remaining historical rows separately; a different version or recipe viewer is not a substitute.
- **37/38:** no new runtime work. Real nested-JAR samples are separate from static preflight and preflight does not rewrite runtime selectors/refmaps. Host isolation review is not authorization or validation of a 1.21.4+ port.

For the next pass through the December 18 handoffs, keep the actual statuses instead of treating all old rows as unrun:

| Lane | Evidence already recorded | Next evidence to collect |
|---|---|---|
| Older versions | `fam147bc`, `fam164ae`, `fam152bc` and `mekanism1122` passed their December 18 server runs. `mc125` matched its baseline; `mc1112` and `smoke-small1122` ran without a baseline. `botania1122` differed from the old baseline on multiple worktrees. | Keep `botania1122` drift separate from behavioral regressions; the old `mc172` skip was superseded by a distinct December 22 server run, not a pass on the December 18 set. Retest the post-fix 1.7.2 GUI lifecycle and the 1.5.2 skin case separately. |
| ATM6 / Botania | One Botania screenshot run and server-only brew evidence; later GLSL handoff reports Botania program checks as well. | Verify the rendered Gaia effect, brew behavior and early player renderer layers. A successful program link doesn't prove that a gameplay effect draws. |
| Shader/VFX | 1.12.2 Embers and MistyWorld have observed effects. PortalGun 7.1 drew its frame but not the view through the linked portal. | JER's GL_POINTS graph was blocked by its JEI plugin; isolate that problem before a graph retest. Recursive portal-world rendering is a distinct missing capability, not evidence of an unrun shader compile. |

`verify.sh smoke-coremods1710 smoke-small1201` (run `20261225-202954`) reported **SKIP** for both suites because required local JARs were missing. Neither server was started; this review did not run a real client.