# Legacy 1.9.4 (Forge 12.17.x): status, translation and results

Minecraft 1.9.4 support, started on 2026-12-21 as the third step of the 1.8-1.10 pipeline the maintainer pulled forward (order 1.11.2, 1.10.2, 1.9.4, 1.8.9; see [Version Roadmap](Version-Roadmap.md)). Back to [Home](Home.md).
Design: the same as [Legacy 1.11.2](Legacy-1.11.2.md); the estimate is [Legacy 1.11.2 estimate](Legacy-1.11.2-Estimate.md).
Status: **alpha, on by default (`versions.minecraft194=false` turns it off)**. Offline link checks only; nothing on this page was played in a game client, and no server run
has been done yet (it waits for the 1.10.2 stage, see below).

## What it is

Not a new shim. A 1.9.4 jar is a **source version** (`LegacyVersion.V1_9_4`, `LegacyJar.sourceVersion`): it is translated and hosted as a 1.12.2 jar (`LegacyJar.version`
stays `V1_12_2`, same shim, same platform, `LegacyMods.family("1.9.4")` is 1.12.2), with the 1.9.4 names, signatures and calls rewritten first. 1.9 and 1.9.2 jars are the
same layer (the code shape is the same; the layer is named after 1.9.4).

Recognition (`Mc194Jars`): the folder `mods/1.9.4/` (it beats a declared newer version: many 1.9.4 builds also list 1.10.2), or a declared version
(`mcmod.info` `mcversion`, `@Mod(acceptedMinecraftVersions)`) that names 1.9 and nothing newer. A jar that names 1.10 or later is left to the newer version's
recogniser (1.10.2: the 1.10.2 layer, 1.11: `Mc1112Jars`; the newest declared version wins, it needs the fewest stages). There is deliberately no class
evidence: 1.9, 1.10 and 1.11 jars share almost all of their code shape, a heuristic would claim the wrong ones. A jar that declares nothing and lies in no version folder is
told by the SRG ids of the game members it uses (`SrgIdVersion1122`): it is 1.9.4 when it uses one that 1.9.4's name table has and those of 1.10.2, 1.11.2 and 1.12.2 lack,
and none that only later tables have.

## The stage chain

A 1.9.4 jar passes the stages 1.9.4 -> 1.10.2 -> 1.11.2 -> 1.12.2:

| Stage | Where | Owner |
|---|---|---|
| 1.9.4 -> 1.10.2 | `forward/1.9.4/` tables, `transform/Forward194`, runtime `v1_9_4/bridge/Redirects194` | this layer |
| 1.10.2 -> 1.11.2 | `forward/1.10.2/` tables and the 1.10.2 passes (`ItemStack` null as empty, ...) | the 1.10.2 layer (a separate branch; **until it is merged, a 1.9.4 jar runs without it**) |
| 1.11.2 -> 1.12.2 | `forward/1.11.2/`, `Forward1112`, `Redirects1112` | [Legacy 1.11.2](Legacy-1.11.2.md) |

`LegacyVersion.forwardTableIds()` lists the table folders oldest stage last (`1.11.2`, `1.9-1.10`, `1.10.2`, `1.9.4`; a missing folder is skipped, so the chain works before the
1.10.2 tables exist). `McpMappings.forVersion(V1_9_4)` chains `mcp_stable:26-1.9.4` (`mcp_1_9_4` in `gradle.properties`, extracted at build time, never committed) under
the 1.10.2, 1.11.2 and 1.12.2 names: SRG ids are shared, the 1.12.2 name wins, the ids only 1.9.4 has keep their 1.9.4 name.

## What the 1.9.4 stage translates

Almost nothing differs between 1.9.4 and 1.10.2 (MCP 26 to 29 renamed a handful of members), so nearly every row is a delta of 1.9 and 1.10 jars together and lives in
`forward/1.9-1.10/` (read by both layers); `forward/1.9.4/` holds the 1.9.4-only rows (none were needed so far). Found from the unresolved/stubbed lists of the corpus probe (the
probe's `stubbed` list is the source of truth: members the shim lacks that the layer filled with an empty stub):

| Row | What it does |
|---|---|
| `call-redirects`: `GameRegistry.registerBlock` (3 forms), `registerItem`, `findItem`, `findBlock` | 1.11 removed them. The block and its `ItemBlock` (also a given item class and constructor arguments) are registered under the active mod's id, then the entry goes into the registry like `Redirects1112.register`. |
| `EntityRegistry.registerModEntity` without a registry name (7 and 9 arguments) | the registry name is `<active mod>:<name lower-cased>`. |
| `EntityList.NAME_TO_CLASS`, `CLASS_TO_NAME`, `getEntityStringFromClass`, `createEntityByName`, `getEntityNameList`; `MobSpawnerBaseLogic.setEntityName` | the string-named entity registry: live views of the 1.12 entity registry, with the 1.9/1.10 vanilla names (`PigZombie`, `LavaSlime`, ...) mapped to their 1.11 paths. |
| `EntityPlayer.addChatComponentMessage(component)` | the action bar message: `sendStatusMessage(component, true)`. |
| `MinecraftServer.getServer()` | a static in 1.9 to 1.11. |
| `ShapelessOreRecipe.getInput()` (ArrayList), `ItemStack.copyItemStack`, `ForgeHooks.defaultRecipeGetRemainingItems`, `CraftingManager.getRemainingItems`, `IRecipe.getRemainingItems` calls | the pre-1.11 array/null shapes (an empty slot is null). A mod's own `getRemainingItems` override that answers an array is not bridged (the return type differs): the default remaining items apply. |
| `bridge-methods`: `Entity.moveEntity(x, y, z)`, `EntityLivingBase.moveEntityWithHeading(strafe, forward)`, `World.notifyNeighborsOfStateChange(pos, block)`, `ItemStack.attemptDamageItem(amount, random)`, `Item.getHarvestLevel(stack, toolClass)`, `World.getCollisionBoxes(box)` | overrides get the 1.12 signature as a bridge (the extra 1.12 parameters are null or false), calls of the old form are rewritten to the new one. |

From the 1.10.2 and 1.11.2 stages (not this layer's): `ItemStack` null as empty, `loadItemStackFromNBT`, the stack parameters of `onItemUse`/`onItemRightClick`/`onBlockActivated`, `getSubItems` with a list,
`canBlockBePlaced`, `onPickupFromSlot`, `addCollisionBoxToList`, registration (`GameRegistry.register`), recipes in code. `Forward1112` (the `IRecipe` bridges) and the 1.11.2 tables apply to
1.9.4 jars through the chain.

## Results (offline probe, 2026-12-21)

200 jars: the 200 most downloaded 1.9.4 Forge projects on Modrinth plus dependencies (`tools/compat/fetch_probe_mods.py 1.9.4`; it also pulls mods that merely list 1.9.4, so 36 are not legacy jars), `probe.py <dir>/1.9.4 --mc 1.9.4 --dry-run`.
Before the 1.9-1.10 rows: 150 link, 4 unresolved, 2 missing a dependency, 5 engine, 36 not legacy; 514 distinct stubbed members (958 jar uses). After: 151 link, 3 unresolved, 476 distinct (782 uses).

- Unresolved: Lycanites Mobs (`WalkNodeProcessor.getPathNodeType` was static in 1.9), ForgeACT (gson 2.2's `LinkedTreeMap(Comparator)`), ReplayMod (Mixin launcher internals), Actually Additions (a GUI subclass verify error).
- The biggest remaining stubbed members are the ones of the 1.10.2 and 1.11.2 stages (above) and: the old fluid API (`IFluidHandler`/`FluidContainerRegistry` with `EnumFacing`, 7 jars; synthesized
  empty), `BlockDispenser.getFacing(int)`/`IBlockSource.getBlockMetadata()` (8), `Block.neighborChanged(state, world, pos, block)` (5), `EntityZombie`/`EntitySkeleton` type ids (1.10 had `SkeletonType`), `ShapedRecipes(int, int, ItemStack[], ItemStack)`,
  `EntityEggInfo(String, int, int)`.
- Second probe round (old fluid API, `VillagerRegistry`, `ShapedRecipes`/`EntityEggInfo` constructors, dispenser and piston statics, `customCraftingMaterial`, `GameType` move): 391 distinct stubbed members (489 jar uses), still 151 jars link.
  What is left are single-jar members (`EntitySkeleton`/`EntityZombie` type ids, `FMLMissingMappingsEvent`, JEI `IGuiItemStackGroup.set`, banner patterns, client constructors) and a mod's own array-returning `IRecipe.getRemainingItems`.

### Server run (headless, suite `mc194`, 2026-12-21)

11 jars (CodeChickenLib/Core, BiomesOPlenty, Bookshelf, EnderStorage, CraftableCreatures, ChocoCraftPlus, EnderUtilities, RebornCore, TechReborn, SolarFluxReborn): 302 blocks, 1111 items, 19 entities,
block self test 604 placed / 560 stayed / 0 with problems, item placement 518 of 519 (the failing one is Biomes O' Plenty's eyebulb, a plant that needs soil), no crash report, no verify error.
First run: Craftable Creatures failed in init (`VillagerRegistry.getRegistry()` was missing); the same pass showed `VillagerRegistry.register` (ChocoCraft's profession) as an empty stub. Both exist now, and the old side-aware
`IFluidHandler`, `IFluidContainerItem` and `FluidContainerRegistry` too (a tile entity that implements the old handler answers the fluid capability through `OldFluidHandlers1122`). After that no mod fails.
Not tested in a game client.

### Second server set (suite `mc194b`, 2026-12-21)

26 more jars (ActuallyAdditions, BloodMagic, Guide-API, Quark, DragonMounts, EnchantingPlus, ExtremeReactors, zerocore, refinedstorage, RFTools + RFTools Dimensions + McJtyLib,
StorageDrawers, Teletubbies, weaponmod, Reforged, immcraft, Translocators, ChickenChunks, notenoughwands, VillageNames, ToughAsNails, ...): 0 mods failed,
490 blocks, 1570 items, 45 entities, 711 of 714 items placed. Not tried in a game client. Defects this set found and the generic fixes: old `SoundEvent.registerSound(String)` (by reflection),
`PersistentRegistryManager.createRegistry` (the registry is also an `IForgeRegistry`), `IMCMessage.getFunctionValue` with Guava `Optional`/`Function` (call redirect), `ShapelessRecipes.recipeItems`
as `List<ItemStack>` (member forward), bone meal during chunk generation (grows through the generation region), a reflective `Loader.MC_VERSION` read answers the calling mod's own version,
array-returning `IRecipe.getRemainingItems` overrides (return conversion). CodeChickenCore logs "Failed to inject MCPDeobfuscation Transformer": harmless (the layer runs no LaunchClassLoader transformers; that one only patches vanilla classes in a dev environment).

## Testing

Jars in `run-subtest/mods/1.9.4/` (test jars: `test-mods-194/1.9.4/`, gitignored; `python tools/compat/fetch_probe_mods.py 1.9.4 test-mods-194/1.9.4`), suite
`tools/dev/verify.sh mc194`, offline probe `python tools/compat/probe.py test-mods-194/1.9.4 --mc 1.9.4 --dry-run` (keep the jars in a folder named `1.9.4`, or the probe
only takes the ones that declare 1.9). The weekly `probe.yml` run includes 1.9.4 with the other alpha versions.

## Coremods of source versions (issue 704)

Since 2026-12-22 a coremod that names its targets by SRG id is told `true` and its hooks are looked up in 1.12.2's classes ([Coremods](Coremods.md), "Coremods of 1.8.9 to 1.11.2 jars"); the rest of this section is about the others.

A coremod of a source version hosted as 1.12.2 (1.8.9 to 1.11.2) is told `runtimeDeobfuscationEnabled = false` (`LegacyCoreModTransformers.obfuscatedNames`), so it writes MCP names. Before, it wrote its own version's notch names (Render Player API 1.9.4: `buh.a(Lbtv;)Z`, RenderPlayer.addLayer) and the loader read them with the 1.12.2 notch table (`buh` is ParticleTotem there): the generated `RenderPlayer.realAddLayer` failed verification when the world loaded. Server run `rpapi194` (Render Player API Core + MrCrayfish Skateboarding): 0 failed mods, no ParticleTotem synthesized any more. Not tried in a client. Limits: the scan of the vanilla classes shows the 1.12.2 classes in SRG names, so hooks such as Render Player API's own hook places into the renderer are not matched or replayed for these versions (only its added methods, which the shim class gets); a coremod that hardcodes notch names regardless of the flag is still not translated.
