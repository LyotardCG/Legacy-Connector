# Legacy 1.1 and 1.0.0 corpus

The first measured look at real Minecraft 1.1 and 1.0.0 mods (2026-12-21), for [Legacy 1.0 and 1.1 estimate](Legacy-1.0-1.1-Estimate.md) and [Legacy 1.1](Legacy-1.1.md). Input: the archives of the
MCArchive categories "1.1"/"1.1.0" (53 archives that could be downloaded) and "1.0.0" (59; includes some 1.0.1 server builds), fetched with `tools/compat/fetch_mcarchive_mods.py` into the gitignored
`test-mods-11/` and `test-mods-10/`, never committed. Tool: `tools/compat/scan_early.py` (read-only, a wrapper of `scan_125.py` with the 1.1 / 1.0.0 name tables `detect/notch-<version>.txt.gz` written by
`tools/gen_notch_early.py`). Re-run: `python -I tools/compat/scan_early.py test-mods-11 --mc 1.1 --md out.md`. In the tables, "fit" is the share of the unit's obfuscated member references that resolve in the
release's names / in 1.2.5's names (a unit of the release resolves at about 100% in its own table, 40 to 60% in the neighbouring release's, below 15% in 1.2.5's).

Status: `mod` (a `mod_*` mod), `mod-with-patches` (mod + a few edited game classes), `jar-mod` (mostly replaced game classes), `game-patch` (edited game classes, no mod class), `api-distribution`
(ModLoader, ModLoaderMP, Forge zips), `craftbukkit-build`, `library`. "ModLoader call spelling": `upper` = capitalised statics only (`AddName`), `lower` = lower-case only,
`mixed` = both: the real 1.0 / 1.1 `ModLoader` spells most statics capitalised and a few helpers (`getMinecraftInstance`, `getLogger`, `addOverride`, ...) lower case, so `mixed` is the normal case (1.2.5 mods are all `lower`).

## Minecraft 1.1


| | Count |
|---|---|
| archive files | 53 |
| install units (a zip with SMP/SSP folders or nested zips is several) | 59 |
| units with a `mod_*` entry class | 42 |
| status `api-distribution` | 4 |
| status `craftbukkit-build` | 2 |
| status `game-patch` | 7 |
| status `library` | 6 |
| status `mod` | 36 |
| status `mod-with-patches` | 4 |

Side (non-library units): client 38, craftbukkit 2, server 13.
API evidence: ModLoader 47, ModLoaderMP 32, Forge3 18, BuildCraft 11, IC2 11, PlayerAPI 6, Forestry 4, NEI 3, AudioMod 3, Bukkit/CraftBukkit 2, GuiAPI 1, ShockAhPI 1.
ModLoader call spelling: lower 2, mixed 36, upper 7.

| unit | status | side | classes | entry | APIs | replaced vanilla | bundled | 1.1 / 1.2.5 fit |
|---|---|---|---|---|---|---|---|---|
| Backpack_CLIENT_1-1-0_v2-2.zip | mod | client | 5 | mod_Backpack | ModLoader, ModLoaderMP | 0 (0%) | - | 100% / 2% |
| Backpack_SERVER_1-1-0_v2-2.zip | mod | server | 4 | mod_Backpack | ModLoader, ModLoaderMP | 0 (0%) | - | 100% / 6% |
| BlockHelper-1.0.0-1.1-client.jar | mod | client | 35 | mod_BlockHelper | ModLoader, ModLoaderMP, BuildCraft, IC2, Forestry | 0 (0%) | - | 100% / 5% |
| BlockHelper-1.0.0-1.1-mcpc.jar | craftbukkit-build | craftbukkit | 24 | mod_BlockHelper | ModLoader, ModLoaderMP, BuildCraft, IC2, Forestry | 0 (0%) | - | - / - |
| BlockHelper-1.0.0-1.1-server.jar | mod | server | 24 | mod_BlockHelper | ModLoader, ModLoaderMP, BuildCraft, IC2, Forestry | 0 (0%) | - | 100% / 0% |
| ComputerCraft1.3.zip `ComputerCraft/` | mod | client | 347 | mod_CCTurtle, mod_ComputerCraft | ModLoader, ModLoaderMP, Forge3 | 0 (0%) | - | 100% / 3% |
| ComputerCraftServer1.3.zip `ComputerCraft/` | mod | server | 339 | mod_CCTurtle, mod_ComputerCraft | ModLoader, ModLoaderMP, Forge3 | 0 (0%) | - | 100% / 5% |
| CraftSpawners_1-8_1-1-0_into_mods.zip | mod | client | 3 | mod_CraftableMobSpawners | ModLoader | 0 (0%) | - | 100% / 2% |
| Crossbows-0.2a.zip | mod | client | 4 | mod_Crossbows | ModLoader | 0 (0%) | - | 100% / 0% |
| CustomRecipes_v3-3_1-1-0.zip | mod | client | 2 | mod_CustomRecipes | ModLoader | 0 (0%) | - | 100% / 14% |
| EE2ClientV1.39.zip!mods/EE2ModV1.39.zip | mod | client | 165 | mod_EE | ModLoader, ModLoaderMP, Forge3, BuildCraft, IC2 | 0 (0%) | - | 100% / 2% |
| EE2ServerV1.39.zip | mod | server | 138 | mod_EE | ModLoader, ModLoaderMP, Forge3, BuildCraft, IC2 | 0 (0%) | - | 100% / 3% |
| GLSL 2.1.2 1.1.0.zip!GLSL 2.1.2 1.1.0/nitrous.jar | library | unknown | 552 | - | - | 0 (0%) | - | - / - |
| GLSL 2.1.2 1.1.0.zip `GLSL 2.1.2 1.1.0/mods/shaders/contents/files/` | library | client | 1 | - | - | 0 (0%) | - | 100% / 0% |
| GLSL 2.1.2 1.1.0.zip `GLSL 2.1.2 1.1.0/mods/shaders/contents/hooks/` | library | unknown | 8 | - | - | 0 (0%) | - | - / - |
| GuiAPI-0.13.1-1.1.zip | game-patch | client | 638 | - | GuiAPI | 1 (0%) | - | 100% / 0% |
| InvTweaks-1.36-1.1.zip | mod | client | 34 | mod_InvTweaks | ModLoader | 0 (0%) | - | 100% / 13% |
| LogisticsPipes-BC2-0.1.7.zip | mod | client | 82 | mod_LogisticsPipes | ModLoader, Forge3, BuildCraft | 0 (0%) | - | 100% / 5% |
| MC 1.1 - Player API server 1.3.zip | game-patch | server | 5 | - | PlayerAPI | 1 (20%) | - | 100% / 6% |
| MC 1.1 - Smart Moving 6.6.zip!SmartMoving Standalone Minecraft-js-qn.zip | game-patch | client | 30 | - | - | 3 (10%) | - | 100% / 3% |
| MC 1.1 - Smart Moving 6.6.zip!SmartMoving Standalone hh-uh.zip | game-patch | client | 27 | - | PlayerAPI | 2 (7%) | - | 100% / 1% |
| MC 1.1 - Smart Moving 6.6.zip!SmartMoving for ModLoader.zip | mod | client | 35 | mod_SmartMoving | ModLoader, PlayerAPI | 0 (0%) | - | 98% / 0% |
| MC 1.1 - Smart Moving 6.6.zip!SmartMoving Client for ModLoaderMp.zip | mod | client | 35 | mod_SmartMovingMp | ModLoader, ModLoaderMP, PlayerAPI | 0 (0%) | - | 98% / 0% |
| MC 1.1 - Smart Moving 6.6.zip!SmartMoving Server for ModLoaderMp.zip | mod | server | 11 | mod_SmartMovingMp | ModLoader, ModLoaderMP, PlayerAPI | 0 (0%) | - | 100% / 0% |
| ModLoaderMP 1.1 v3.zip | api-distribution | client | 9 | - | ModLoader, ModLoaderMP | 3 (75%) | 5 | 100% / 7% |
| ModLoaderMP Server 1.1 v3.zip | api-distribution | server | 19 | - | ModLoader, ModLoaderMP, Forge3 | 10 (100%) | 9 | 100% / 7% |
| NEI_RedPowerPlugin 1.1.2.zip | library | client | 11 | - | ModLoader, NEI | 0 (0%) | - | 100% / 14% |
| NotEnoughItems-Server 1.1.2.zip | mod-with-patches | server | 9 | mod_NotEnoughItems | ModLoader, ModLoaderMP, NEI | 1 (11%) | - | 100% / 4% |
| Pfaeffs_Mod_V0.9.1.zip `modfiles/` | mod | client | 15 | mod_Allocator, mod_ChestTrap | ModLoader | 0 (0%) | - | 100% / 3% |
| PlasticCraft _v3.0.2_.zip!PlasticCraft.zip | mod | client | 56 | mod_PlasticCraft | ModLoader, ModLoaderMP, Forge3 | 0 (0%) | - | 100% / 3% |
| PlasticCraft _v3.0.2_.zip!PlasticCraft.zip `plasticcraft/` | mod | client | 56 | mod_PlasticCraft | ModLoader, ModLoaderMP, Forge3 | 0 (0%) | - | 100% / 3% |
| Railcraft_Client_3.0.0_Automation.zip | mod | client | 3 | mod_RailcraftAutomation | ModLoader, ModLoaderMP, Forge3 | 0 (0%) | - | 100% / 0% |
| Railcraft_Client_3.0.0_Buildcraft.zip | mod | client | 3 | mod_RailcraftBuildcraft | ModLoader, ModLoaderMP | 0 (0%) | - | 100% / 0% |
| Railcraft_Client_3.0.0_Extras.zip | mod | client | 3 | mod_RailcraftExtras | ModLoader, ModLoaderMP | 0 (0%) | - | 100% / 0% |
| Railcraft_Client_3.0.0_Factory.zip | mod | client | 3 | mod_RailcraftFactory | ModLoader, ModLoaderMP | 0 (0%) | - | 100% / 0% |
| Railcraft_Client_3.0.0_Infrastructure.zip | mod | client | 3 | mod_RailcraftInfrastructure | ModLoader, ModLoaderMP | 0 (0%) | - | 100% / 0% |
| Railcraft_Client_3.0.0_Rails.zip | mod | client | 3 | mod_RailcraftRails | ModLoader, ModLoaderMP | 0 (0%) | - | 100% / 0% |
| SAPI r15.zip | mod-with-patches | client | 36 | mod_SAPI, mod_SAPIRender | ModLoader, ShockAhPI, PlayerAPI | 3 (8%) | - | 100% / 2% |
| SDK_s Mods Server 1.1 v1.zip `minecraft_server/` | mod-with-patches | server | 100 | mod_SdkFps, mod_SdkGrapplingHook | ModLoader, ModLoaderMP | 1 (1%) | - | 100% / 4% |
| SinglePlayerCommands-MC1.1.0_V3.1.1.jar!WorldEdit.jar | library | unknown | 334 | - | Bukkit/CraftBukkit | 0 (0%) | - | - / - |
| SinglePlayerCommands-MC1.1.0_V3.1.1.jar | game-patch | client | 46 | - | AudioMod | 1 (2%) | - | 100% / 3% |
| SinglePlayerCommands-MC1.1.0_V3.1.1.zip!WorldEdit.jar | library | unknown | 334 | - | Bukkit/CraftBukkit | 0 (0%) | - | - / - |
| SinglePlayerCommands-MC1.1.0_V3.1.1.zip | game-patch | client | 26 | - | AudioMod | 1 (4%) | - | 100% / 3% |
| SmokingChimney_1-1-0.zip | mod | client | 4 | mod_Chimney | ModLoader | 0 (0%) | - | 100% / 0% |
| SneakyPipes-0.0.2.zip | mod | client | 8 | mod_SneakyPipes | ModLoader, Forge3, BuildCraft | 0 (0%) | - | 100% / 4% |
| TaleOfKingdoms 1.1.0.zip | mod | client | 75 | mod_HeroesGuild | ModLoader | 0 (0%) | - | 100% / 1% |
| Timber.zip | mod | client | 2 | mod_Timber | ModLoader | 0 (0%) | - | 100% / 0% |
| TooManyItems2012_01_12.zip | mod-with-patches | client | 20 | mod_TooManyItems | ModLoader | 1 (5%) | - | 100% / 8% |
| ee-v6.22.zip!mods/EquivalentExchange6.22.zip | mod | client | 171 | mod_EE | ModLoader, ModLoaderMP, Forge3, BuildCraft, IC2 | 0 (0%) | - | 100% / 2% |
| forestry-client-A-1.3.4.4.jar | mod | client | 479 | mod_BuildCraftZFP, mod_Forestry | ModLoader, ModLoaderMP, Forge3, BuildCraft, IC2, Forestry | 0 (0%) | - | 100% / 3% |
| industrialcraft-2-client_1.71.jar | mod | client | 308 | mod_IC2 | ModLoader, ModLoaderMP, Forge3, AudioMod, BuildCraft, IC2, NEI | 0 (0%) | - | 100% / 3% |
| industrialcraft-2-server_1.71.jar | mod | server | 260 | mod_IC2 | ModLoader, ModLoaderMP, Forge3, BuildCraft, IC2 | 0 (0%) | - | 100% / 7% |
| magicwands_v3-5_1-1-0_client.zip | mod | client | 8 | mod_MagicWands | ModLoader, ModLoaderMP | 0 (0%) | - | 100% / 3% |
| magicwands_v3-5_1-1-0_server.zip | mod | server | 9 | mod_MagicWands | ModLoader, ModLoaderMP | 0 (0%) | - | 100% / 2% |
| minecraftforge-client-1.3.1.zip | api-distribution | client | 104 | - | ModLoader, Forge3 | 61 (100%) | 43 | 100% / 3% |
| minecraftforge-server-1.3.1.zip | api-distribution | server | 81 | - | ModLoader, ModLoaderMP, Forge3 | 48 (100%) | 33 | 100% / 6% |
| moapi.8.zip | game-patch | client | 33 | - | - | 4 (12%) | - | 100% / 0% |
| mod_advanced-machines-server-3.2-beta1_cb1846.zip | craftbukkit-build | craftbukkit | 23 | mod_IC2AdvancedMachines | ModLoader, ModLoaderMP, Forge3, IC2 | 0 (0%) | - | - / - |
| mod_advancedmachines-3.2-beta-1-server.zip | mod | server | 23 | mod_IC2AdvancedMachines | ModLoader, ModLoaderMP, Forge3, IC2 | 0 (0%) | - | 100% / 10% |

## Minecraft 1.0.0


| | Count |
|---|---|
| archive files | 59 |
| install units (a zip with SMP/SSP folders or nested zips is several) | 62 |
| units with a `mod_*` entry class | 46 |
| status `api-distribution` | 2 |
| status `craftbukkit-build` | 4 |
| status `game-patch` | 7 |
| status `jar-mod` | 5 |
| status `library` | 5 |
| status `mod` | 32 |
| status `mod-with-patches` | 7 |

Side (non-library units): client 47, craftbukkit 4, server 4, unknown 2.
API evidence: ModLoader 51, ModLoaderMP 28, Forge3 24, BuildCraft 13, IC2 11, PlayerAPI 7, AudioMod 6, Bukkit/CraftBukkit 4, ShockAhPI 3, Forestry 3, GuiAPI 1, NEI 1.
ModLoader call spelling: lower 2, mixed 39, upper 6.

| unit | status | side | classes | entry | APIs | replaced vanilla | bundled | 1.0.0 / 1.2.5 fit |
|---|---|---|---|---|---|---|---|---|
| 1-2_1-0-0_WolfGuardianBlock.zip | mod | client | 4 | mod_WolfHead | ModLoader | 0 (0%) | - | 100% / 0% |
| Aether 1.0.0 v1.04_1 Final.zip `Aether_1.04_1_Final/Jar/` | jar-mod | client | 1219 | mod_Aether, mod_SAPI | ModLoader, ModLoaderMP, Forge3, ShockAhPI, PlayerAPI, AudioMod | 907 (77%) | 48 | 99% / 1% |
| Aether_1.03.zip `Jar/` | jar-mod | client | 1210 | mod_Aether, mod_SAPI | ModLoader, ModLoaderMP, Forge3, ShockAhPI, PlayerAPI, AudioMod | 907 (78%) | 48 | 99% / 1% |
| Backpack_CLIENT_1-0-0_v2-1.zip | mod | client | 5 | mod_Backpack | ModLoader, ModLoaderMP | 0 (0%) | - | 100% / 3% |
| Backpack_SERVER_1-0-0_v2-1.zip | mod | server | 4 | mod_Backpack | ModLoader, ModLoaderMP | 0 (0%) | - | 56% / 0% |
| BlockHelper-1.0.0-1.0-client.jar | mod | client | 33 | mod_BlockHelper | ModLoader, ModLoaderMP, BuildCraft, IC2, Forestry | 0 (0%) | - | 100% / 0% |
| BlockHelper-1.0.0-1.0-mcpc.jar | craftbukkit-build | craftbukkit | 22 | mod_BlockHelper | ModLoader, ModLoaderMP, BuildCraft, IC2, Forestry | 0 (0%) | - | - / - |
| BlockHelper-1.0.0-1.0-server.jar | mod | client | 22 | mod_BlockHelper | ModLoader, ModLoaderMP, BuildCraft, IC2, Forestry | 0 (0%) | - | 50% / 0% |
| ComputerCraft1.2.zip `ComputerCraft/` | mod | client | 310 | mod_ComputerCraft | ModLoader, ModLoaderMP | 0 (0%) | - | 100% / 1% |
| ComputerCraftServer1.2.zip `ComputerCraft/` | mod | unknown | 306 | mod_ComputerCraft | ModLoader, ModLoaderMP | 0 (0%) | - | 38% / 0% |
| CraftSpawners_1-7_1-0-0_into_mods.zip | mod | client | 3 | mod_CraftableMobSpawners | ModLoader | 0 (0%) | - | 100% / 2% |
| CustomRecipes_v3-0_mc1-0-0.zip | mod | client | 2 | mod_CustomRecipes | ModLoader | 0 (0%) | - | 100% / 14% |
| Essence of Life-1.0.0-1.0.zip `Essence of Life 1.0/Jar/` | jar-mod | client | 10 | mod_Armour, mod_LifeIngot | ModLoader | 3 (30%) | - | 100% / 0% |
| GLSL 2.0.0-RC1 1.0.0.zip!GLSL 2.0.0-RC1 1.0.0/nitrous.jar | library | unknown | 552 | - | - | 0 (0%) | - | - / - |
| GLSL 2.0.0-RC1 1.0.0.zip `GLSL 2.0.0-RC1 1.0.0/mods/shaders/contents/files/` | library | client | 1 | - | - | 0 (0%) | - | 100% / 0% |
| GLSL 2.0.0-RC1 1.0.0.zip `GLSL 2.0.0-RC1 1.0.0/mods/shaders/contents/hooks/` | library | unknown | 11 | - | - | 0 (0%) | - | - / - |
| GuiAPI-0.12.0-1.0.0.zip | game-patch | client | 563 | - | GuiAPI | 1 (0%) | - | 100% / 3% |
| MC 1.0.0 - Player API client 1.6.zip | game-patch | client | 5 | - | PlayerAPI | 1 (20%) | - | 100% / 0% |
| MC 1.0.0 - Smart Moving 5.2.zip!SmartMoving Standalone Minecraft-aes-zn.zip | game-patch | client | 28 | - | ModLoader | 3 (11%) | - | 100% / 3% |
| MC 1.0.0 - Smart Moving 5.2.zip!SmartMoving Standalone ki-di-qd.zip | game-patch | client | 29 | - | ModLoader, PlayerAPI | 3 (10%) | - | 99% / 1% |
| MC 1.0.0 - Smart Moving 5.2.zip!SmartMoving for ModLoader.zip | mod | client | 32 | mod_SmartMoving | ModLoader, PlayerAPI | 0 (0%) | - | 98% / 1% |
| MC 1.0.1 - Player API server 1.6.zip | game-patch | server | 5 | - | PlayerAPI | 1 (20%) | - | 47% / 1% |
| MagicDust_1-0-0.zip | mod | client | 3 | mod_MagicLightDust | ModLoader | 0 (0%) | - | 100% / 6% |
| MagicWands_3-3_1-0-0.zip | mod | client | 8 | mod_MagicWands | ModLoader | 0 (0%) | - | 100% / 1% |
| Minecart_Compatibility_Layer_Client-3.0.zip | jar-mod | client | 6 | - | ModLoader | 3 (50%) | - | 100% / 2% |
| MinefactoryReloaded_v1.40.zip | craftbukkit-build | craftbukkit | 84 | mod_MineFactory, mod_MineFactoryCompat_Grass | ModLoader, ModLoaderMP, Forge3, Bukkit/CraftBukkit, BuildCraft | 0 (0%) | - | - / - |
| NotEnoughItems-Client 1.0.5.zip | mod-with-patches | client | 60 | mod_NotEnoughItems | ModLoader, ModLoaderMP, Forge3, NEI | 1 (2%) | 1 | 100% / 4% |
| POWERFUL_AXES-1-0-0.zip | jar-mod | client | 1 | - | - | 1 (100%) | - | 100% / 0% |
| PlasticCraft _v2.3_.zip!PlasticCraft.zip | mod | client | 40 | mod_PlasticCraft | ModLoader, Forge3 | 0 (0%) | - | 100% / 2% |
| Railcraft_Client-2.0.0.zip | mod | client | 143 | mod_Railcraft | ModLoader, ModLoaderMP, Forge3, BuildCraft, IC2 | 0 (0%) | - | 100% / 3% |
| Railcraft_Server-2.0.0.zip | mod | server | 114 | mod_Railcraft | ModLoader, ModLoaderMP, Forge3, BuildCraft, IC2 | 0 (0%) | - | 38% / 1% |
| SAPI r12.zip `bin/` | mod-with-patches | client | 27 | mod_SAPI | ModLoader, ShockAhPI, PlayerAPI | 4 (15%) | - | 100% / 1% |
| SinglePlayerCommands-MC1.0.0_V3.0.1.jar!WorldEdit.jar | library | unknown | 334 | - | Bukkit/CraftBukkit | 0 (0%) | - | - / - |
| SinglePlayerCommands-MC1.0.0_V3.0.1.jar | game-patch | client | 39 | - | AudioMod | 1 (3%) | - | 100% / 2% |
| SinglePlayerCommands-MC1.0.0_V3.0.1.zip!WorldEdit.jar | library | unknown | 334 | - | Bukkit/CraftBukkit | 0 (0%) | - | - / - |
| SinglePlayerCommands-MC1.0.0_V3.0.1.zip | game-patch | client | 25 | - | AudioMod | 1 (4%) | - | 100% / 2% |
| TaleOfKingdoms 1.3.0 Pre2.zip | mod | client | 68 | mod_HeroesGuild | ModLoader | 0 (0%) | - | 100% / 3% |
| ThaumCraft-1.0.1.zip | mod | client | 42 | mod_ThaumCraft | ModLoader, Forge3 | 0 (0%) | - | 100% / 3% |
| Timber_1.0.0.zip `minecraft/` | mod | client | 2 | mod_Timber | ModLoader | 0 (0%) | - | 100% / 0% |
| TooManyItems2011_11_13.zip | mod-with-patches | client | 15 | mod_TooManyItems | ModLoader | 1 (7%) | - | 63% / 4% |
| TooManyItems2011_11_29.zip | mod-with-patches | client | 19 | mod_TooManyItems | ModLoader | 1 (5%) | - | 100% / 6% |
| Tropicraft_2.5_MC1.0.zip!put contents in .minecraft folder/mods/tropicraft2.5.zip | mod | client | 59 | mod_tropicraft | ModLoader | 0 (0%) | - | 100% / 2% |
| _1.0.0_ Somnia v17 ML.zip | mod-with-patches | client | 7 | mod_Somnia, mod_Somnia_GuiBed | ModLoader, Forge3 | 1 (14%) | - | 100% / 1% |
| buildcraft-client-A-core-2.1.1.zip | mod | client | 57 | mod_BuildCraftCore | ModLoader, ModLoaderMP, Forge3, BuildCraft | 0 (0%) | - | 53% / 0% |
| buildcraft-client-B-builders-2.1.1.zip | mod | client | 50 | mod_BuildCraftBuilders | ModLoader, ModLoaderMP, Forge3, BuildCraft | 0 (0%) | - | 42% / 0% |
| buildcraft-client-B-energy-2.1.1.zip | mod | client | 53 | mod_BuildCraftEnergy | ModLoader, ModLoaderMP, Forge3, BuildCraft | 0 (0%) | - | 36% / 0% |
| buildcraft-client-B-factory-2.1.1.zip | mod | client | 47 | mod_BuildCraftFactory | ModLoader, ModLoaderMP, Forge3, BuildCraft | 0 (0%) | - | 38% / 0% |
| buildcraft-client-B-transport-2.1.1.zip | mod | client | 45 | mod_BuildCraftTransport | ModLoader, ModLoaderMP, Forge3, BuildCraft | 0 (0%) | - | 40% / 0% |
| buildcraft-logisticspipes0.1.5A.zip | mod | client | 61 | mod_LogisticsPipes | ModLoader, Forge3, BuildCraft | 0 (0%) | - | 100% / 10% |
| chimney_1-0-0.zip | mod | client | 4 | mod_Chimney | ModLoader | 0 (0%) | - | 100% / 0% |
| ee-v5.7.3.zip!mods/EquivalentExchangeForge.zip | mod-with-patches | client | 118 | mod_EE | ModLoader, ModLoaderMP, Forge3, BuildCraft | 1 (1%) | - | 99% / 2% |
| gol_1-0-0_v1.zip | mod | client | 5 | mod_Gol | ModLoader | 0 (0%) | - | 100% / 0% |
| ic2-1.43-b1.0.1R1.zip | craftbukkit-build | craftbukkit | 210 | mod_IC2 | ModLoader, ModLoaderMP, Forge3, Bukkit/CraftBukkit, IC2 | 0 (0%) | - | - / - |
| idchecker-1.0.0.zip | mod-with-patches | client | 8 | mod_idchecker | ModLoader | 1 (12%) | - | 100% / 2% |
| industrialcraft-2-client_1.43.jar | mod | client | 237 | mod_IC2 | ModLoader, ModLoaderMP, Forge3, AudioMod, IC2 | 0 (0%) | - | 100% / 3% |
| industrialcraft-2-server_1.43.jar | mod | client | 210 | mod_IC2 | ModLoader, ModLoaderMP, Forge3, IC2 | 0 (0%) | - | 44% / 0% |
| minecraftforge-client-1.0.0.zip | api-distribution | client | 105 | - | ModLoader, ModLoaderMP, Forge3 | 62 (100%) | 43 | 100% / 4% |
| minecraftforge-server-1.0.0.zip | api-distribution | server | 81 | - | ModLoader, ModLoaderMP, Forge3 | 48 (100%) | 33 | 43% / 1% |
| mod_advancedmachines-client-3.1.1.zip | mod | client | 26 | mod_IC2AdvancedMachines | ModLoader, ModLoaderMP, Forge3, IC2 | 0 (0%) | - | 100% / 1% |
| mod_advancedmachines-server-3.1-bukkit-cb1597.zip | craftbukkit-build | craftbukkit | 20 | mod_IC2AdvancedMachines | ModLoader, ModLoaderMP, Forge3, IC2 | 0 (0%) | - | - / - |
| mod_advancedmachines-server-3.1.1.zip | mod | unknown | 20 | mod_IC2AdvancedMachines | ModLoader, ModLoaderMP, Forge3, IC2 | 0 (0%) | - | 39% / 0% |
| portalgun1.0.0v1.zip | mod | client | 42 | mod_PortalGun | ModLoader, ModLoaderMP, AudioMod | 0 (0%) | - | 100% / 2% |
