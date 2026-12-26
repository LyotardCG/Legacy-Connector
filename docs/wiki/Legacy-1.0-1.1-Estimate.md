# Legacy 1.0 and 1.1: estimate

Estimate for Minecraft 1.0.0 and 1.1 mods, pulled forward by the maintainer on 2026-12-21 (the roadmap had called the whole pre-1.2 jar-mod era "not feasible"). Back to [Home](Home.md).
Written before any hosting code, from the real archives. Related: [Legacy 1.2.5](Legacy-1.2.5.md) (the route this note recommends), [Legacy b1.7.3](Legacy-b1.7.3.md),
[Legacy 1.4.7 estimate](Legacy-1.4.7-Estimate.md). The result of the work is in [Legacy 1.1](Legacy-1.1.md).

## What a 1.0 / 1.1 mod is

- Same shape as a 1.2.5 mod ([Legacy 1.2.5](Legacy-1.2.5.md), "What a 1.2.5 mod is"): `mod_*` classes in the default package (`BaseMod` subclasses) compiled against the **obfuscated** game, client and server
  obfuscated separately, distributed as a zip to be merged into `minecraft.jar` or dropped into ModLoader's `mods/` folder; many 1.1 mods also have a ModLoaderMP/SMP server build.
- Block ids 0 to 255, item ids 256 and up, 4-bit metadata, sprite-sheet indices (`terrain.png`, `items.png`): the numeric-id model the 1.4.7 layer already has. 1.2 added the Anvil format and the 256 world height,
  so 1.0 and 1.1 worlds are McRegion with 128 blocks; mods only see that through chunk-generation hooks (`GenerateSurface(World, Random, int, int)` is the same call).
- Forge exists in a very early form (3.x for 1.1/1.0 builds: top-level package `forge`, `MinecraftForge`, `ITextureProvider`, `NetworkMod`). It is not FML-free from 1.2.3 on, but the 1.1 builds in the corpus
  (Forge 1.3.1) are plain ModLoader + `forge/*`.

## Measured API delta from 1.2.5

Read with `javap` from the real `ModLoader.class` / `BaseMod.class` of 1.0.0 (the Aether 1.03 distribution, 40,731 bytes, client) and of 1.1 (ModLoaderMP Server 1.1 v3, 34,012 bytes, server), compared with the 1.2.5 list in
[Legacy 1.2.5](Legacy-1.2.5.md):

| | 1.0.0 / 1.1 | 1.2.5 |
|---|---|---|
| `ModLoader` statics | **capitalised** (Beta spelling): `AddName AddRecipe AddShapelessRecipe AddSmelting AddSpawn RemoveSpawn RegisterBlock RegisterEntityID RegisterTileEntity RegisterKey SetInGameHook SetInGUIHook AddArmor AddLocalization AddAllFuel AddAchievementDesc AddAllRenderers OpenGUI DispenseEntity OnItemPickup OnTick PopulateChunk RegisterAllKeys RegisterAllTextureOverrides RenderInvBlock RenderWorldBlock TakenFromCrafting TakenFromFurnace ThrowException`; lower case only for the helpers `addAnimation addOverride getLoadedMods getLogger getMinecraftInstance getPrivateValue setPrivateValue getUniqueBlockModelID getUniqueEntityId getUniqueSpriteIndex isGUIOpen isModLoaded loadConfig saveConfig loadImage` | all lower case |
| statics 1.2.5 added | no `addBiome/removeBiome`, `addTrade`, `addEntityTracker`, `registerPacketChannel`, `sendPacket`, `serverChat`, `addCommand` | present |
| `BaseMod` hooks | `getVersion()` and `load()` lower case, every other hook capitalised: `ModsLoaded`, `OnTickInGame(float, Minecraft)` returning boolean (server: `OnTickInGame(MinecraftServer)`, void), `OnTickInGUI`, `KeyboardEvent`, `GenerateSurface/GenerateNether`, `AddRenderer`, `RegisterAnimation`, `RenderWorldBlock`, `RenderInvBlock`, `AddFuel`, `TakenFromCrafting`, `TakenFromFurnace`, `OnItemPickup`, `DispenseEntity` | lower case |
| ModLoaderMP | `BaseModMp`, `ModLoaderMp`, `Packet230ModLoader` (same packet-230 model) | same |
| game | 931 (1.0.0) / 965 (1.1) client classes against 1033 in 1.2.5; 94% of them exist in 1.4.7 (877 of 931, 904 of 965); 89-90% of the members join by name | 96% / 95% |

So the facade the 1.2.5 route already has for Beta-spelled calls (`Notch125To147.MODLOADER_STATICS`, `BASEMOD_HOOKS`: capitalised name to the 1.4.7 shim's lower-case one) is what 1.0 and 1.1 need, and
unlike 1.2.5 it is the *normal* case here: 39 of the 40 ModLoader mods of the 1.1 corpus and 38 of 39 of the 1.0 corpus call at least one capitalised static (the real 1.0/1.1 `ModLoader` has 11 statics Beta's list lacks, `OpenGUI`, `AddAllFuel`, `OnTick`, ...; they are added to it). 1.1 and 1.0 share 930 of their
931 / 965 classes, and their obfuscations resemble each other (a 1.1 jar resolves at 40 to 60% in the 1.0 table, 100% in its own), so detection keeps the two apart by a margin.

## Which route

**(a)** rename the jar to 1.4.7's obfuscation through a Feather join and host it on the 1.4.7 chain, exactly as 1.2.5 (`Notch125To147`, one more table), versus **(b)** extend the Beta platform
(`BetaDeobfuscator`, 12.5k-line shim, no AI task system, 128 height).

Recommendation: **(a)**. The class overlap with 1.4.7 is 94% (Beta's with 1.2.5 is 63%), mods of this era use the same numeric-id/sprite-sheet model, the 1.4.7 chain is the tested one, and the join generator
is already parameterised by data (Ornithe publishes Calamus and Feather for `1.1-client/-server` and `1.0.0-client/-server`, CC0, the same build.25/26 line as 1.2.5). Cost per release: one table
(`:loader:genMappings11`, `genMappings10`), one detection table (`tools/gen_notch_early.py`), version constants, no new shim code except what the probe shows missing.

## Corpus (step 2 of the work; numbers in [Legacy 1.1](Legacy-1.1.md))

Downloaded from MCArchive (53 archives for 1.1/1.1.0, 59 for 1.0.0 including a few 1.0.1 server builds), audited with `tools/compat/scan_early.py` (a thin wrapper of `scan_125.py`: ModLoader mod vs
jar mod that replaces game classes):

| | 1.1 | 1.0 |
|---|---|---|
| install units | 59 | 62 |
| `mod_*` ModLoader mods (`mod`, `mod-with-patches`) | 40 | 39 |
| jar mods / patches that replace game classes (`jar-mod`, `game-patch`) | 7 | 12 |
| API distributions (ModLoader, ModLoaderMP, Forge), CraftBukkit builds, libraries | 4 + 2 + 6 | 2 + 4 + 5 |
| ModLoader mods whose obfuscation fits the release (at least 60%, clearly better than its neighbour) | 40 of 40 | 28 of 39 |

So **about 80% of the units that are mods at all are plain ModLoader mods** (1.1: 40 of 47 = 85%; 1.0: 39 of 51 = 76%), not base-class replacements. The replacers are the API-style patches (Player API, GuiAPI, Smart
Moving standalone, SinglePlayerCommands, ModOptionsAPI) and a few big jar mods (Aether: 907 of its 1,170 classes are game classes). The 11 undetected 1.0 units are 1.0.1 server builds and BuildCraft 2.1.1, built against
another obfuscation (1.0.1-server, a 1.0 release candidate): reported as "not 1.0.0", never mis-hosted.

## Risks

- **Server builds**: client and server of 1.0.x are obfuscated separately and 1.0.1 changed the server's names; only the 1.0.0 and 1.1 builds Calamus publishes are fingerprinted.
- **Behavioural drift** between 1.1 and 1.4.7 (1.3's integrated server and packet layer, 1.2's Anvil/height, the world is generated by the modern game anyway). Most content mods (blocks, items, recipes, tiles,
  renderers by sheet index) are not affected; mods that hook `GenerateSurface` get 1.4.7's chunk ranges.
- "Links" is weak evidence, as for 1.2.5: unjoined game members become empty placeholders. Nothing here was run in a game client.
- Mods of the era that need the ModLoader `Packet230` server side only matter for multiplayer, which the layer does not host for legacy mods.

## Infeasible and stays reported-only

- Jar mods that replace game classes (Aether, Essence of Life, POWERFUL_AXES, Minecart Compatibility Layer): their payload is edited `Block`/`World`/`Entity...` classes under obfuscated names; same policy as 1.2.5 and Beta
  (copies of game classes are dropped and reported, a jar that is mostly such classes is not hosted).
- API-style patches (Player API, GuiAPI, Smart Moving standalone, SinglePlayerCommands, AudioMod): they patch `EntityPlayer`/`GuiScreen`, with no `mod_*` class. The ModLoader variants (Smart Moving for ModLoader) link.
- CraftBukkit/MCPC builds (MCP-named server classes) and RC builds with other obfuscation (1.0.1 server builds are hosted, see [Legacy 1.1](Legacy-1.1.md)): detected where possible, reported "not supported".
- Alpha, Beta (before 1.0) and anything older stay as before: not feasible (Beta 1.7.3 has its own platform).
