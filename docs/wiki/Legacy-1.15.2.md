# Legacy 1.15.2 (alpha, started 2026-12-21)

Forge 1.15.2 mods (Forge 31; Forge 29 and 30 jars, 1.15 and 1.15.1, come along) run through the in-place Forge pipeline as one more forward stage in front of 1.16.5:
the jar gets Mojang's 1.15.2 names, is translated with the 1.15.2 to 1.16.5 tables (**forward stage A0**), then goes through A1 (1.16.5 to 1.17.1), A2, B, C and D
([Legacy-1.16.5](Legacy-1.16.5.md)). There is no shim of its own. The measurements and the plan are in [Legacy-1.15.2-Estimate](Legacy-1.15.2-Estimate.md).

Status: recognition, the name step and the first table rows exist. **Nothing has been played in a game client, and no server has loaded a 1.15.2 jar yet.**

## How a jar is recognised

`loader/.../Mc1152Jars`, asked by `LegacyJarInspector.inspectForge1201` before `Mc1165Jars` (whose rule "classes with MCP names and no Mojang ones are 1.16.5" would take them).
`LegacyJar.version` = `V1_20_1`, `LegacyJar.sourceVersion` = `V1_15_2`. A `mods.toml` jar is a 1.15.2 jar when

- its `minecraft` range contains a 1.15 version and no 1.16 or later one (`[1.15.2,1.16)`, `1.15.2`), and its classes use no MCP class only 1.16 has or Mojang-named package;
- it has no (or a wide) range and needs Forge 29 to 31 under the same class conditions;
- or it has neither and sits in `mods/1.15.2/`.

A range that holds 1.16 as well (`[1.15.2,)`) and a 1.16 build that kept its 1.15 template's range stay with `Mc1165Jars`. Switch: `versions.minecraft1152`
(default `true`), system property `-Dlegacyconnector.mc1152`. The translation cache key carries the source version.

## Names and tables

- Name step: `transform.Mcp1165Names.get("1.15.2")` renames MCP classes and `func_`/`field_` ids to Mojang's 1.15.2 names, with tables built at build time (never committed) by
  `:loader:genSrgMojang1152` from MCPConfig `1.15.2-20200515.085601` and Mojang's 1.15.2 `client.txt` (SHA-1 checked), written to `legacyconnector/mappings/1.15.2/`. A 1.15.2 jar's ids are
  all 1.15.2's, so `SrgMojangTable.loadChain` lets the 1.15.2 table win over 1.16.5's.
- Stage A0: `ForwardStage.A0_1152`, tables `legacyconnector/forward/1.15.2/` (same files as the neighbouring stages; keys are Mojang 1.15.2 names, rows name the final classes), helpers
  in `org/kylepitcock/legacyconnector/v1_15_2/migrate/` (none yet).
- Offline delta: `py -3 tools/compat/forward_delta_mojang.py test-mods-1152 --work <cache dir>` (the same tool serves any pair of versions it has sources for).

## Corpus (2026-12-21)

`tools/compat/fetch_probe_mods.py 1.15.2 test-mods-1152` (Modrinth, 200 jars, gitignored). Against 1.16.5: 47 of 200 jars have no gap, 82 at most 3 gap symbols, 120 at most 10;
506 changed-signature, 398 missing-member, 95 missing-class, 125 removed-override symbols. Top rows and the plan: [the estimate](Legacy-1.15.2-Estimate.md).

## Done / next

Done: recognition, toggle, name step, class moves (UseOnContext, BlockPlaceContext, Block$Properties, Language, FishingHook, ...), the first member renames (`getColoredString`, `canDestroySpecial`, `isUnderLiquid`, recipe builders).
Next, in the order of the estimate: text components and `Style`, `PoseStack` rendering overrides, `Dimension`/`DimensionType`, attributes, tags, world generation (`Feature` constructors, `Biome` building).
Limits: Realms classes are not carried; dimension mods (`ModDimension`) need adapters not written yet; `Style` mutators (1.15 mutates, 1.16 copies) need a stand-in, not a rename.
