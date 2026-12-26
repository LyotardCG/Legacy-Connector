# World generation, structures, fluids and input

Back to [Home](Home.md); see also [Mod dimensions](Mod-Dimensions.md).

## World generation

Legacy biomes (for example Biomes O' Plenty's) become real 1.21 biomes, generated as data (they also join the vanilla biome tags of the vanilla biome they are modelled on, so vanilla structures, mob spawns and biome modifiers apply to them): climate, colours, and the
ores, caves and small plants of the closest vanilla biome. Trees and grass come from the legacy biome itself: its
decorator runs the legacy passes (the biome's own tree and plant generators) and its extra features, gated by Forge's
terrain-gen events as on 1.7.10. Mods' `IWorldGenerator`s (ores, structures) run for every chunk.
As on 1.7.10/1.12.2 they run in every dimension and filter by `world.provider` themselves; the `chunkGenerator` argument they get is an
instance of the class the legacy game passed there (`ChunkProviderHell`/`ChunkGeneratorHell` in the Nether, `...End` in the End,
`...Generate`/`...Overworld` or `...Flat` in the overworld; a do-nothing stand-in, `GeneratorProviders1710`/`1122`), because many mods
split the dimensions with `instanceof` and let the overworld be the default branch.

**Void columns (the End).** A generator sees what the old games showed: air below y=0, `getHeightValue`/`getHeight` 0, `getTopSolidOrLiquidBlock` and
`getPrecipitationHeight` -1, and in 1.12.2 a sea level of 63 in the End and the Nether. (A running world answers one bedrock layer under its lowest
block, which ends unbounded downward scans; for generators that layer is 256 blocks deeper, `core/worldgen/WorldFloor`, because "is the block under the
surface solid" had to say no in the void, #307.) The End gets the populate and ore events but no `DecorateBiomeEvent`, as its decorator posted none.
The Nether gets what Forge's Nether generators posted, in their order: no `OreGenEvent.Pre`/`Post`, the `Populate` kinds lava, fire and glowstone
(1.12.2 also magma and trapped lava, after populate Post), `Decorate` for `SHROOM` only, quartz through the ore gate.
`ReplaceBiomeBlocks` goes out in all three vanilla dimensions between the bare terrain and the surface (`NoiseSurfaceHookMixin`; 1.7.10 in block arrays, 128 high in the
Nether and the End, 1.12.2 in a `ChunkPrimer`): only blocks a handler changed are written back, and `DENY` skips the modern surface. The overworld gets the `Populate` kinds (lake by chance, lava, dungeon, animals, ice) and every `Decorate` kind in the order of
Forge's decorator (`TerrainEvents1710`/`1122.overworld`): Botania's flowers and Actually Additions' wild plants generate from them. A chunk of a legacy biome
gets the decoration events from its own decorator, a mod dimension from its own generator. Besides the ore kinds (`VanillaOreGate`)
only two kinds stop the modern feature when a mod denies them: `Populate` `DUNGEON` (monster rooms) and `ICE` (the top layer freeze), in 1.7.10 and the versions on it and in
1.8.9 to 1.12.2 (`core/worldgen/DeniedKinds`, switch `worldgen.deniedKinds`). Each goes out once per chunk: when the first feature of the kind is about to be placed, which is
before `Populate.Pre`, or else with the other population events. A handler that throws has not denied. Every other `Populate` or `Decorate` kind that is denied leaves the
modern feature in place.
Failures of legacy code on these paths are logged through `core/worldgen/GenerationFailures`: mod, place and stack once per failing thing, then at
powers of two.

The world's own generator, `WorldServer.theChunkProviderServer.currentChunkProvider` (1.7.10), is the mod's chunk provider in a legacy
mod dimension. In every other server world it is created on first read: an instance of the same vanilla class, backed by the level's
modern `ChunkGenerator` (`ModernTerrain1710`). Mods use it to regenerate or inspect a chunk's original terrain. Its `provideChunk`
runs biomes, noise and surface on a detached proto chunk and returns a detached legacy array chunk, so it never writes to the world
and the terrain matches the world's, except for carvers and features. Its `populate` runs the level's biome decoration on a loaded
chunk (server thread only) without the legacy world generators: as in 1.7.10, those come from `GameRegistry.generateWorld`, which
callers run separately.

### Where legacy biomes generate

In a default world, legacy biomes enter the overworld the way a modern biome mod adds its biomes: as climate parameter points
of the multi-noise biome source (`core/worldgen/BiomePlacement`, data from `v1_7_10/bridge/LegacyBiomeClimate`).

- **Climate points.** Each legacy biome is modelled on one vanilla land biome, its *analog*. The analog is picked from the
  biome's Forge `BiomeDictionary` tags first (MESA: badlands, SNOWY/FROZEN: snowy taiga or snowy plains, JUNGLE, SWAMP,
  SAVANNA, SANDY with HOT or DRY: desert, MOUNTAIN: windswept hills or forest, CONIFEROUS: taiga, SPOOKY or DENSE forest:
  dark forest, FOREST, PLAINS). If no tag decides it, its temperature, rainfall, height (`rootHeight`), tree count and the
  `BiomeManager` climate lists it is in (DESERT, WARM, COOL, ICY) decide. The legacy biome takes a share of every vanilla
  parameter point of its analog: the point's humidity interval is cut into consecutive pieces, one per biome, sized by weight.
  Ocean, river, beach, Nether and End biomes are not placed, because the legacy layers also left water and shores to the terrain.
- **Weights.** A biome's weight is the sum of its entry weights in Forge's `BiomeManager` lists, which is what
  `GenLayerBiome` drew from on 1.7.10. Mod biomes in no list never generated in a 1.7.10 default overworld (they belong to
  the mod's own dimension or world type), so they are not placed here. The log lists both groups once
  ("Legacy biome climate placement ...").
- **With TerraBlender installed (the default way).** TerraBlender (LGPL-3.0) is optional and not bundled. The legacy biomes form TerraBlender overworld
  regions (`compat/terrablender/LegacyRegion`), which it mixes with the vanilla region and other mods' regions (Biomes O' Plenty...). Each region
  holds the vanilla layout with all points of an analog given to one legacy biome modelled on it (`BiomePlacement.region`): there are as many
  regions as the most crowded analog has biomes (at most 16), a biome gets regions in proportion to its weight, and the analog keeps some where
  there are spare ones. The regions' total weight is the total legacy weight / 3, clamped to 1-12 and at least the region count (TerraBlender's
  vanilla region has weight 10).
- **Without TerraBlender** Legacy Connector places them itself (`core/worldgen/OwnBiomePlacement`). `BiomeAreas` divides the world into irregular areas
  about 512 blocks wide. In each area the legacy biomes of an analog and the analog itself (weight 20) compete by weight (`LegacyBiomeLayout`), so a
  biome gets exactly its share of the analog's land, and adding a mod only changes the areas its biomes win. The world's own biome is looked up first
  and replaced only where a legacy biome wins: other world mods' biomes stay everywhere else, and oceans, rivers, shores, peaks and caves always do.
  The legacy biomes join the biome source's list, so their trees, ores and structures generate. It applies to dimensions of the type
  `minecraft:overworld` with a multi-noise biome source. 1.16 biomes' own surface builders join the surface rules through
  `v1_16_5/world/OverworldSurface1165`.
- The two draw different maps: adding or removing TerraBlender in an existing world moves biome borders in chunks that are generated afterwards. Mods
  made for 1.18.2 to 1.20.1 that use TerraBlender themselves still need it installed.
- Earlier ways that did not work: cutting the points' humidity interval into one slice per biome showed as thin bands of many biomes side by side
  (#357), and points added to the `minecraft:overworld` parameter list landed in thin river-shaped bands with Tectonic and Terralith (#175).
- `legacyBiomeFrequency` (config, default 1.0) scales the weights either way. Biomes in no `BiomeManager` list (Thaumcraft's Eerie and Eldritch) never
  generated in the 1.7.10 overworld and are not placed.
- **Hill variants (1.16.5).** 1.16's hills layer turned the inside of a biome's areas into its hill variant; mods add theirs by hooking that layer
  (abnormals_core's `HillsLayerMixin`, which applies to the layer's 1.16 hills layer). The vanilla overworld runs no layer stack, so each placed 1.16
  biome is asked once for its variant (`v1_16_5/newbiome/HillVariants1165`: one pixel of the hills layer inside an area of that biome alone), and the
  variant takes the biome's points on hilly terrain (erosion bands 1 and 2, -0.78 to -0.2225), where 1.21's terrain has the relief the variant had.
  The biome keeps its other points. As with flat biomes, the terrain follows the climate point, so this is how the variant keeps its hills.

Biome registry ids are unchanged (`thaumcraft:magical_forest`, ...), so existing worlds keep their already generated biomes.
New chunks of worlds made with older versions use the new placement, so biome borders can show where old and new chunks meet.
"Biome sample around spawn (mode): N of M points are legacy biomes {...}" in the server log samples the overworld source.

### Vanilla biomes a legacy mod changes

Mods of 1.12.2 and older change a vanilla biome's climate by writing its fields (`BiomeGenBase.birchForest.temperature = 0F`,
`setEnableSnow()`); snow then falls there, and grass and leaves take the cold colours, since the colour maps read the temperature (Wintercraft
does this to most biomes in December and January, issue #716). The shims record each game biome's climate before any mod runs; each vanilla biome a mod
changed gets a biome modifier `legacyconnector:legacy_climate` (`core/worldgen/LegacyClimateModifier`, MODIFY phase) with the changed temperature,
rainfall, precipitation and water colour. Where several legacy biomes generate as one modern biome (Desert and Desert Hills), the main one decides.
Biomes no legacy mod changed, and every modded biome, are left alone; the client gets the change with the synced biome registry. The server log names
each changed biome ("A legacy mod (1710) changed the climate of ..."). Config: `legacy.biomeClimate`.

A 1.7.10 mod could also put a biome of its own in a vanilla one's place (`BiomeGenBase.getBiomeGenArray()[id] = mine`; Biomes O' Plenty does this to
most vanilla biomes). The world then still has `minecraft:forest`, and a biome modifier adds the feature `legacyconnector:legacy_vanilla_biome` to it,
which runs the mod's decorator there (`LegacyBiomes.contributeReplaced`). A biome built around the game's own calls the game's decorator first; the modern
biome is that part, so only its events go out, and all of the mod's own pass is made (1.7.10 made the ores twice in such a biome). A biome that does not
hold the game's one brings its own trees and grass, and the modern ones are taken out. Its climate applies as above. The Nether is left out: 1.7.10's
chunk provider there did not ask the biome to decorate.

### Legacy world types

Since 0.5.3 the world types of 1.12.2 mods are listed as well. A type with its own `getChunkGenerator` generates with the mod's terrain (below legacy y=0 the overworld is deepslate over a bedrock floor), the others use vanilla terrain with the mod's biomes; the layered chain below is for 1.7.10.

A world type a mod registers (BoP's "BIOMESOP") appears on the Create World screen's world type button; on a
dedicated server use `level-type=<modid>:<type>` (e.g. `biomesoplenty:biomesop`). Its world preset brings its own biome
source, `legacyconnector:legacy_layers` (`LegacyLayeredBiomeSource`, a multi-noise source of the vanilla parameter list, so
TerraBlender regions and terrain-tied biomes still apply). On top of that source, the world type's own 1.7.10 biome layer chain
(`GenLayer`, `WorldType.getChunkManager`, re-implemented in the shim and run unmodified) chooses the land biomes. Modern
terrain, oceans, rivers, beaches, peaks and caves are kept, and where the legacy layout has a vanilla biome the multi-noise
biome stays. Worlds created with a legacy world type before this source existed load as plain multi-noise worlds and get the
default placement above.

### Legacy world generators (ores and small features)

Every `IWorldGenerator` a mod registers (1.7.10 and 1.12.2 `GameRegistry.registerWorldGenerator`: ores, plants, small
structures) becomes a native placed feature of its own, so data packs and other mods can see, tune or remove it like any
modern feature:

- Id: `<modid>:legacy_worldgen/<generator>`, the namespace of the legacy mod whose jar holds the generator, the name the
  snake case of its class (`thaumcraft:legacy_worldgen/thaumcraft_world_generator`; nested classes `outer_inner`; further
  instances of the same class get `_2`, `_3`, ... in registration order). Ids are stable across launches with the same mods.
  Both a configured feature (type `legacyconnector:legacy_generator`, config `{"generator": "<id>"}`) and a placed feature
  (no placement modifiers: it runs once per chunk) with that id are generated, plus the tag
  `#legacyconnector:legacy_generators` listing all of them.
- One generated biome modifier, `legacyconnector:legacy_worldgen` (`neoforge:add_features`, all biomes, step
  `top_layer_modification`: after vanilla decoration, as FML ran the generators after the chunk provider's populate), lists
  first `legacyconnector:legacy_worldgen` (the catch-all: it posts the populate terrain events, and runs any generator
  registered after the pack was built) and then every generator in legacy order (GameRegistry weight, ties in registration
  order). Features of one step run in the order the biome lists them, so the legacy order holds.
- Each feature runs exactly its generator for the chunk with FML's per-chunk seed (the same formula as
  `GameRegistry.generateWorld`, so generation does not depend on the other generators), the generator's mod lock, and a view
  of the generation region; a failure is logged (throttled) and the chunk goes on. The deep-layer pass of 1.7.10 generators
  (below y=0) is a placed feature of its own, see the next section.
- **Structure files of 1.12.2 mods** (`assets/<mod>/structures/**.nbt`) also lie where the game looks for them today, `data/<mod>/structure/`, with their
  subfolders, so `/place template`, the structure block and tools that list a pack's structures find them. The game reads them with the mod's blocks in
  the state the old file gives them; pots, note blocks, skulls, beds and banners, which 1.12.2 told apart by their tile entity, become the matching modern block.
  Not read: the upper halves of vanilla doors (their old state lies in the lower half) and formats of a 1.7.10 mod's own.
- Blocks a generator writes past the region (the chunk and its eight neighbours; legacy Minecraft generated any chunk a
  generator touched) are kept and placed when that chunk is loaded (`DeferredGenWrites`), in every dimension and both versions,
  so a template wider than three chunks (a 1.12.2 city) is placed whole. In a legacy mod dimension the waiting blocks of a chunk go in at the start of that chunk's own decoration, and the ones still waiting are saved with the dimension (`data/legacyconnector_deferred.nbt`, plain block and metadata writes) and restored when it loads, so a tree or building that reached into a chunk nobody had generated yet survives a restart. The shifted deep-layer pass defers nothing.
- The waiting blocks (`DeferredGenWrites`) are packed per chunk, one long per position (`PackedChunkWrites`): a later write to a position replaces the earlier
  one, so filler that is built over counts once. They may take 64 MB in all and one generator half of that (about 1.2 million positions); what finds no room
  is dropped and the log says how many blocks. They are saved with the level (`data/legacyconnector_deferred.nbt`) and restored at the next start. So is
  what a generator put into a waiting block entity (chest loot), and the redstone updates still to come. In both versions (and the older ones hosted on them, except Beta) a generator that
  reaches a neighbour before that one is decorated sees the blocks waiting there, and what it builds replaces them, unless its call is undone (it built into a modern structure). Beta 1.7.3 writes keep a saved record each, tile entities included, and are limited to a million.
- Reads past the region (`GenerationFarReads`; a generator that tests the ground far from its chunk, such as a cave or dungeon
  generator) answer in this order: a block still waiting to be placed there, the block of a loaded chunk, the block of a chunk another
  worker has already filled with terrain (status NOISE or later), else the chunk generator's base column (rock, water and air without
  surface or carvers; in a dimension a legacy generator makes, that generator's own terrain, column by column, the same blocks the chunk will have).
  Both shims read this way (1.12.2 and the versions hosted on it since 2026-12-23: before, such a read gave air or terrain, depending on how far
  the other worker threads were). Terrain made for such a read in the middle of a population leaves the population's random numbers alone (`OwnRandoms`). Base columns cost a full noise evaluation each, so they are shared by all generation threads of a level in a
  lock-free table instead of being recomputed per thread.
- To remove one generator, use a `neoforge:remove_features` biome modifier with its id (or the tag for all) in step
  `top_layer_modification`; to change it, override its configured or placed feature (e.g. add placement modifiers, or point
  it at `minecraft:no_op`). A generator whose placed feature exists in the world is never run by the catch-all, even when a
  data pack removed it from the biomes.
- Mod dimensions with a legacy chunk provider keep running all generators from their own populate (1.7.10 ran them in every
  dimension; generators check the dimension themselves).

### The deep layer

**Modes (`deepLayer.mode`, [Configuration](Configuration.md)).** Default `shifted`, for 1.7.10 and 1.12.2: each legacy generator with
ores runs the normal pass (as the mod expects, legacy y = modern y) and ONE extra full-height pass with legacy y=0 at the world
bottom (-64), the same run with the same random seed moved down by the difference of the world bottoms. The extra pass keeps only
the ore writes (natural overworld stone, deepslate counted as stone, replaced by another block); the normal pass refuses exactly
those writes and keeps everything else (surface plants, trees, structures, lakes); a write that replaces bedrock with a solid block (a
bedrock ore, HBM's ore with its depth rock cap, #380) is an ore write of the deep pass in both modes, so it lands on the real floor (the five layers above the level's lowest height; bedrock a building sets higher up is no floor); every ore comes from the shifted pass, whole
veins are never cut at y=0 (nothing is chosen per cell), a generator keyed to bedrock-relative heights fills the real bottom, and the
ore count per chunk is the mod's own.

**The rule for legacy heights (`deepLayer.spread`, default on; `deepLayer.spreadSteps`, default 5).** A legacy world had 0 at the bedrock and sea level at 62-63; a modern
overworld has the same sea level but the bedrock 64 blocks lower. A generator with ores runs several times per chunk with the same random sequence (`core/worldgen/OreSpread`):
the normal pass (the mod's own heights) and `spreadSteps - 1` deep passes with legacy y=0 at modern -64, -48, -32, -16 (5 steps; 3 steps: -64, -32; 2 steps: -64 only), each a
placed feature `<generator>_s<k>` at a different `above_bottom`. Each ore VEIN is kept whole by exactly one pass: a vein whose first block is at or above legacy y=64 stays at its
own height (normal pass: hills and mountains keep their ores); a vein that starts below y=64 goes, by a hash of where it starts, to one of the passes with equal chance. The
shifted copies of an ore's height range, at most 16 apart, overlap into one continuous band from (range bottom - 64) to the range top, so no height is left without ore, also
for an ore whose own range starts high (copper 40-75 now has ore from -24 to 75). A vein is the run of ore writes within 10 blocks of its first write, is never cut at a line,
and follows its origin also where it reaches above y=64. The same holds for ore written past the generation region (wide floating islands), and such ore is placed only where rock is once its chunk is there (its generator saw the predicted terrain). `World.blockExists` is true, while a chunk is populated, for that chunk, the ones beside it and chunks that are finished: in 1.7.10 a chunk existed with its terrain or not at all. So a generator that spreads until the next chunk is missing does not go on into land that is not made yet. Bedrock ores (a bedrock-floor ore, HBM's depth rock, #380) are not spread: they always land on the real floor (the bottom
pass). Density: the mod's ore count per chunk is unchanged (each vein is written once), but 64 legacy layers now cover 128 modern ones, so an ore band is about half as dense per
layer than the mod meant; ores meant for y 64+ keep their density, but only where the real terrain has stone. Where the passes disagree about the first block of a vein (the normal
pass sees real terrain), a vein can be written twice or lost, which is rare (probe: -3% to -16% ore blocks against the pure shift). Cost: every pass is one more run of the mod's
generator per chunk. Measured on 1.12.2 Thermal Foundation (spawn area generation, all worldgen): pure shift 3319 ms, 2 steps 3551 ms (+7%), 3 steps 3675 ms (+11%), 5 steps
3925 ms (+18%); a heavier generator costs more per pass. `deepLayer.spreadSteps = 2` keeps the cost of one extra pass (copies 64 apart leave a gap for ores whose range starts
above 0); `deepLayer.spread = false` gives the pure shift back (every ore at legacy y - 64: an ore meant for y 40-96 ended at -24..32, #311 #293), and
`deepLayer.unspreadMods` gives it back for single mods. Custom Ore Generation always has it (`compat/mods/customoregen`, #295): one of its veins runs through many chunks, so the
ten-block rule cut it into pieces at five heights, and the heights are the player's own settings. It also needs one deep run instead of four. A vein cannot be moved by an
arbitrary offset inside one run: the legacy generator reads the world at the heights it computes, so an offset must be in place before its first read, but only some mods have
a vein entry point to hook (`WorldGenMinable.generate`), custom loops do not, hence the passes. Surface-relative ores below y=64 follow the same split (use
`deepLayer.splitMods` for a mod where that is wrong, or whose generators build stone-replacing structures: the normal pass refuses their stone-replacing blocks of the moved veins
and the deep passes place them lower). 1.7.10 mod dimensions keep `split`, and so do the generators of 1.4.7, 1.5.2 and 1.6.4 mods (their ores sit at y 0-63, which the shifted pass would put at -64..-1 only, #327 #328; `deepLayer.shiftedMods` still selects the shifted pass). `split` is the previous scheme, kept as the fallback and
described below (for 1.12.2 it means no ores below y=0, as before this mode existed). The shifted pass is a placed feature per
generator, `<modid>:legacy_worldgen_deep/<name>` (type `legacyconnector:legacy_generator_deep` for 1.12.2; `legacyconnector:legacy_worldgen_deep` for
1.7.10), step `underground_ores`, placed `above_bottom 0`.

**Generators that build once per world.** The deep passes run before the normal pass. A generator that builds a landmark once and notes that in a static flag of its own
(Dragon Block C's Kami Lookout) used the flag up in a deep pass, where its blocks are refused, and the landmark was never built. Such a generator
(`core/worldgen/OneTimeFlags`, read from its class) has no deep pass; its ores stay at their old heights.

**Height and floor of the shifted pass.** The shift is the dimension's own bottom (`above_bottom 0` of the placed feature, clamped to the level's
minimum build height), not a constant -64: the Nether and the End (bottom 0) run no shifted pass, a mod dimension with another floor shifts by that
floor, and a data pack can move it per generator. Legacy y=0 is the floor, so the top the generator may use is the modern top minus the shift
(384 in the overworld). Until 0.5.1 the pass reported the unshifted height (1.7.10: 256, 1.12.2: 320), so veins that reached for the old
or modern limit stopped at modern y=192 (1.7.10) or 256 (1.12.2), a flat face (CustomOreGen #82, #295); `World.getHeight()` (1.12.2) and the 1.7.10 top of the shifted view (`getHeight`, the air-above-the-world line) now answer the shifted range,
and only during the shifted pass (`WorldProvider.getHeight()` keeps 256). The probe `ORE_PROBE_TALL=1 tools/dev/ore-probe.sh` generates an all-stone overworld (veins only replace stone) and prints the highest ore per type.

The probe `tools/dev/ore-probe.sh` (with `tools/dev/server-scripts/ore-connectivity.js`, `tools/dev/render_ore_slice.py`) counts ores and
measures vein connectivity over 11x11 chunks of one seed, for before/after comparisons.

**Deepslate ore variants.** A legacy ore written into deepslate during generation becomes a deepslate variant, `<modid>:<ore>_deepslate`, the same
legacy block (and metadata) with deepslate textures. Variants (1.12.2 `TwinOres1122`, 1.7.10 and older `TwinOreItems1710`: ore-named or
ore-dictionary rock blocks) have one item per ore metadata, listed after the ore in creative tabs, in the ore's recipes and `c:ores` tags; legacy
code sees the ore's own item, but the two do not stack. The game's own deepslate ores are read the same way, as the stone ore. Only newly generated
chunks have mod variants. Subtypes that sit in sand, gravel, netherrack or end stone (told by their names and harvest tool, `OreHost`) get none.
A mod that registers a world generator also gets twins for its full rock blocks of ore hardness that no name marks as ore (a "hidden" ore,
Forestry's resources block), unless the name says a storage block ("block" or "storage" as a word: `blockQuartz`, `fluixSlabBlock`); those are
logged once ("No deepslate twin for ..."). In the local 1.7.10 to 1.4.7 test jars every block this keeps from a twin is decorative or storage
(certus and fluix quartz blocks and slabs, Thaumcraft's stone slabs, construction foam walls, brownstone); none is generated as an ore.
Item tags (`c:ores`, `c:ores/<metal>`, `c:ores_in_ground/*`) are exact per subtype. Block tags name whole blocks: on 1.7.10 and older every subtype
(stone and deepslate) is a block of its own, so its block tags are exact too; a 1.12.2 legacy block is one modern block for all metadata, so an
ore block whose subtypes need different tags is split into one block per group of equal tags (Thermal Foundation's `ore` becomes `ore`, `ore_1`, ...
`ore_8`, each in its own `c:ores/<metal>`; see [Bridges](Bridges.md), "1.12.2: ore blocks split by their block tags"). Any other 1.12.2 block gets
the tags all its ores share.

**The split scheme.** 1.7.10 worlds ended at y=0 (bedrock); modern ones reach down to -64. Each legacy `IWorldGenerator` therefore runs a
second time per chunk with the world shifted so that legacy y=0 is the dimension's bottom: ores, bedrock ores and
underground structures land in the deep layer too (the generator sees deepslate as stone, everything from modern y=0 up as
solid rock, air above legacy y=256; only ore writes are kept above y=0, and only up to y=15, so a vein of the deep pass that reaches 0
continues into the band above it instead of ending at the old floor line: veins can cross y=0, CustomOreGen #82). Legacy ores stay exactly as common as in the original mod: the deep pass keeps only ore writes (natural overworld stone
replaced by another block), and an ore that lands in legacy y 0-63, the band both passes cover, is kept by exactly one of the two
passes, chosen per 8x8x8 cell (not per block: a per-block choice thinned every vein to a checkerboard). A chunk gets the 1.7.10 number of ores, the bottom 64 blocks of them spread over -64..63; underground
structures are built once, by the normal pass. In 1.7.10 the normal pass leaves blocks to the deep passes only when those run and have kept an ore (or untagged rock in a run without tile entities): a generator whose deep pass stopped, or that only builds structures, places everything itself (`DeepLayer1710.shared`). A generator that does both in one call keeps its walls, in 1.7.10 and in 1.12.2 (`core/worldgen/StructureWalls`): an untagged block set into natural stone is a wall, not a vein, when the same run opened air over something solid or set a tile entity within two steps of it, through blocks of the run. That is decided when the run is over: the normal pass then places the walls it left out, and a deep pass takes back those it kept, by the kind of block (its connections may have changed since). An untagged ore that touches such a room counts as a wall (22 of about 125,000 clusters of HBM); tagged ores never do. A block with a tile entity is never counted as an ore (a structure controller, chest or spawner set into rock stays with the normal pass), and a block the deep pass refuses, including one above its band, still answers `getTileEntity` with a throwaway stand-in, so a generator that reads back the tile of the block it just placed (ChromatiCraft's dungeon controllers) goes on. This deep pass is a native placed feature per
generator, `<modid>:legacy_worldgen_deep/<generator class, lowercased>` (feature type `legacyconnector:legacy_worldgen_deep`,
config `{"generator": "<that id>"}`), added to every biome by a biome modifier with the same id (step `underground_ores`).
Its placement is a `minecraft:height_range` whose y is where legacy y=0 lands (default `{"above_bottom": 0}`); the
generator fills the window from there up to modern y=0, and a y at or above 0 (the Nether, the End) runs nothing. A data
pack removes one generator's deep pass by replacing its biome modifier with `{"type": "neoforge:none"}`, or makes the deep
layer thinner by moving the height (e.g. `{"absolute": -32}`: legacy y=0 at -32). `deepLayer.enabled` and
`deepLayer.excludeGenerators` ([Configuration](Configuration.md)) decide which deep features are generated. The random
seed is FML's chunk seed xor a constant, so the deep layer is as reproducible as the normal pass. Generators without a
deep feature in the loaded data (registered after it was built) and mod dimensions (whose chunk generators do not run
biome features) keep running their deep pass from the legacy decorator.

Outside world generation, code that hard-codes the old range is rewritten by the loader to ask the world for its real one:
`y < 0` / `y >= 256` checks on the y parameter of a method taking `(World, x, y, z)` (`BuildHeightRewriter`, RotaryCraft's
placement bounds; also `y > 0.0` on the `double y` of a `(double x, double y, double z, ...)` method of a class holding one world
field, IC2's explosion rays, which stopped at once below y=0, #324), and a tile entity's clamp of a height it picked around itself to the bedrock floor, `if (y < K) y = K`
with K 0..8 on a local computed from `yCoord` (`WorldFloorClampRewriter`, Thaumcraft's Arcane Lamp), which then counts K from
the world's bottom, and a `Math.abs` that is the last operation of the y argument of `Entity.setPosition` (or of a store into `posY`) is dropped
(`EntityHeightAbsRewriter`: Traincraft's slope code did `setPosition(x, Math.abs(y), z)`, which threw a train below y=0 into the sky, #105).
An entity's own void check, `posY < 0.0` or a constant down to -64, counts from the bottom of its level (1.7.10, 1.8.9 to 1.12.2, 1.13.2 to 1.17.1: a
Galacticraft rocket on a flat world at y -60 removed itself in its first tick, #336).
Versions that take positions as `BlockPos` have the same rule on `pos.getY()` (`PosHeightChecks`: 1.8.9 to 1.12.2 and 1.13.2 to 1.17.1; a multi-block's
placement check `pos.getY() >= 0` refused every place on a flat world at y -60, #727): a comparison with 0, 255 or 256 asks the level the method holds,
only where the method shows that the position is a place in a level (it reads a block there, or a use context or entity gave it), so an offset's sign
test stays. The level asked is the one the position is read from. The old numbers stay where the height is a storage index, a section number, a byte or
part of a packed key, beside a `ChunkPrimer`, on a position that may be the constant "not set", and in a search for the ground that runs every tick. Checks on a local copy (`int y = pos.getY(); if (y < 0)`) are not covered.
The legacy `ChunkCache` (renderers, pathfinding) reads the world's real range too. So does the shim's own copy of vanilla code that
mods' blocks and saplings run on a live world (the loader rewrites only mod jars): `BlockFalling` (a legacy falling block below y=0 fell no further),
`BlockMushroom.canBlockStay`, `BlockLilyPad.canBlockStay`, `WorldGenHugeTrees` and `WorldGenBigMushroom` (mega trees and huge mushrooms a mod's
sapling or bonemeal grows refused anything below y=1) and `EmptyChunk`'s queued raw writes; scenario `mc1710-below-zero`. Generation views and
0..256 dimensions answer the 1.7.10 range, so nothing changes there.

### Same seed, same place?

What a legacy generator builds depends on the seed and on two other things, in the old game too:

- **The order in which chunks are populated.** A structure of which there is one per area goes to the first chunk that can hold it (The Betweenlands looks
  for a dungeon location that is already stored, then builds). The old game populated one chunk after another, nearest to the player first, so the same way to
  the place gave the same order; another way could give another place. Here several worker threads make the terrain, and the chunk whose terrain is
  finished first reaches its features step first: the order differs from run to run (a dungeon stood in the same place in 7 of 9 worlds, up to 9 blocks off in
  the other two). In dimensions a 1.12.2 or 1.7.10 mod generates itself, `core/worldgen/PopulationOrder` therefore populates, before a chunk, the chunks within
  three of it that the old game had populated earlier for the nearest player, as soon as their terrain and that of their neighbours stands. It waits for nothing
  and asks for no chunk: an earlier chunk that is not that far yet is passed over and populated by its own step, so **the order is the old one as far as the
  terrain arrives in time, not in every case**. Without a player (spawn chunks, a pregenerator) there is no order to follow. A chunk populated ahead keeps the mark
  `legacyconnector:populated_ahead` until its own step, so a world closed in between does not populate it twice. `LC_POPULATE_AUDIT=1` (environment) logs the order.
  The suites `owed-samegen1122` and `owed-samegen1710` (with a player in the middle: `owed-samegen-player1122`, `owed-samegen-player1710`) make two worlds of one seed and list what differs ([Development](Development.md), "Two worlds, one seed").
- **What it reads around itself.** The random numbers of one chunk are one row: a populator that finds another block, or is told that a chunk is not loaded, draws
  other numbers from there on. Reads and "is it loaded" questions beyond the neighbouring chunks no longer depend on the worker threads: reads
  see above; in dimensions a 1.12.2 mod generates itself, a chunk further out counts as loaded when 1.12 would have made it before (`RegionChunks.madeBefore`).

The random itself is the old one: per chunk from world seed and chunk position, set again for every `IWorldGenerator`, never shared by two chunks at once.
Two exceptions, where the old row of numbers depended on one thread making one chunk after another:

- **A dimension's generator that draws without seeding** (DivineRPG's Arcana takes its rooms from its random as the call before left it). `core/worldgen/TerrainRandom`
  notices that on the first chunk and from then on gives such a generator a random seeded from world and chunk, for the terrain, for a chunk made ahead of its
  turn (far reads) and before `populate`. A generator that seeds itself, as most do, keeps its own numbers. Beta 1.7.3, 1.7.10 and 1.12.2 families; existing
  chunks stay, new ones next to them get other rooms than they would have had.
- **`World.setRandomSeed`** (village and temple places) answers a worker thread with a random of its own: the server thread draws from `World.rand` meanwhile.

Left to chance by the old game itself, and here too: whatever a mod draws from a `new Random()` nobody seeds (the height and size of Tinkers' slime islands in
1.7.10, not in 1.12.2; the Aether's quicksoil shelves, which use the unseeded random of `MapGenBase`), and what a populator does after looking at blocks its
neighbours may have changed (the Aether's bronze dungeons need a solid box; DivineRPG's trees and ores reach back into the chunks before them).
The game without mods has the same: ore veins, boulders and trees cross chunk borders. The suite `owed-samegen-control` measures how much.

## Structures, fluids and input

### Legacy structures as modern structures

A 1.7.10 `MapGenStructure` that a mod drives from its own world generator (an `IWorldGenerator` or a `PopulateChunkEvent`
handler calling `generate` and `generateStructuresInChunk`, like Anti-Gravity's stars) is a real modern structure
(`core/worldgen/LegacyStructure*`, 1.7.10 side `v1_7_10/bridge/MapGenStructures1710`). The generated data pack holds, per
generator, under the legacy mod's namespace and stable across sessions (`<mod>:<structure name>`):

- `data/<mod>/worldgen/structure/<name>.json`: type `legacyconnector:legacy_structure`, step `top_layer_modification` (FML ran mod
  generators after decoration), no terrain adaptation. Each legacy `StructureComponent` is one piece
  (`legacyconnector:legacy_piece`) with the component's box; placing it runs `addComponentParts` for the chunk. A start class that
  overrides `generateStructure` is one piece covering the start. Pieces save the component's legacy NBT when the mod registered it
  with `MapGenStructureIO`, otherwise the start is laid out again from the seed.
- `.../worldgen/structure_set/<name>.json`: `random_spread` with spacing 1, separation 0: every chunk is a candidate and the legacy
  `canSpawnStructureAtCoords` decides, with the 1.7.10 seeding (`MapGenStructure.mcc$startAt`), so starts are exactly as frequent
  and where they were in 1.7.10 for the same seed. No exclusion zone by default (it would also drop starts near village chunks
  without a village); `-Dlegacyconnector.structureVillageDistance=N` adds one around `minecraft:villages`.
- `.../tags/worldgen/biome/has_structure/<name>.json`: `#minecraft:is_overworld` plus the legacy spawn biome list found in a
  field of the generator, mapped to modern biomes. The legacy check stays authoritative; a pack can narrow the tag.

The pieces are placed in a chunk only when the mod's own call asks for that generator's structures there
(`generateStructuresInChunk` no longer places anything itself, `generate` no longer lays out starts), so the mod's dimension checks
and config switches still decide. The game and the mod's call meet in the same chunk's decoration, in either order (a piece handed
over first waits for the call). `/locate structure <mod>:<name>` works natively: the start check (`canSpawnStructureAtCoords`
with the 1.7.10 seeding, `MapGenStructure.mcc$startAt`) stores nothing and normally reads only the seed and biomes, so it answers
quickly for chunks that never generated; it can name a start
the mod's own call then does not place (a dimension or config check of the mod's world generator). What stays on the 1.7.10 path: generators
constructed after loading (mod dimensions' chunk providers), generators that override `generate`/`generateStructuresInChunk`
(CustomOreGen, HBM), the layer's vanilla stand-ins, mod dimensions, the deep pass (skipped for modern ones) and levels without the
set (superflat). `-Dlegacyconnector.modernStructures=false` turns it off. Not ported: `hasStructureAt` for modern ones
(always false).

A generator a mod gives Forge's `InitMapGenEvent` in the place of the overworld's villages, strongholds, mineshafts or temples (1.8 and
later also ocean monuments and mansions) is a structure too, `<mod>:<name>` (Village Names' villages). The old game placed it, not the
mod, so it needs no call, and it generates with the surface structures. The modern game's own villages stay beside it, where the old game
left its own out; a piece that would build into one of them is left out in that chunk. The event is asked once, after loading, not for each
world. A generator that only narrows the game's own one (it calls `super.canSpawnStructureAtCoords`) starts nothing: the layer's
stand-ins of the game's generators have no starts. A 1.7.10 mod's generator in the place of the caves or ravines (`CAVE`, `RAVINE`, `NETHER_CAVE`) runs after the surface, in the overworld and
the Nether (`MapGens1710`; Nuclear Tech Mod makes its oil there), unless it is a kind of the game's own cave generator, for which the modern
caves stand; one of a 1.12.2 mod is not used.
The Nether and the End are not asked for structures: a mod's generator in the place of the fortresses (`NETHER_BRIDGE`) or the end cities
(`END_CITY`, 1.9 and later) does not generate. No listener in 7,154 scanned mod files replaces a fortress or an end city.

### Legacy generators that build in place

Most legacy structures (ChromatiCraft's shrines, Thaumcraft's obelisks, Witchery's huts) are written block by block by an
`IWorldGenerator`; nothing says which generator is a structure generator. `InPlaceStructureGuard` keeps them out of modern
structures without that knowledge, and without changing their chance per chunk:

- Only in a chunk where a modern structure piece (not a legacy one) reaches into the decorated 3x3 area does it do anything.
- There, each legacy generator call (and the populate events) is journaled: every write keeps the block it replaced. A write into
  a modern piece's box is refused, unless it only turns natural ground into another non-air block (ores under a house).
- When the call built something (24 or more "build" writes: a block into air, water or a plant, a block removed, a block entity)
  and at least 4 of them were refused, it was a structure crossing a modern one: the whole call is undone (blocks, block
  entities, entities it added, writes it deferred to neighbouring chunks), as if the generator had skipped this chunk. A call
  with fewer refused writes stays minus those blocks (a flower or some leaves inside a house's box).
- Mods also note what they build in lists of their own, which no undo reaches (ChromatiCraft's list of pylons, read by its finder). So
  a generator's run ends at the write that settles that its build is undone (`StoppedRun`), before it can note a structure that never
  stands; its on/off fields go back to what they were before the run. The deep-layer pass ends the same way at the first refused block
  with a block entity, unless the generator is known to place ores. Listeners of the populate events are never stopped.
- Pieces of legacy structures made modern go through the same check against the other structures (undone per chunk).

Limits: a mixed generator (ores, trees and structures in one call) loses its ores in an undone chunk too; a structure spanning
several chunks is undone only in the chunks where it hits the modern structure; what a mod noted down before its run was stopped,
or in a populate event, is not undone (each undone block is told that it was taken back, as when a player breaks it). Thresholds: `-Dlegacyconnector.inPlaceGuard.buildMin`, `...refusedMin`; off:
`-Dlegacyconnector.inPlaceGuard=false`. 1.12.2 generators are not journaled yet.

### Locating what legacy generators build

What an `IWorldGenerator` builds in place is found by `/locate structure` (`core/worldgen/LegacyGeneratorStructures`). Generation
does not change: the same generator builds at the same places in the same decoration step; the build is only recorded.

- Every 1.7.10 generator with a placed feature of its own gets a modern structure `<mod>:<name>` (type
  `legacyconnector:legacy_generator_structure`), its structure set (`random_spread`, spacing 1, `locate_offset` 8, 0, 8) and the biome tag
  `<mod>:has_structure/<name>` (`#minecraft:is_overworld`, `#minecraft:is_nether`, `#minecraft:is_end`). The name is the
  generator's class in snake case without `_generator`/`_world_generator` and without the mod's name; a mod's one world generator is
  `structures`. In ATM10 for example: `chromaticraft:pylon`, `chromaticraft:dungeon` (all of ChromatiCraft's
  structures from its dungeon generator), `chromaticraft:data_tower`, `thaumcraft:structures`, `witchery:structures`.
  The list is logged at startup ("N legacy world generator(s) are locatable structures ...").
- Every building also has a structure tag `#<mod>:<building>`, so `/locate structure #witchery:coven` and `/locate biome
  #witchery:has_structure/coven` complete like a modern mod's. Numbered kinds of one building (`a_house1`, `a_house2`) share both tags.
  A map structure has the name its generator gives it (`getStructureName`: "Dreadlands Mineshaft" is `abyssalcraft:dreadlands_mineshaft`), without
  the mod's own name in front. For generators of mod dimensions it is read from their code, with the pieces they build
  (`core/worldgen/MapStructureNames`). Buildings without one are named after their class (`abyssalcraft:abyruin`).
  Up to 0.6.2 the ids were `<mod>:legacy/<name>`; those stay aliases, so chunks of older worlds keep their structures
  (`core/worldgen/LegacyStructureNames`).
- The game never starts one by itself. Each run of a generator in a chunk is observed (the writes the legacy world makes, the same
  hook `InPlaceStructureGuard` uses, and writes deferred past the region). A run that built a structure, 24 or more blocks put into
  air, water or plants (or removed), of which 8 or more are not natural, gets a start: one `legacyconnector:legacy_marker` piece
  whose box is the built area, in the chunk at the middle of the build. Natural blocks are ground, stone, sand, ores, logs, leaves,
  plants, vines, snow, ice and fluids (legacy blocks by their class and material), so trees, flowers, lakes and ores are not
  structures. A run that puts 1500 or more solid blocks in at once is a structure whatever it is made of (a giant tree such as
  ExtrabiomesXL's legend oak). The piece places nothing. The start is saved with the chunk and the structure check is refreshed, so `/locate`, maps
  and structure-aware mods see it like any modern structure.
- A generator whose runs "build" in more than a quarter of 256 or more chunks is no structure generator; it is no longer recorded
  (logged once). The first recorded starts are logged ("Legacy structure ... recorded at ...").
- Starts are not predicted. `/locate` finds the structures in chunks that have generated, not in new terrain. Predicting would mean
  running the legacy generator for chunks that do not exist yet against a side-effect-free copy of the terrain, and the generators
  that build the structures keep state of their own that such a dry run changes: ChromatiCraft's dungeon generator records each
  chunk's outcome and skips the chunk afterwards, its pylon generator records every pylon (the pylon finder points at them), Witchery
  keeps a list of its structures and builds none near one, Thaumcraft keeps a map of what it placed. A dry run would make them skip
  or misplace the real structure.
- Recorded builds are also kept per dimension in saved data (`LegacyStructureIndex`, `legacyconnector_structures`), and `/locate structure
  <mod>:<name>` answers from it at any distance without loading chunks (the handler is merged into the game's own `locate structure
  <structure>` node; a structure with nothing recorded, vanilla structures and tags go to the game's command). Worlds generated before the index
  existed fall back to the chunk walk. Tab completion lists the structures (they are in the structure registry).
- Cost: one block read per legacy write while a generator runs (the replaced block), and per chunk one empty structure check per
  generator. `/locate` with spacing 1 reads every chunk's saved structure data out to the nearest find (vanilla's own path; slow only
  when nothing is found within the radius).
- Structure classes (`core/worldgen/LegacyStructureClasses`, 1.7.10 family: `v1_7_10/bridge/StructureClasses1710`): one generator
  usually builds several kinds of structure, each by a class of its own. Every class of a legacy mod built on `WorldGenerator` itself
  (not on the API's tree, plant, ore or lake generators) or on `StructureComponent` (not village houses) is a structure of its own,
  `<mod>:<class>` (`ComponentWitchHut` -> `witch_hut`, `WorldGenMound` -> `mound`; generator string `class:<name>` in the
  structure file). The classes come from the mods' jars (FML's scan data, followed up to the first API class), so the ids exist before
  the data pack is built; a world generator class counts only when its code builds like a structure (it places or reads tile entities,
  names chest loot, or writes blocks from 12 or more places; plant and ore generators loop over a few writes). A recorded build goes
  to the outermost such class on the stack when the run made its first non-natural block (one stack walk per run that builds), else
  to the generator's own id. The list is logged ("N legacy structure class(es) are structures of their own ...").
- `/place structure` (`LegacyPlace`, set by `PlaceCommandLegacyStructureMixin` for the command's thread only, so chunk generation and
  `/locate` never start one): a structure class is built where the command stands, under its mod's lock, as its generator builds it:
  a world generator by its no-argument (or `boolean notify`) constructor and `generate` at that position; a component by a constructor
  of the usual stand-alone forms (`(Random, x, z)`, `(direction, Random, x, z)`, `(Random, x, y, z)`, `(direction, Random, x, y, z)`),
  continued by `buildComponent` and built whole. A legacy `MapGenStructure` made modern (`<mod>:<name>` of the section above)
  lays out its start at the command's chunk without its own spacing check (`MapGenStructure.mcc$startAt`). Not placeable: a
  generator's own id (running the whole generator again would also add its ores and plants), components that take other constructor
  forms, and a structure that refuses the ground there (as it would in its own generation; logged "built nothing").
- Limits: a generator that builds without classes of its own (ChromatiCraft's dungeon generator) keeps one id for all it builds; runs undone by `InPlaceStructureGuard` are not recorded; generators without a placed feature (registered after
  the data was built) and mod dimensions are not observed; 1.12.2 generators are not observed yet (their world does not report writes).
  Thresholds: `-Dlegacyconnector.locatable.buildMin`, `...madeMin`. Off: `structures.locatable=false` ([Configuration](Configuration.md)),
  which keeps the structures defined without biomes (so recorded starts still load) and records nothing.

### Legacy structure code

`MapGenBase`, `MapGenStructure`, `StructureStart`, `StructureComponent` and `StructureBoundingBox` are ported, so mods'
dungeons, villages and ruins generate through their own legacy code (structure starts are recomputed from the seed rather
than persisted). Buildings that mods add to vanilla villages (Forge `IVillageCreationHandler`: Witchery's shops and walls,
Thaumcraft's wizard tower, AgriCraft's greenhouse) are added to a village after vanilla assembled it, which stays exactly as
vanilla makes it (its pools are not changed): the buildings become extra pieces of the same structure
(`legacyconnector:legacy_village_building`), beside its streets with the front to the road, on free and dry ground only (a plot
touching any other piece is skipped). A building's lowest row is the first free
block over the ground, as in 1.7.10 and 1.12.2 (one higher than vanilla's modern houses, whose lowest row is the ground itself). How many: the share mod buildings had in a 1.7.10 village (their weights against vanilla's 91),
counted against the village's own houses, and each building at most as often per village as 1.7.10 allowed (`villagePiecesLimit`).
A handler that builds nothing for its place leaves it to the ones after it in the list, then the place is rolled for again, five times in all, as the old
village did it; a roll that falls on vanilla's 91 leaves the place empty, because the modern village has its own houses.
A building is one legacy component for the whole village, as the old `StructureStart` kept it (`core/worldgen/VillageBuildingMemory`): it draws its look from a
seed of its own (world seed, village, number of the building), keeps its marks and its count of villagers from one chunk to the next, is left out once
`addComponentParts` answered false, and what it saves of itself (`func_143012_a` / `writeStructureToNBT`) goes into the piece (`memory`), whose start chunk is
marked to be written again after every chunk placed. A piece saved before that has no `memory` and keeps the one look all buildings of a handler had.
When a coremod replaced 1.7.10's village piece list (DragonAPI gives its buildings a per-village chance from the village's start chunk), that list is
built for each village (a legacy `MapGenVillage.Start` at the modern village's start chunk), and a building it leaves out is not added there.
Each added piece also carries the village's streets and other pieces, which its legacy component sees in 1.7.10's component
list: streets as `Path`s, buildings as components that are no `Path`, plus one-block `Path` strips along their street: always the row at the
street, and the rows deeper than 12 blocks, the depth of 1.7.10's deepest house (code that takes the village's extent from its
paths then covers the modern buildings and stands no further out than it did). This is how Witchery's town walls come back: its
district handler's `Wall` is a 2x2 post whose block entity, about two seconds after the chunk is loaded, builds the wall around
the paths of the list it was given (each path widened by 20 blocks across it and 7 along it, gates where streets end), so the
wall stands outside the village with gaps at its streets. Handlers are told apart by handler class and component class (Witchery's
district registers one handler class for its wall, keep, watchtowers and town clusters), small components are added too (they take
no house's place), and handlers that only add vanilla's own 1.7.10 houses (Witchery's town clusters) are left out, as the modern
village has its own. Witchery's `TownWallMode`/`TownKeepMode` and cluster settings apply as in 1.7.10. The wall's block
entity keeps the paths in memory only, not in its NBT (as in 1.7.10, which decorated loaded chunks only). A modern chunk is generated
ahead and may be written to disk before it loads, so a legacy tile entity saved from a chunk that is still generating is kept as the
object it is (`v1_7_10/adapter/GenerationTiles`, up to 512 per level, oldest dropped) and is the tile entity again when its chunk
loads, if the saved data names the same tile entity; this applies to every legacy tile entity a generator or village piece set up in
memory. Limits: a wall post saved and then dropped from that list, or left over a server restart before its chunk loaded, still
gets no wall; the wall reads chunks that are not loaded as air.
Water in a village that got legacy buildings is bearded: legacy components build anywhere around the village (walls, fences, outer
paths) and their ground scans stop only at solid ground, so across a modern river (much deeper than 1.7.10's) they built down on the
river bed, under the water. The village area (streets plus 11 blocks, legacy pieces plus 1; when a component keeps the village's start, as Witchery's town
wall does, also every path in its piece list plus 21 blocks across it and 8 along it, where that wall stands) gets one `legacy_marker` piece per 8-block
tile of water, its bottom at the water surface (more of them, up to 6, for deeper water: the fill fades with depth and the pieces add up);
the noise step then builds land under them with the village's own terrain adaptation (vanilla: `beard_thin`), as it does under
vanilla's houses. Marker pieces place nothing.
**1.6.4, 1.5.2 and 1.4.7 village buildings** (the `v1_6_4` forward layer) ride the 1.7.10 path unchanged: those versions call the same
`VillagerRegistry.registerVillageCreationHandler`, the loader renames `ComponentVillage`/`ComponentVillageStartPiece`/`StructureVillagePieceWeight` (flat
`net.minecraft.src` names in 1.4.7) to the 1.7.10 `StructureVillagePieces` classes, and the components' int-id building calls (`placeBlockAtCurrentPosition`,
`fillWithBlocks`...) go through the forward rows of `StructureComponent`. Server-checked (suites `villages164`, `villages152`, `villages147`; the
self test scans up to 14 villages and logs, per legacy piece, the blocks of mods inside its own box, whether it stands against a street and whether it
overlaps another piece): 1.6.4 Forestry's apiarist house, Tinkers' Construct's tool workshop, Witchery's apothecary and witch hut, Mystcraft's archivist
house; 1.5.2 and 1.4.7 Forestry and Mystcraft; every piece beside a street, none overlapping another. Mod components that keep their own
`ComponentVillage.startPiece` / average-ground field (Forestry 1.4.7 and 1.5.2) get the village's start piece through a field getter and the ground the
jigsaw already found (`getAverageGroundLevel` returns it), so they stand on their plot instead of being measured from the terrain again. Left out
as in the original: handlers whose limit is 0 for a size-0 village (MineFactory Reloaded's zoologist house: limit is the village size; Tinkers'
smeltery), so those two are never seen in the default villages. 1.20.1 mods add houses as data-pack template pools; `tools/dev/server-scripts/village-pools.js`
(suite `villages1201`) lists every village pool by namespace and the elements whose structure template is missing: CTOV's 130 pools resolve all their
structure files that exist in the jar (the remaining elements name files its jar does not contain, as in 1.20.1). Open: a multi-loader data jar whose
`neoforge.mods.toml` pins Minecraft to 1.20.x (Terralith) is not picked up as a 1.20.1 mod (its biome JSON also needs data conversions first).
**1.12.2 village buildings** use the same assembly (`core/worldgen/VillageAdditions`, shared; each version supplies a `LegacyVillageSource`):
1.12.2's `VillagerRegistry.IVillageCreationHandler`s (`LegacyVillages1122`, element type `legacyconnector:legacy_village_building_1122`,
`LegacyVillagePoolElement1122`) become extra pieces of the vanilla village. The component is planned as 1.12 did
(`getVillagePieceWeight` for weight and limit, `buildComponent` with an `EnumFacing`, then `buildComponent` of the piece and the
`pendingRoads`/`pendingHouses` it adds), the village type gives the style (`Start.structureType`: desert 1, savanna 2, taiga 3,
plains and snowy 0, so `getBiomeSpecificBlockState` and `biomeDoor` answer as in 1.12) and the biome; placing runs
`addComponentParts` through the generation region (`WorldBridge1122.wrap` of the `WorldGenLevel`), so `setBlockState`,
`fillWithBlocks`, `replaceAirAndLiquidDownwards`, `generateChest` (loot tables) and `spawnVillagers` work on the chunk being
generated. A handler or component that throws is logged (first 12) and skipped. Handlers that build 1.12's own houses are left out.
`villages.legacyBuildings=false` leaves them out. Doors of legacy structures: 1.7.10 kept a door's facing and open state in the lower half's metadata and the hinge in the upper's,
so a half written on its own would keep the defaults of the rest (an upper half facing east); whenever legacy code writes a door half
and the other half is there, the world puts both modern halves together (facing and open from the lower, hinge and powered from the
upper), and reading a door back gives the nearest 1.7.10 metadata. `placeDoorAtCurrentPosition` passes the already rotated facing on
unchanged and `ItemDoor.placeDoorBlock` picks the hinge from the neighbours, both as in 1.7.10; `getMetadataWithOffset` follows
1.7.10's table exactly (its modes 1 and 3 mirror the piece, so directional blocks, ladders and pistons there are no plain rotation).
Chests that legacy structures fill from a Forge `ChestGenHooks` category get the matching modern
loot table, so the pack's loot applies. `ChestGenHooks.addItem` additions become an extra pool on that table
(`ChestLootBridge1710`), and so do entries a mod puts straight into a piece class's chest array (`ChestCorridor.strongholdChestContents`,
`Library.strongholdLibraryChestContents`, `RoomCrossing.strongholdRoomCrossingChestContents`, `StructureMineshaftPieces.Corridor.mineshaftChestContents`,
`House2.villageBlacksmithChestContents`, `DesertPyramid.itemsToGenerateInTemple`, `JunglePyramid.junglePyramidsChestContents`,
`StructureNetherBridgePieces.Piece.field_111019_a` -> `chests/nether_bridge`): the arrays start empty and the live field is read when the table loads
(`StructureChestFields`). Forge fluids (`BlockFluidClassic`/`Finite`, `ItemFluidContainer`) flow by scheduled ticks and are drawn
by a built-in renderer; every legacy `Fluid` also gets a modern fluid, and fluid tanks of legacy tiles and containers
are exposed as NeoForge `FluidHandler` capabilities. `Keyboard`, `Mouse` and `KeyBinding` read the modern window and
register with the controls screen. ForgeMultipart's runtime mixin compiler works (Scala signatures of translated classes are rewritten to the relocated names, and ASM 5's lenient descriptor parsing is kept). Shaders written for the fixed-function pipeline are virtual (they compile "successfully"
and have no effect); VBO and vertex-array calls are emulated on top of immediate mode.


## Legacy emulation mode

`legacyEmulation.enabled = true` (off by default) turns vanilla 1.21 features back to how 1.7.10 and 1.12.2 played, for every mod: it works
on the game's own generation steps and the common `c:` tags, never on mod names (`core/emulation/LegacyEmulation`). Each part has its own
switch (`legacyEmulation.noRawOres`, `noDeepslate`, `noTuff`, `noCopper`, all on once the mode is on).

- **No raw ores.** A global loot modifier: a block in `c:ores` whose drops hold raw materials (`c:raw_materials`, or `raw_*` items) drops one
  of itself instead. At server start and every reload, each ore of `c:ores/<m>` that no recipe smelts gets the smelting and blasting
  recipe of its `c:raw_materials/<m>`. The raw iron, copper and gold blocks of ore veins become ore.
- **No deepslate** (generation only). The surface rule's deepslate (any surface rule, so packs and mod dimensions too) is stone; ore
  features whose targets only match deepslate also place in stone; deepslate ores that features or veins place become the stone-layer ore
  (`ns:deepslate_x` / `x_deepslate` without the deepslate part, if that block exists), else the deepslate ore stays. What structures place
  (ancient cities, trial chambers) is left alone. Client side, the textures of deepslate ores without a stone version get stone in place of
  their deepslate pixels (`OreTextureSweep`).
- **No tuff.** Tuff targets leave ore features, tuff that features place into the ground is not placed, and ore veins' tuff filler is stone.
- **No vanilla copper.** Copper ore targets and copper veins are gone (the vein's granite stays), loot loses the game's copper items and
  they leave the creative tabs. Recipes that make one of them are left out; recipes that take one take its common tag instead
  (`c:ingots/copper`, `c:raw_materials/copper`, `c:storage_blocks/copper`, `c:storage_blocks/raw_copper`, `c:ores/copper`), so the spyglass,
  lightning rod, brush and mods' recipes work with any mod's copper. A recipe that takes a copper item without a common tag (cut copper,
  bulbs) is left out. Copper that other mods add stays.

Hooks: `SurfaceRules$StateRule.tryApply`, `NoiseChunk.getInterpolatedState` (ore veins), `WorldGenRegion.setBlock` (features),
`OreFeature`/`ScatteredOreFeature` targets, `StructureStart.placeInChunk` (marks structure placement), `RecipeManager.apply`.
