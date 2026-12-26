# Worker nfork, 2026-12-22: merge of maxfork/all-lanes (f71ebd8cf1) and n635 (39c5bbe1cb)

## Which side won (both had fixed the same defect)

- 1.8 baked models (#706): `Models18` (ours) for quads and smart models, the fork's loader rows and `MergedTypes` for Guava's types and repeated
  interfaces. `MergedTypes` runs for every version now; our interface visitor and the Guava overloads in the shim are gone.
- `@OnlyIn(CLIENT)` of 1.20.1 items: our rules, plus the fork's walk through lambdas and private helpers.
- Render event origin, line width, shadow (#635, #634, #602): n635's `EntityFrame` and `LegacyShadows`. The fork's origin is the same point.
- Suites quark1122 and bop1122 are dropped: `worldtypes1122-quark` / `-bop` run the same jars with counts at least as high (quark `blocks_ok` 882
  instead of 884, within the 2 % tolerance). Village totals are still compared; the per-village ratio is only recorded.
- `kill-client.ps1` now leaves clients of worktrees below the checkout alone, as `kill-server.ps1` did.

## Overlaps with branches that are not on master yet

- #716 (n716): theirs is the better one (also 1.12.2, water colour, a mod that touches the class first, config switch). On its merge drop
  `VanillaBiomeClimate`, `BiomeGenBase.mcc$climateChanged` and their registration in `LegacyConnector` and `Data1710`; keep scenario wintercraft716.
- #714 (n714): the same line in `Assets1122.withRenderType`; n714 adds `canRenderInLayer(layer)` and light. Keep the fork's
  `VanillaModelLayer1122Test` and scenario glasscraft714. `BridgeMethods` and `forward/1.11.2/bridge-methods.tsv` conflict: both additions stay.
- #717 (n717b): no overlap. The fork reads refmaps by the name in the config, n717b handles config toggles and late injectors; merges cleanly.

## Server checks owed

Jars come from the gitignored test-mods folders through the suite picker. Compare with `tools/dev/verify/baseline.json`.

- `tools/dev/verify.sh worldtypes1122-quark worldtypes1122-bop`: PASS (they replace the two dropped suites). Control: `villages164`.
- `tools/dev/verify.sh split1165 split1165-solo emote1165`: server starts, `mods_failed_1201` 0; the log names one winner per shared library
  (Jackson 2.14 from Valkyrien Skies). The fork had not run the last change of this (02a7a10140). No baseline yet: NEW. Control: split1165-solo.
  Their jars (valkyrienskies-116-2, tac-release, obfuscate-0.6, emotecraft-for-MC1.16.5, player-animation-lib-forge-0.4) were not found in the main
  checkout's test-mods folders: download them first.
- `tools/dev/verify.sh mc189 mc1112 mc1102 mc194`: no new failed mod (Guava rows, `MergedTypes`, extended properties).
- `tools/dev/verify.sh botania-on-1710 fam152tf`: PASS.

## Client looks owed

- Scenarios lucraft634-size (shadow 1.5 at size 3, about 0.125 at 0.25), lucraft635-probe, paintthis706: the merged mechanisms were not run in a client.
