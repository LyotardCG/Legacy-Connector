# Fabric mods of Minecraft 1.16.5: design and state

[Home](Home.md) | [Fabric 1.20.1](Fabric-1.20.1.md) | [Fabric 1.19.2](Fabric-1.19.2-Estimate.md) | [Fabric 1.18.2](Fabric-1.18.2.md) | [Forge 1.16.5](Legacy-1.16.5.md)

State (2026-12-25): **experimental, on by default (`versions.fabric1165=false` turns it off).** A first set of six mods is run by GitHub on a headless server
and client (`fabric1165-a`); nobody has played with them. On by default, the lane only moves jars that admit 1.16 and not 1.21.1, leaves Forge, NeoForge and
Connector's own jars alone, and without Sinytra Connector or Forgified Fabric API says in one line what to install. A 1.16 jar with an open range
(`>=1.16.2`) stays Connector's: move it into `mods/fabric-1.16.5/` yourself. A config file that already says `versions.fabric1165 = false` (written by a nightly of 2026-12-25 before the default
changed) stays off: set it to `true` or delete the line. The way of a jar, the names and the install are those of
[Fabric 1.20.1](Fabric-1.20.1.md); this page has only what differs.

## What it is worth

Modrinth lists 3,245 Fabric mods with a 1.16.5 file. Of the 2,000 most downloaded, 168 content mods and libraries exist only for Fabric and have no build for 1.21.1:
98 have a 1.20.1 build, 26 a 1.19.2 and 27 a 1.18.2 build, which are the better source. **17 need 1.16.5 itself**; their 1.16.5 files have about 85,700
downloads together, the largest (Erroring Entity Remover) 18,804. This is the smallest of the four lanes.

## Which jars

- `fabric.mod.json`, `depends.minecraft`: a range that admits 1.16.5, 1.16.4, 1.16.3 or 1.16.2 and not 1.21.1. An open range (`>=1.16.2`) is left to Sinytra
  Connector unless the player puts the jar into `mods/fabric-1.16.5/`; so is a jar that names no Minecraft version, which was common then.
- 1.16 and 1.16.1 are not taken by themselves (their biomes and dimensions differ).

## Names and stages

- Intermediary 1.16.5 -> Mojang 1.16.5 by `:loader:genFabricNames1165` at build time, never committed: 5,430 classes, 46,256 members.
- Stages `fabric-1.16.5 -> 1.16.5 -> 1.17.1 -> fabric-1.18.2 -> 1.18.2 -> fabric-1.19.2 -> 1.19.2 -> fabric-1.20.1 -> 1.20.1`; 1.17.1 has no Fabric stage of its own.
  Rendering, block entities, tags and tools of 1.16.5 come from the Forge 1.16.5 tables.
- Those tables are written in Mojang's 1.16.5 names, which a Fabric jar has already, so the MCP name step of the Forge lane leaves Fabric jars out. Compared over the
  43,879 members both sides name: no difference, so there is no `mc-members.tsv`.

## Fabric API

Fabric API 0.42.0+1.16 against the one of 1.21.1 (`tools/compat/fabric_api_delta.py --mc 1.16.5`): 270 classes and members are gone or changed, 122 have a row (112 of
them were there from the newer versions), 148 have none. Rows were written only for what two or more of the 35 test mods use:

| 1.16.5 | Now | Test mods |
|---|---|---|
| `FabricToolTags`, `FabricBlockSettings.breakByTool` | vanilla's item tags of the same name; the block gets the mining and tier tags as a Forge mod's `harvestTool` does | 7 |
| `EntityRendererRegistry.register` with a factory over the dispatcher | the way of a Forge 1.16.5 renderer | 4 |
| `BlockEntityRendererRegistry.register` with a function over the dispatcher | the same | 3 |
| `BlockEntityClientSerializable` | the loader adds the four methods 1.21.1 asks (`mc-defaults.tsv`) | 3 |
| `TagRegistry` | tags by name, common tags under their 1.21.1 names | 3 |
| `PlayerStream` | `PlayerLookup` | 2 |
| a configured feature added to biomes by its id | the layer writes the placed feature of the same id (`FabricBiomes1165`) | 1 |
| Mod Menu's old package (`io.github.prospector.modmenu.api`) | its present one, so the config button stays | 5 |

The tag files `data/fabric/tags/items/{axes,hoes,pickaxes,shovels,swords,shears}.json` go to the tags of 1.21.1 in all Fabric versions (four of the 1.18.2 and
1.16.5 test mods ship them for their tools). Swords and shears as a block's tool set nothing. Two or more `breakByTool` calls on one block keep the last tool.

The rows are in `forward/fabric-1.16.5/`, the helpers in `org.kylebeep.legacyconnector.fabric.v1_16_5`.

## Offline measure

35 mods from Modrinth (at most 2.5 MB each; `test-mods-fabric1165*/`, never committed): 16 of the 17 that need 1.16.5 itself (Fabric Discord Link is too large) and 19 more whose newest build is
for 1.16.5. All 35 are translated; 21 have no missing reference to Minecraft, NeoForge or Fabric API, the other 14 miss 35 symbols. Mixins are not counted: an injection
without a place is taken out with a note, 64 notes in Redstone Tweaks alone.

In a game: `tools/dev/verify.sh fabric1165-a` (six mods, pinned; Survival Additions is not among them: it uses Fabric Shield Lib without bringing it and is left out with that sentence) and the client scenario `fabric1165-blocks-a`.
A second set, `fabric1165-b` with the scenario `fabric1165-blocks-b`, holds eleven of the most downloaded Fabric-only content mods (Flame Sweeping,
Limitless Structure Block, Pipe Blocker, Just Enough Speed, Stairdoors, Why Am I On Fire, Erroring Entity Remover, NoElytra, Campanion, Teeny Coal, Bring
Decay); it was not checked offline and has not run yet.

## Left out: one or two mods each

| Missing | Mods |
|---|---|
| Satin's accessors of render type parts (bundled library, shaders) | 2 (Origins Plus, Phantom Blood) |
| `FabricRegistry.build`, the old registry constructor | 2 (Mesh and Basic Materials, which bundles it) |
| `FabricStructureBuilder`, built-in structures in biome modifications | 1 |
| Fabric Loader's internals | 1 (That Or This) |
| dimension registry internals | 1 (Some Forge Patches Ported) |
| `DynamicAttributeTool` | 1 (Supernatural Crops) |
| one to three other members, a different one each | 8 mods |

GeckoLib 3, Cardinal Components 2 and Satin as separate mods were not compared (2 mods each). Mods that bundle `autoconfig1u` (5) bring its code along; its config screens
ask Cloth Config, whose 1.21.1 build was compared only for the 1.18.2 and 1.19.2 mods.

## Next

The first start in a game. After it only what a second mod needs: every gap known today belongs to one or two mods.
