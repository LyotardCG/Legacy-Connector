# Worker nmalis2, 2026-12-23: enum constants with a repeated name (DivineRPG 1.7.10)

Branch `b21-nmalis2`, from batch 21 `f3782a540c`. Coding only: the changed files compiled with plain javac and 36 unit tests
(8 classes on enums, materials and recipe books) pass with plain java; no Gradle, full test run, server or client.

## Cause

First run of the suite `owed-void-generators`: DivineRPG 1.4.2.3 dies in preInit, "Repair material has already been set". Its `Util` calls
`EnumHelper.addEnum(ToolMaterial.class, "", Object...)` for every material, so all are named "". `LegacyEnums.add` answered an existing constant of
the same name (since 44ac84df27, no reason recorded), so the second material was the first one and its repair item was set twice.

What Forge did (read, not remembered):

| Forge | source read | a name that is there already |
|---|---|---|
| 1.4.7, 1.5.2, 1.6.4 | src zips, `EnumHelper.addEnum` | a new constant at the end |
| 1.7.10 (10.13.4.1614) | userdev source | a new constant at the end |
| 1.12.2 (14.23.5.2860) | universal jar, bytecode | a new constant at the end |
| 1.20.1 (47.4.13) | fmlloader, `RuntimeEnumExtender` | the existing constant, any case (`equalsIgnoreCase` loop in every `create`) |

1.8.9 to 1.11.2 and 1.13.2 to 1.19.2 were not read; they get the behaviour of the version they are hosted as.

## Changes

- `LegacyEnums.add`, `addClassConstant`, `addPseudo`: a new constant per call, own ordinal. Every helper of `EnumHelper`/`EnumHelperClient` (1.7.10,
  1.12.2 and the 1.6.4 and older forwards) goes through them. `valueOf` of the class-backed 1.12.2 tiers answers the last constant of a name, as Java's does.
- `LegacyEnums.create`: the in-place versions' form, which looks first and now ignores case (`ExtensibleEnums1201`, recipe book types and categories, pool
  projections, `LegacyEnchantmentCategory`). Callers that ask by name (`EnumPlantType.getPlantType`, `RuntimeApis1122`) look themselves.
- `CrossMaterials`: two constants of one version with one name, or a blank one, each get their own counterpart in the other version.
- The layer's own switches on extendable enums (`EnumAction`, `EnumRarity`, plant type, creature type, entity size, game type, sleep status, enchantment
  rarity, spawn placement) no longer index a switch map with a constant added after it was made.
- 1.7.10: a rarity a mod added counted as common whatever its colour (the lookup used the colour's control code, not its name).
- 1.7.10 `BiomeDictionary.Type.getType` answered null for an unknown name; Forge makes the type. The per-biome sets were EnumSets, which cannot be read
  once they hold a constant added later; they are sorted sets now.

Known limit: a rarity, mob category, raider type, arm pose, grass modifier or display context the in-place lanes declare to NeoForge's extender (`EnumBind`)
takes the arguments of the last `create` with that name; Forge kept the first.

## DivineRPG after this failure (class reading only)

- 1.7.10: read the preInit order, the materials, base blocks and items, armour, tabs, biomes, dimensions, entity registration, ore dictionary, achievements,
  recipe helpers and the start of spawning. Checked against the shim: `new ItemStack((Item) null, 1)` for a repair item, `EntityList` field names, null
  top block of a biome, `getRecipeList()` cast to `ArrayList`, reflection names `isJumping`/`walkSpeed`. No second failure found. Not read: the world
  generator, dimension generators, entities, most special items.
- 1.4.7 (1.3.0.4): preInit, postInit and the call list of init (the decompiler gave only bytecode for init). No failure found. Five swords are named
  "frossivence", so until now all five had the first one's stats, without an error.

## Local jars with repeated or empty names

Bytecode scan of 4090 jars under `test-mods-*` (literal names passed straight to a helper; names built at run time or passed through a wrapper are missed).

- Empty: DivineRPG 1.4.2.3 (1.7.10), ModularArmour 1.0.18 (1.7.10, once), LucraftCore 2.4.17 (1.12.2, once; perhaps a built name).
- Repeated in one jar: Avaritia 1.11/1.13 and 3.3.0 `INFINITY_PICKAXE`, HBM NTM `HBM_TRENCH`, Thaumic Tinkerer `ComputerCraft`, DartCraft `FORCE` x7, ObsidianIngots
  1.2.5 (8 names), DivineRPG 1.3.0.4 `frossivence` x5, Pixelmon `ELEMENTSTONE` x5, Betweenlands `bone`, Future MC `weapons`, UsefulStuffs. Some may be
  alternative branches of which one runs. HeatAndClimate's `dcs_` is a prefix of built names.
- One name in two mods (they shared one constant until now): 1.7.10 Mekanism Tools and CustomNPC+ `BRONZE`, Biomes O' Plenty and AoA `AMETHYST`, ProjectRed and AoA
  `SAPPHIRE`, FiskHeroes and Legends `EQUIPPED_OFFHAND`; 1.12.2 Pixelmon, ProjectRed and Tech Reborn `RUBY`/`SAPPHIRE`, TerraFirmaCraft and Tinkers' Complement
  `steel`, Betweenlands and Inspirations `bone`, Cyclic, Kathairis and Plants `crystal`; 1.6.4 ProjectRed and TragicMC `RUBY`/`SAPPHIRE`.

## Server checks owed

The 1.7.10 mod: `divinerpg-1710` of `worker-n307-2026-12-21n.md` (suite `owed-void-generators`), to be run again. The 1.4.7 one has no check yet:

```checks
check: divinerpg-147
jar: 1.4.7 DivineRPG-1.3.0.4.jar
search: test-mods-audit/1.4.7
expect: mods_failed == 0
```
