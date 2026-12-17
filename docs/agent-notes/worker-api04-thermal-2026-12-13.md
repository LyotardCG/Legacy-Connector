# Worker notes 2026-12-13: Addon API 0.4 and Thermal ore generation

Branch: `worktree-agent-ae5e74802232bc6b4` (worktree `.claude/worktrees/agent-ae5e74802232bc6b4`).

## Task B: Addon API 0.4 (requests R1, R2, R3 of Legacy-Connector-Extras `docs/api-requests.md`)

`LegacyApi.API_VERSION` is "0.4". Additions only; one behavioural note: `LegacyPhase` has a new constant `INTER_MOD` between `DISCOVERED` and
`REGISTERED` (an exhaustive `switch` over the phases in an add-on needs a case; `runWhen(REGISTERED, ...)` and the other uses are unaffected).

### R1 `org.kylepitcock.legacyconnector.api.LegacyOreDictionary`

```java
public static List<String> names(LegacyVersion version);                    // sorted, names with at least one stack
public static List<ItemStack> stacks(String oreName, LegacyVersion version); // modern stacks, wildcard -> damage 0, no duplicates, count 1
public static List<String> namesOf(ItemStack stack);                          // empty for vanilla / modern items
public static Optional<ResourceLocation> iconOf(ItemStack stack);            // "domain:name" of setTextureName (1.4.7-1.7.10 only)
```

Versions: 1.7.10, 1.6.4, 1.5.2, 1.4.7, 1.2.5 share ONE dictionary (the 1.7.10 shim's), so each answers the same list; 1.12.2 has its own;
1.20.1 and Beta 1.7.3 answer empty. Differences from the request: `names`/`stacks` return what the version's dictionary holds, which includes
the layer's own entries for vanilla and modern ore blocks (the mods see those too; a per-mod filter is not possible, the registrations do not
record the registering mod). `iconOf` is empty for 1.12.2 (textures are named in model files, not in code). `namesOf` answers by the version
of the stack's owner (`LegacyApi.versionOf`), through the version's `getOreIDs` (so it also includes names derived from modern tags).
Implementation: `api/internal/OreViews`.

### R2 `LegacyToolMaterials`

```java
public record Material(String name, int harvestLevel, int uses, float efficiency, float damage, int enchantability, ItemStack repairItem) {}
public static List<Material> of(LegacyVersion version);
```

As requested. Vanilla materials come first (WOOD, STONE, IRON, EMERALD or DIAMOND, GOLD), then additions in enum order (`EnumHelper`).
`repairItem` is `ItemStack.EMPTY` when none is set (not null). 1.4.7 to 1.7.10 share the 1.7.10 enum; Beta (fixed vanilla enum) and 1.20.1 (native
`Tier`) answer empty. Implementation: `api/internal/ToolViews`.

### R3 `LegacyAddon.onLegacyInterMod` (shape differs slightly from the request)

```java
// LegacyAddon
default void onLegacyInterMod(LegacyImc imc) {}
// LegacyImc (interface, implemented by the core)
boolean send(String targetLegacyModId, String key, String stringValue);
boolean send(String targetLegacyModId, String key, CompoundTag nbt);
boolean send(String targetLegacyModId, String key, ItemStack stack);
```

Differences: the methods return `boolean` (true = queued for a loaded legacy mod; false = unknown/failed target, Beta, or the phase has ended) instead
of `void`; a new phase `LegacyPhase.INTER_MOD` (the request's "new phase boundary") plus a mod-bus event `event.LegacyInterModEvent` (`imc()`) and
`runWhen(INTER_MOD, ...)` work too. `LegacyImc` is only valid during the phase. Messages are queued after the legacy mods' own, delivered per mod in the
mod's normal IMC step (after every init, before any postInit); sender id is `"legacyconnector"`. Target = legacy id as declared or the NeoForge id.
Forge 1.20.1 targets get a NeoForge `InterModComms` message. Hook: `LegacyLifecycle.runPhases` calls `AddonHost.enter(INTER_MOD)` right before
`phase(mods, "imc", ...)` (and between `DISCOVERED` and `REGISTERED` in the 1.20.1-only path). Core: `CrossImc.deliverFromAddon` (works with
`crossVersion` off), `api/internal/ImcSender`.

`LegacySupport` has four new features (`ORE_DICTIONARY_VIEW`, `ORE_ICON`, `TOOL_MATERIALS`, `INTER_MOD_MESSAGES`); the doc table in `docs/wiki/Addon-API.md`
is regenerated. Tests: `src/test/java/.../api/Api04Test.java`, `LegacySupportTest`, `ApiSignatureTest`.

Not tried in a game with a real add-on or the real mods (IMC delivery to a hosted mod, repair items of mod materials).

## Task A: Thermal ore generation

Issues #311 (1.12.2) and #293 (1.7.10) share one defect for the heights; the textures are 1.12.2 only.

### Ore heights (reworked after the owner's "leave no gaps"; server-checked on 1.12.2)

Cause of the report: the default `deepLayer.mode = shifted` wrote every ore of a generator with legacy y=0 at -64 (ore heights = mod's - 64). Thermal copper
(40-75, `copper_high` 48-96) therefore ended at -24..32.
Rule now (default `deepLayer.spread = true`, `core/worldgen/OreSpread`, used by `World.mcc$refuseOrePartition` 1.12.2 and `World.mcc$splitDrops` 1.7.10): the two
runs of a generator are partitioned per VEIN. A vein is the run of ore writes within 10 blocks of its first write. First block at/above legacy y=64: stays at its
height (normal run). Below: a hash of its start position puts it at its own height (legacy 0-63 = modern 0-63) or at the bottom (modern -64..-1), whole, also where it
reaches above y=64. Bedrock-floor ores (bedrock ore, depth rock, #380) are never spread. `deepLayer.spread=false` = old pure shift. `split` mode, 1.4.7-1.6.4
default and mod dimensions with other floors take other branches and are unchanged. Nothing in the path throws (pure arithmetic).
Difference from the stretch idea: no distortion (a stretch of 0-63 over -64..63 would double veins in height); the spread is by coin per vein, so every legacy
layer below 64 has veins in both halves. A mod's range that starts above 0 (copper 40+) still leaves modern 0..39 without copper because the mod had none there.
Density: ore per chunk is the mod's own, but 64 legacy layers now cover 128 modern ones, so about half per layer; ores meant for y 64+ keep their density but only
where the real terrain has stone (the normal run reads the real world: plains at y 64-70 are mostly air, as in the legacy world). Where the runs disagree
about a vein's first block a vein can be doubled or lost (rare; see the totals below: about -4 to -16%).

Server check (1.12.2, seed 1710, 11x11 chunks, Thermal Foundation 2.6.7.1 + CoFHCore/CoFHWorld/CCL/RedstoneFlux; `tools/dev/ore-probe.sh` works in Git Bash;
`ore-connectivity.js` now writes per-type y histograms `yhist` and separates 1.12.2 metas). Ore blocks by modern y range, before (`deepLayer.spread=false`) / after:
copper total 9690 / 8140: [-64,0) 5183 / 2453, [0,32) 4506 / 105, [32,64) 0 / 2870, [64,100) 1 / 2712 (max y 95 / 95)
tin 5422 / 5287: [-64,0) 5215 / 2537, [0,32) 197 / 1006, [32,64) 10 / 1575, [64,100) 0 / 169
silver 2541 / 2372: [-64,0) 2541 / 1260, [0,32) 0 / 1109, [32,64) 0 / 3
lead 2741 / 2641: [-64,0) 2741 / 1322, [0,32) 0 / 1262, [32,64) 0 / 57
Not verified: 1.7.10 (same logic, no server run), any client look.

### Textures (1.12.2; fixed in code, unit-tested on a synthetic strip, not seen in a client)

Cause: Thermal's `ore_fluid_*` textures are animation strips (16 x 16*n with a .mcmeta) and have "ore" in their names. `TextureModernizer` (which replaces
old vanilla backgrounds under mod painting; netherrack, end_stone, sand, red_sand and gravel are all in its fingerprint table) skipped both: animated
textures (a .mcmeta next to the png, and non-square images) and ore-named ones (those belong to `OreBackgrounds`, which only runs for the 1.7.10 family in
`Assets1710`, so nothing modernized 1.12.2 ore textures at all; stone ores of 1.12.2 had the old stone too).
Fix: `TextureModernizer` classifies and applies animation strips frame by frame (`classify(path, png, skipOres)`, `scan(zip, skipOres)`, VERSION 2 so the
cached scans are redone); `ModernizedTextures` scans the ore-named textures of 1.12.2 jars (`modernizesOres`: all mods of the file are 1.12.2 and
`oreBackgrounds.enabled`/the keep flag are not off; a host set to `legacy` for stone, netherrack or endStone is honoured) and copies the .mcmeta next to
a replaced strip (the pack that provides a texture provides its animation data). Effect: energized netherrack, resonant end stone, both oil sands and, as
a consequence, every 1.12.2 ore on stone get the modern background; 1.7.10 behaviour unchanged. Limits: a custom `oreBackgrounds.stone = <texture>` host is not
applied to 1.12.2 (the modern stone is used); gravel is replaced like any base (the reporter could not tell).

Oil sand in deepslate: not a defect. The mod's JSON (`02_thermalfoundation_oil.json`) lets the `oil_sand` geode and `oil_sand_clathrate` replace sand,
sandstone AND stone at heights 10-80 under SANDY biomes; with the shift that is -54..16, i.e. deepslate level (the deepslate variant is made by TwinOres).
Red oil sand in Badlands: not a defect either. `thermalfoundation:ore_fluid` has the type `crude_oil_red_sand`, but none of the three world files
(`01_ores`, `02_oil`, `03_clathrates`) generates it, so the original mod never placed it (it is only a block; the oil sand generator in a Badlands, which
is SANDY in the 1.12 dictionary, places the ordinary oil sand). `oil_shale_clathrate` does use MESA and the dictionary has it.

### Can #293 be closed

The reporter confirmed every other 1.7.10 point (icon flicker, Augment screen, state loss, Florbs, buckets, covers, furnace) in his posts of 2026-12-13 and
the only thing left he named was the ore height. Once the nightly with this fix is retested for the ore heights (copper to 96) it can be closed; the
tin/lead/silver being deepslate-only (see above) is the documented rule and should be explained in the comment, not left as a surprise.

## What is left

- Server check of the ore heights with Thermal Foundation 1.12.2 (`test-mods-issues/311/ThermalFoundation-1.12.2-2.6.7.1-universal.jar` in the main checkout,
  needs CoFHCore, CoFHWorld, CodeChickenLib, RedstoneFlux next to it) and of the 1.7.10 jar; client look at the oil sand and netherrack textures.


### Follow-up: multi-shift spread (deepLayer.spreadSteps, default 5)
The two-pass version left modern [0,32) nearly empty for copper (range starts at 40). Now N-1 deep passes (shift 0, -16, -32, -48, -64 for N=5; placed feature
`<id>_s<k>` with above_bottom k*step), veins chosen by hash among N passes (`OreSpread.veinPass`; pass index from the shift and the dimension bottom, so dimensions
with another floor get fewer passes). Bedrock ores: only the bottom pass. Anchor reset at each pass start. 1.7.10: same, plus the catch-all `runUncovered` loops all passes.
Timing (spawn-area generation, `Time elapsed`, single runs, Thermal Foundation 1.12.2): off 3319 ms, N=2 3551, N=3 3675, N=5 3925 ms. No heavier jar set was available.
Histogram, ore blocks per band [-64,0) [0,16) [16,32) [32,48) [48,64) [64,100), 121 chunks, N=5: copper 1149 1151 1023 1213 1024 2583; tin 2193 1020 963 809 218 67;
silver 1492 441 326 1 0 0 (own range 5-30); lead 1662 558 381 30 0 0 (10-35). N=2 for comparison: copper 2437 105 0 730 2142 2709. Pure shift: copper 5167 2921 1564 0 0 1.
Blocks per chunk (N=5 / pure shift): copper 67.3/79.8, tin 43.6/44.7, silver 18.7/21.1, lead 21.7/22.6.
