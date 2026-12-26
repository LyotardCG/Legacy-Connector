# 1.20.1: migration targets of the All the Mods 9 pack, by exact version

Back to [Legacy-1.20.1-ATM9-Run](Legacy-1.20.1-ATM9-Run.md). Recorded on 2026-12-25 from the 406 Forge 1.20.1 jars of the pack's upgraded test set (helper mods such as JEI, Jade and the performance mods are
already NeoForge 1.21.1 builds there and are not counted). This page says what has to be tested, not what works.

A **target** is a mod whose authors publish no NeoForge 1.21.1 build. Both sites were asked: Modrinth by the jar's hash or mod id (answers from 2026-11-23 to 2026-12-12), CurseForge by its file listing on
2026-12-25, where a project only counted when it lists the pack's exact jar. File hashes are in [`atm9-targets.tsv`](../data/atm9-targets.tsv).

| | Jars |
|---|---|
| Targets, no official 1.21.1 build | 35 |
| Official NeoForge 1.21.1 build exists | 359 |
| Not settled (no matching project page found) | 12 |

## Targets

| Mod id | Version | Jar | Needs (as its own mods.toml says) |
|---|---|---|---|
| `advgenerators` | 1.6.0.6 | `advgenerators-1.6.0.6-mc1.20.1.jar` | `bdlib` |
| `bdlib` | 1.27.0.8 | `bdlib-1.27.0.8-mc1.20.1.jar` |  |
| `bloodmagic` | 3.3.3-45 | `bloodmagic-1.20.1-3.3.3-45.jar` | `patchouli` |
| `blue_skies` | 1.3.31 | `blue_skies-1.20.1-1.3.31.jar` | `structure_gel` |
| `botania` | 1.20.1-450-FORGE | `Botania-1.20.1-450-FORGE.jar` | `patchouli`, `curios` |
| `botarium` | 2.3.4 | `botarium-forge-1.20.1-2.3.4.jar` |  |
| `cfm` | 7.0.0-pre36 | `cfm-forge-1.20.1-7.0.0-pre36.jar` |  |
| `cofh_core` | 11.0.2 | `cofh_core-1.20.1-11.0.2.56.jar` |  |
| `constructionwand` | 1.20.1-2.11 | `constructionwand-1.20.1-2.11.jar` |  |
| `delightful` | 3.7.6 | `Delightful-1.20.1-3.7.6.jar` | `farmersdelight` |
| `ensorcellation` | 5.0.2 | `ensorcellation-1.20.1-5.0.2.24.jar` | `cofh_core` |
| `exchangers` | 1.20.1-3.5.1 | `Exchangers-1.20.1-3.5.1.jar` | `gunpowderlib` |
| `gunpowderlib` | 1.20.2-2.2.2 | `GunpowderLib-1.20.2-2.2.2.jar` |  |
| `hyperbox` | 4.0.2.0 | `hyperbox-1.20.1-4.0.2.0.jar` | `infiniverse` |
| `itemfilters` | 2001.1.0-build.59 | `item-filters-forge-2001.1.0-build.59.jar` | `architectury` |
| `lost_aether_content` | 1.2.3 | `lost_aether_content-1.20.1-1.2.3.jar` | `aether`, `structure_gel` |
| `despawntimers` | 3.0.1 | `MobDespawnTimers-1.20.1-3.0.1.jar` |  |
| `mythicbotany` | 1.20.1-4.0.4 | `MythicBotany-1.20.1-4.0.4.jar` | `libx`, `botania`, `patchouli`, `curios` |
| `nethersdelight` | 1.20.1-4.0 | `nethersdelight-1.20.1-4.0.jar` | `farmersdelight` |
| `noflyzone` | 1.20.1-1.1.0 | `noflyzone-1.20.1-1.1.0.jar` |  |
| `rebornstorage` | 5.0.7 | `rebornstorage-1.20.1-5.0.7.jar` | `refinedstorage` |
| `redstone_arsenal` | 8.0.1 | `redstone_arsenal-1.20.1-8.0.1.24.jar` | `cofh_core` |
| `refinedpolymorph` | 0.1.1-1.20.1 | `refinedpolymorph-0.1.1-1.20.1.jar` | `refinedstorage`, `polymorph` |
| `refinedstorageaddons` | 0.10.0 | `refinedstorageaddons-0.10.0.jar` | `refinedstorage` |
| `railways` | 1.6.13-alpha+forge-mc1.20.1 | `Steam_Rails-1.6.13-alpha+forge-mc1.20.1.jar` | `create` |
| `structure_gel` | 2.16.2 | `structure_gel-1.20.1-2.16.2.jar` |  |
| `tconstruct` | 3.10.2.92 | `TConstruct-1.20.1-3.10.2.92.jar` | `mantle` |
| `thermal_cultivation` | 11.0.1 | `thermal_cultivation-1.20.1-11.0.1.24.jar` | `cofh_core`, `thermal` |
| `thermal_dynamics` | 11.0.1 | `thermal_dynamics-1.20.1-11.0.1.23.jar` | `cofh_core`, `thermal` |
| `thermal_expansion` | 11.0.1 | `thermal_expansion-1.20.1-11.0.1.29.jar` | `cofh_core`, `thermal` |
| `thermal_foundation` | 11.0.6 | `thermal_foundation-1.20.1-11.0.6.70.jar` | `cofh_core`, `thermal` |
| `thermal_innovation` | 11.0.1 | `thermal_innovation-1.20.1-11.0.1.23.jar` | `cofh_core`, `thermal` |
| `thermal_integration` | 11.0.1 | `thermal_integration-1.20.1-11.0.1.27.jar` | `cofh_core`, `thermal` |
| `thermal_locomotion` | 11.0.1 | `thermal_locomotion-1.20.1-11.0.1.19.jar` | `cofh_core`, `thermal` |
| `thermal_extra` | 3.2.7-1.20.1 | `ThermalExtra-3.2.7-1.20.1.jar` |  |

Asked on Modrinth only, no CurseForge page found: `hyperbox-1.20.1-4.0.2.0.jar`.

## What they need

Mods the targets require (directly or through each other) that are not targets themselves. The pack's own 1.20.1 jars are what the recorded set uses. For a **library** row the layer uses the native build instead when that is installed (`libraries.tsv`).

| Mod id | Pack's jar | | Native build seen | Needed by |
|---|---|---|---|---|
| `aether` | `aether-1.20.1-1.5.2-neoforge.jar` |  | Modrinth `aether` 1.21.1-1.5.10-neoforge | `lost_aether_content` |
| `architectury` | `architectury-9.2.14-forge.jar` | **library** | Modrinth `architectury-api` 13.0.12+neoforge | `itemfilters` |
| `create` | `create-1.20.1-6.0.6.jar` | **library** | Modrinth `create` 6.0.10+mc1.21.1 | `railways` |
| `curios` | `curios-forge-5.14.1+1.20.1.jar` | **library** | Modrinth `curios` 9.6.0+1.21.1 | `botania`, `mythicbotany` |
| `farmersdelight` | `FarmersDelight-1.20.1-1.2.9.jar` | **library** | Modrinth `farmers-delight` 1.21.1-1.3.4 | `delightful`, `nethersdelight` |
| `libx` | `LibX-1.20.1-5.0.14.jar` |  | Modrinth `libx` 1.21.1-6.0.15 | `mythicbotany` |
| `mantle` | `Mantle-1.20.1-1.11.79.jar` | **library** | Modrinth `mantle` 1.12.35 | `tconstruct` |
| `patchouli` | `Patchouli-1.20.1-84.1-FORGE.jar` | **library** | Modrinth `patchouli` 1.21.1-93-neoforge | `bloodmagic`, `botania`, `mythicbotany` |
| `polymorph` | `polymorph-forge-0.49.10+1.20.1.jar` |  | Modrinth `polymorph` 1.2.0+1.21.1 | `refinedpolymorph` |
| `refinedstorage` | `refinedstorage-1.12.4.jar` |  | CurseForge `refined-storage`: `refinedstorage-neoforge-2.0.11.jar` | `rebornstorage`, `refinedpolymorph`, `refinedstorageaddons` |

Required but not a jar of its own in the pack (it comes inside the jar of one of these mods): `flywheel` (needed by `create`), `infiniverse` (needed by `hyperbox`), `ponder` (needed by `create`), `thermal` (needed by `thermal_cultivation`, `thermal_dynamics`, `thermal_expansion`, `thermal_foundation`, `thermal_innovation`, `thermal_integration`, `thermal_locomotion`).

## Not settled

Modrinth has no build and no CurseForge page listing the exact jar was found. Look these up by hand before counting them either way.

| Mod id | Version | Jar |
|---|---|---|
| `allthecompressed` | 3.0.2 | `allthecompressed-1.20.1-3.0.2.jar` |
| `alltheores` | 2.2.4 | `alltheores-1.20.1-47.1.3-2.2.4.jar` |
| `blockui` | 1.20.1-1.0.194 | `blockui-1.20.1-1.0.194.jar` |
| `connectivity` | 1.20.1-7.2 | `connectivity-1.20.1-7.2.jar` |
| `farsight_view` | 1.20.1-4.5 | `farsight-1.20.1-4.5.jar` |
| `ftblibrary` | 2001.2.10 | `ftb-library-forge-2001.2.10.jar` |
| `lionfishapi` | 2.4-Fix | `lionfishapi-2.4-Fix.jar` |
| `logprot` | 1.4 | `logprot-1.20.1-3.5.jar` |
| `maidensmerrymaking` | 1.0.0 | `maidensmerrymaking-1-20.1-7.jar` |
| `oculus` | 1.8.0.1 | `mekalus-mc1.20.1-1.8.0.1.jar` |
| `sophisticatedcore` | 1.2.105.1230 | `sophisticatedcore-1.20.1-1.2.105.1230.jar` |
| `sparsestructuresreforged` | 1.20.1-1.0.0 | `sparsestructuresreforged-1.20.1-1.0.0.jar` |

## Evidence

Client scenario of the set: `targets1201` (all jars above in one world, one block of each family, a screen, a resource reload). It has not run yet. A result belongs here with its commit, date and tier (offline, server, client, gameplay).
