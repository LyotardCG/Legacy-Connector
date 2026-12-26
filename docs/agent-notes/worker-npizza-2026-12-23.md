# Worker npizza, 2026-12-23 (#151, Fisk's Superheroes 1.7.10; Opus 5.6)

Coding only: nothing here ran in a game or on a server. Unit tests ran in a standalone runner.

- **Pizza box**: every box of the mod's model has no thickness (two faces in one plane) and the mod switches `GL_CULL_FACE` on around it. Model boxes in the
  world ignored the state. They follow it now (1.7.10 family, 1.12.2 family: one `RenderContext`). In a tile entity's or non-living entity's renderer that
  sets nothing, only the boxes without thickness are culled (`RenderContext.startCulled`), as the old games had culling on there; the rest stays two-sided.
  Side effect to look at: items a mod draws with model boxes in the first-person hand, dropped and framed, and boxes drawn in `RenderWorldLastEvent`, were
  already marked as culled and now are. Worn armour (`armorLayering`) stays two-sided.
- **Filter button**: on a tab 1.7.10 has none for, the creative stand-in answered the index of the last tab a mod selected itself. It answers a stand-in tab's
  index now, and the private static field follows each tab change. 1.12.2 answered a stand-in already; only its private static field, read by
  reflection, still keeps the last tab a mod selected.

## Server checks owed

None on a server. Client scenarios (group `new`): `fisk1710-filter-tab`, `fisk1710-pizza-box`; as a check for boxes that lost a face:
`itemculling1710`, `itemculling1710-botania` (batch branch), `fisk1710-hand`, `fisk1710-heropack`, and a render oracle run.
