# Client verification pass, 2026-12-13 (worker: client)

Screenshots (copies): `docs/agent-notes/shots-client-verify-2026-12-13/`; originals `run-screenshots/control/out/` of the worktree (gitignored).
Client from a worktree, jars in `run-screenshots/mods`, driven by js + command files (helpers were scratch scripts).

OreSpawn 1.7.10-20.3 (#516)
- 15 crops: SEEN (os15: radish, lettuce, tomato, corn planted on farmland).
- 16 Ultimate Sword: SEEN solid tip (os16f, dropped item next to a diamond sword). Faint-pixel rule only checked on OreSpawn items.
- 17 glint on Enchanted Golden Apple Cow: SEEN BROKEN, not fixed. `shouldRenderPass` returns 31 (pass 3) and `renderPassGlint` runs, but nothing is visible
  (two frames identical). Changing the depth func EQUAL to LEQUAL did not help (reverted). Next: log what RenderContext emits for the glint draws.
- 18 tooltips: Rose 11, Ruby/Amethyst/Ultimate swords 21/16/41, axes 20/15/40 match; pickaxes were one low: fixed (1.7.10 `ItemPickaxe(ToolMaterial)` used 1.0F, 1.7.10 is 2.0F), commit 8b03432df, now 19/14/39.
- 19 Firefly tail: SEEN blinking yellow tail on a dark body at night (os19e, m19).
- 20 giant ore tree: out-of-region writes are deferred (hundreds of thousands pending for chunks beyond the generated area, applied when a chunk loads), so trees are not cut at 3x3.
  An isolated tree measured right after generation looked cut at 3x3, but that was before the deferred writes were applied; not re-measured on a single tree. (Test used a copy of OS.jar with the tree odds raised: addHugeTree nextInt(50) -> 1, branch roll -> 0.)
- 21 King/Queen GuardMode: SEEN 40 kings and 44 queens generated, all GuardMode 1 (same patched jar).
- 13 villagers: 11 villagers in the Villages dimension after 121 chunks; village is a sky village (os13).

The Erebus 1.0.32 (#526), all SEEN: spawns around (2000,2000) after killing all (156 entities after 90 s; test world was peaceful with doMobSpawning false, both had to be changed),
portal from the overworld at y=100 arrives at y=100.0, antlion maze corridors at y=16 (er3c), water striders on stone keep y constant, ambient light 0.1 like the Nether (er0 vs ne0).
Portal test needs two adjacent `erebus:portal` blocks between full blocks (the block removes itself otherwise).

Monster Expansion (#527): SEEN skrythe summoned in survival walked to the player and killed it ("Dev was slain by Skrythe"), no Ticking entity, no "its tick needs".

Botania r1.10 1.12.2 (#470 cosmetics): Lexica held (first/third person) looks plausible, no defect identified (bo_lex1, bo_lex3, opening animation not tested).
Mana spreader placed by command: the block outline shows but NOTHING is drawn (pools and pylons beside it render): TESR `RenderTileSpreader` returns early or draws nothing;
suspects: `world.isBlockLoaded` or `getBlockState().getBlock() == ModBlocks.spreader` in the TESR. Laputa shard used on grass: 40+ `botania:mana_burst` entities, no visible blocks. Not diagnosed.

Not tested: Stygian End (#525), ShinColle (#486), Botania 1.20.1 (#513).

## Second client pass (same day, worker: client2)

Botania r1.10 1.12.2 (#470), plain client (NOPERF), flat and normal world:
- Mana spreader: SEEN WORKING (placed by command, and by right-click with the item): dark wood cube with the green core, rotating. The earlier
  "draws nothing" was not reproduced (bo470-spreader.png). Pool next to it renders too.
- Laputa shard: SEEN WORKING. 23+ `botania:mana_burst` entities, cyan wisp beams with block-dust particles of the lifted block's texture, lifted blocks land
  at y=183-191 as textured real blocks (grass, dirt, sand, planks, stone). No white boxes.
- Lexica opens with `mc.gameMode.useItem` (GUI, held book animation render). The `use` verb of the control session only does useItemOn, so it never opens it.
- White boxes of the reporter (Gaia fight): NOT reproduced; the Gaia fight cannot be started by `/summon` (doppleganger removes itself without an arena).
  The perf mod set (`run-perfmods`) does not start with this dev NeoForge: Sodium wants 21.1.262, `gradle.properties` `neo_version=21.1.258`.

OreSpawn glint (#516 point 17), Enchanted Golden Apple Cow, NOT FIXED, findings:
- The renderer returns 31 on pass 3; `renderPassGlint` runs, 2 x (6 parts) glint draws go through `RenderContext.modelBuffer()` with blend (768,1) additive,
  depth func EQUAL, colour writes on, texture matrix scrolling, the same poses as the body draws (logged), type `additiveCutout`.
- With depth func ALWAYS the glint is visible; EQUAL and LEQUAL without bias show nothing; GREATER and GEQUAL show it all over the body. So the depth
  buffer at the body's pixels holds values NEARER than what the glint draw produces. LEQUAL with `polygonOffset(-100,-100000)` shows it (the cow was drawn at 4 m);
  at 14 m units -10000 are enough. A bias that large leaks the glint through a stone wall 1.5 blocks behind (-20,-20000 already did): not shippable,
  commit 01bc59d52 is reverted.
- Ruled out: baked display lists (switching them off changes nothing), the position expression of the fixed-function vertex shaders (made identical to the vanilla
  `ProjMat * ModelViewMat * Position`, no change), armour layering (false), polygon offset leaks, pose differences (identical).
- Open: why the stored depth is nearer by 6e-4..6e-3 (window depth). Next ideas: read the depth buffer at a cow pixel right after the entity pass (a glReadPixels on the
  render thread after the frame returned 1.0: the buffer is cleared by then), compare with a vanilla entity at the same spot, check whether the body draws
  flush in another stage with a different `RenderSystem` model-view/projection than the glint flush (the glint type is a non-fixed `sortOnUpload` buffer).

Stygian End (#525, 1.12.2, `stygian.jar`): SEEN. The End is generated by `WorldProviderEndBiomes`, biomes `stygian:stygian_growth`, `stygian:acidic_plains` and
`minecraft:end_midlands` at 1000..1400 blocks out, blocks endobsidian/endgrass/endtallgrass/endleaves/endlog/endcactus plus chorus; purpur gateway-like frames visible (st525-end.png).
BROKEN and FIXED (e8ec2fbba): no dragon ever spawned (`getDragonFight()` null, no `ender_dragon`): the mod's provider keeps its own `DragonFightManager`, which Forge ticked
through `WorldProvider.onWorldUpdateEntities` every world tick and nobody called here. Now `EventBridge1122.worldTick` calls it; with it the dragon and its boss bar appear
(st525-dragon-bar.png). Not checked: crystals/pillars (none visible near the centre), End cities, outer islands, a full fight.

ShinColle-kai 1.3.0 (#486, 1.20.1): SEEN. `shincolle_kai:desk` and `shincolle_kai:small_shipyard` render as blocks (dark desk with legs, dark stepped shipyard) and their
item icons show in the hotbar/creative inventory; ship entities (`destroyer_ikazuchi`, `bb_nagato`) render, but LYING ON THE SIDE on the ground and burning in daylight
(pose STANDING, alive) - the posture is probably a model rotation defect, not investigated (sc486-ship-blocks.png). Spawn eggs in the inventory not checked.

Botania 1.20.1-456 (#513, needs Patchouli 1.21.1 and Curios; Curios 9.6.1 needs NeoForge 21.1.265 so 9.2.0 was used with the dev 21.1.258): BROKEN and FIXED.
The game crashed on creating a world: `IllegalClassLoadError: vazkii.botania.mixin.RecipeManagerAccessor is in a defined mixin package ... cannot be referenced directly`.
Cause: `Mixin1201` took an accessor interface whose accessors 1.21.1 lacks out of the mixin config (and stripped `@Mixin`), leaving a plain class in the mod's mixin
package, which Mixin refuses to load; Botania casts to it. Fix: the (emptied) interface stays a mixin of its target. After it a new world starts (bo513-world.png);
what is left: `RecipeManagerAccessor.botania_getAll(RecipeType)` (the invoker of `RecipeManager.byType`) is soft-linked, so Patchouli logs "Error loading and compiling book botania:lexicon,
using empty contents": the Lexica Botania book is empty. The offline audit: `logs/legacyconnector-report.txt` has the "audit (translation-time ...)" line under each legacy jar and
`logs/legacyconnector-audit.json` exists: yes.

Not done: #516 point 20 (giant ore tree re-measure).
