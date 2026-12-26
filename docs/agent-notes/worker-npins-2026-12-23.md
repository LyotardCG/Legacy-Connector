# npins, 2026-12-23: more tests with pinned jars

Worker npins (Opus 5.6), branch `npins`. Manifests, suites and scenarios only, no Java. Nothing here was run in a game or a server.

- Pinned as they are: `tetra1201-chunk-tag`, `draconic1201-tools`; with exact file names in their `mods:` lines `respawn-fluid1122`, `ingredients1122`,
  `ownitems-drops1122` (its Redstone Flux line went: the layer never loads that jar; Draconic Evolution needs BrandonsCore 2.4.19, the loose name took 2.4.18).
- Smaller or replaced, each saying in its header what it does not cover: `pickup1182-rules`, `names1710-flowers`, `itemculling1710-botania`,
  `ownitems-drops1710-tcon`, `ownitems1710-tcon`, `ownitems1122-uel`; suites `mc1182-modrinth`, `smoke-small1122-modrinth`, `b173-ee355`, `b173-aether102`.
- `mc1132` was pinned already.
- Not on Modrinth (2026-12-23, by hash and by name), so these stay local: Reika's mods, Thaumcraft, Baubles, Magic Cookies, The Betweenlands, Applied
  Energistics 2 before 1.18, Railcraft, Twilight Forest before 1.12, MineFactory Reloaded, CoFH Core before 1.16, Farsight and Cupboard, Croptopia, Artifacts and
  Expandability for 1.18.2, Aquaculture for 1.18.2, the 1.2.5 jars of `mc125`, and all Beta 1.7.3 jars of `b173-content` and `b173-small` except Equivalent Exchange 3.55.

The new suites have no baseline: they are only checked for failures.

## Server checks owed

```checks
check: npins-mc1182-modrinth
suite: mc1182-modrinth
expect: mods_failed == 0

check: npins-smoke-small1122-modrinth
suite: smoke-small1122-modrinth
expect: mods_failed == 0

check: npins-b173-ee355
suite: b173-ee355
expect: mods_failed == 0

check: npins-b173-aether102
suite: b173-aether102
expect: mods_failed == 0
```
