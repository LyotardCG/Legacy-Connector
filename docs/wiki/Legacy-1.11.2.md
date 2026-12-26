# Legacy 1.11.2 (Forge 13.20.x): status, translation and results

Minecraft 1.11.2 support, pulled forward by the maintainer on 2026-12-13 as the first step back towards 1.8.9 (order 1.11.2, 1.10.2, 1.9.4, 1.8.9). Back to [Home](Home.md).
Design and measurements before the work: [Legacy 1.11.2 estimate](Legacy-1.11.2-Estimate.md).
Status: **alpha, on by default (`versions.minecraft1112=false` turns it off)**. Offline link checks and headless server runs only; nothing on this page was played in a game client.

## What it is

Not a new shim. A 1.11.2 jar is a **source version** (`LegacyVersion.V1_11_2`, `LegacyJar.sourceVersion`): it is translated and hosted as a 1.12.2 jar (`LegacyJar.version`
stays `V1_12_2`, same shim, same platform), with the 1.11.2 names, signatures and calls rewritten first. Recognition (`Mc1112Jars`): the folder `mods/1.11.2/`, a declared
version (`mcmod.info` `mcversion`, `@Mod(acceptedMinecraftVersions)`), or class evidence when nothing is declared.

## What the forward layer translates

| Table / class | What it does |
|---|---|
| `McpMappings.forVersion(V1_11_2)` | chains `mcp_stable:32-1.11` under the 1.12.2 names (SRG ids are shared; extracted at build time, never committed). Fields 1.12 renamed (`EntityDragonPart.entityDragonObj` -> `MultiPartEntityPart.parent`) follow through their SRG id. |
| `forward/1.11.2/class-renames.tsv` | classes 1.12 moved or renamed (`IForgeRegistryEntry`, `VertexBuffer` -> `BufferBuilder`, `ChunkProviderSettings`, `EntityDragonPart` -> `MultiPartEntityPart`, ...). |
| `forward/1.11.2/bridge-methods.tsv` | methods whose signature changed. A mod's old-signature override gets a bridge with the 1.12 signature (`getSubItems`, `getSubBlocks`, `addInformation`, `getDrops`, `createIcon`, `GuiButton.drawButton`, `Entity.getBrightness`, `moveRelative`); calls of the old form on shim types are rewritten to the new one (the boolean "advanced tooltips" flag becomes an `ITooltipFlag`, a dropped parameter such as the partial ticks of `getBrightness` is left out, a new one gets its default). |
| `forward/1.11.2/call-redirects.tsv` | calls 1.12 removed: `GameRegistry.register`, recipes registered in code, `CraftingManager.getInstance().addRecipe`, super calls of the overridden 1.11 hooks. Runtime: `v1_11_2/bridge/Redirects1112`. |
| `forward/1.11.2/member-manual.tsv` | field reads 1.12 retyped: `ShapedRecipes.recipeItems` as `ItemStack[]` (a shim view, first matching stack per slot), `Items.ENCHANTED_BOOK` typed `ItemEnchantedBook` (the shim's constant is one; read through `v1_11_2/bridge/Items1112`). |
| `transform/Forward1112` | a recipe class with `getRecipeSize()` and no `canFit` gets `canFit(w, h)`; a recipe class that implements `IRecipe` itself gets the registry-entry members 1.12's `IRecipe` inherits (`get/setRegistryName`, `getRegistryType`, over a field of its own). |
| 1.12.2 shim, 1.11 members | members 1.12 removed live on the shim (as 1.7.2's do on the 1.7.10 shim): `EnumDyeColor.getMapColor`, `ItemTool.getToolMaterial`, `IRecipe.getRecipeSize` (default), `ShapedOreRecipe.getInput()` (`Object[]`: stack, ore stacks or null), `ShapelessOreRecipe.getInput()`, the 3-argument `ForgeEventFactory.onPlayerBlockPlace` (main hand), `AttachCapabilitiesEvent.Entity/Item/TileEntity/World` (the layer posts these, so listeners of the generic event and of the 1.11 subclasses both see it). |

### Achievements

1.12 replaced achievements with advancements. The 1.11.2 achievement API (`Achievement`, `AchievementList` with its UPPER_CASE vanilla tree, `IStatStringFormat`,
Forge's `AchievementPage`) lives on the 1.12.2 shim, and the mods' achievements become generated advancements exactly as 1.7.10's do
(`v1_7_10/bridge/Achievements1710`, shared generator):
one tab per achievement page, parent chains kept, the advancement awarded when the mod's code calls `EntityPlayer.addStat(achievement)` (`v1_11_2/bridge/Achievements1112`),
the game's toast and chat line in place of the old banner. `StatisticsManager(Server).hasAchievementUnlocked` / `canUnlockAchievement` read the player's record; a vanilla
achievement counts as earned when its modern advancement is (a mod achievement below "Getting Wood" can be earned). Forge's `AchievementEvent` is posted before a mod's
achievement is given (cancelling withholds it) and when the game's own step is done (it cannot be withheld). Not translated: the old achievement screen
(`GuiAchievements`: the advancements screen shows them) and on a client `hasAchievementUnlocked` answers false (the record is on the server).
Statistic progress (`StatisticsManager.getProgress`/`setProgress`, `StatBase.setSerializableClazz`, `IJsonSerializable`, `JsonSerializableSet`) is kept
per player as 1.11.2 kept it: one value object the mod changes in place, saved as JSON in the player's persisted data when the player is saved
(`v1_11_2/bridge/StatProgress1112`), so Biomes O' Plenty's "explore all biomes" achievement counts the biomes visited across restarts and deaths.
`Biome.EXPLORATION_BIOMES_LIST` holds the 36 biomes of 1.11.2's Adventuring Time (read from 1.11.2's `Biome` class; the 1.12.2 adventuring_time
advancement lists the same ones).

## Results (offline probe, 2026-12-18)

61 jars (most downloaded 1.11.2 Forge projects on Modrinth plus their dependencies), `tools/compat/probe.py <dir> --mc 1.11.2 --dry-run`, before the fixes of 2026-12-18:
46 link, 3 unresolved, 4 missing a dependency, 4 obsolete (engine mods), 4 not legacy.

- Unresolved: CodeChickenLib 1.11.2 (netty 4.0's `ByteBuf.forEachByte(ByteBufProcessor)`; since 2026-12-18 `JavaCompatRedirects` passes the processor to
  netty 4.1's `ByteProcessor` overload, for every version), Draconic Evolution
  (Brandon's Core built against another CoFH energy API), ReplayMod (a mixin into `Minecraft`).
- The fixes of 2026-12-18 (achievements, old-signature calls, the 1.11 members above, `EntityDragonPart`) address the stubs found in 3 to 14 jars each.
- Since fixed as well: `ShapedRecipes.recipeItems` read as `ItemStack[]` (9 jars), `Items.ENCHANTED_BOOK` typed `ItemEnchantedBook` (7).
- Since fixed as well (2026-12-18, second round): CoFH's RF API as 1.9-1.11 mods shade it (`cofh.api.energy` with `EnumFacing` sides, e.g. in
  Brandon's Core) is on the 1.12.2 shim, each type extending its Redstone Flux counterpart, so those tiles and items are NeoForge energy through
  the same adapter (it was synthesized before: `IEnergyTransport$InterfaceType` was no enum, and Draconic Evolution did not link);
  `GameData.getItemRegistry()`/`getBlockRegistry()` (a read view, `FMLControlledNamespacedRegistry`, 4 jars); the group-less
  `ShapedOreRecipe`/`ShapelessOreRecipe` constructors (19 jars; they were adapted with a null group before, same result) and
  `ShapelessRecipes(ItemStack, List<ItemStack>)`.
- Tile entity renderers: a 1.11 renderer overrides `renderTileEntityAt(te, x, y, z, partialTicks, destroyStage)` (and `renderTileEntityFast` without
  the alpha); 1.12 renamed it `render` and added an alpha, so before 2026-12-18 the 1.12.2 shim never called them and those tiles drew nothing. Now a
  bridge `render(..., alpha)` calls the mod's method (the alpha is dropped, 1.11 had none); calls of the old form pass alpha 1 as 1.12's dispatcher
  does, and super calls reach 1.11's empty base method. Also `RenderLiving.setLightmap(entity, partialTicks)` (1.12 dropped the unused partial ticks),
  `NetHandlerPlayServer.disconnect(String)`, `BlockEvent.PlaceEvent.getItemInHand()`, `ClientRegistry.registerTileEntity(class, id, renderer)` and
  `GameRegistry.registerTileEntityWithAlternatives` (only the id is registered: the alternative ids only loaded worlds of older mod versions).
- Since fixed as well (2026-12-21, the stubs of the most used mods): the 1.11 forms of `ItemDye.applyBonemeal`, `ForgeEventFactory.onApplyBonemeal`
  and `BonemealEvent` (no hand, 1.12 added it), `FluidUtil.interactWithFluidHandler(stack, handler, player)` (fill the held container, else empty it,
  the result stowed in the player's inventory), `PlayerList.addOp`/`removeOp`, `SoundEvent.registerSound(String)` (registered in the sound registry, as
  Forge 1.11 backed that registry), `ModelDynBucket.LOCATION`, `EntityAnimal.getPlayerInLove()` (1.12 `getLoveCause`), the statistic progress above;
  bridge rows for `EntityLivingBase.moveEntityWithHeading(strafe, forward)` (1.12 `travel(strafe, vertical, forward)`), `GuiListExtended$IGuiListEntry`'s
  `drawEntry` (1.12 added the partial ticks) and `setSelected` (1.12 `updatePosition`); class renames `BossInfoLerping` -> `BossInfoClient` and
  `tileentity.RenderItemFrame` -> `entity.RenderItemFrame`; JEI 4.0-4.2 names on the JEI 4 API (`registerNbtInterpreter`, the `Class` form of
  `IModIngredientRegistration.register`, `ICraftingGridHelper.setInputStacks`/`setOutput`). The stubs of the 1.11.2 set went from 137 to 104 (Biomes
  O' Plenty, Blood Magic, Botania, Mekanism, Mystical Agriculture, Quark, Ice and Fire). Left on purpose: Ice and Fire 1.2.1's dragon dens
  (`MapGenDragonDens`) call `MathHelper.floor_double`, `World.getBiomeGenForCoords` and `MapGenBase.worldObj` by their 1.10 MCP names, so they fail
  on real Forge 1.11.2 too; Botania's `GuiAchievements` button (no achievement screen); Mekanism's OBJ model calls with Guava's `Optional` (1.12 Forge
  switched to `java.util.Optional`), still open. Not tested in a game client.
- With the missing dependencies fetched (AutoRegLib, LLibrary, Tesla Core Lib): 54 of 61 link. Left: ReplayMod (Mixin launcher internals,
  `GlobalProperties`, `MixinPlatformManager.addContainer`), Clumps (needs a 1.11 library build not in the set).

## Results (server self test, 2026-12-18)

Suite `mc1112` (Biomes O' Plenty, Botania, Bookshelf, Mekanism + Generators, Refined Storage, Tough As Nails, ...; `tools/dev/verify.sh mc1112`): every mod
loads, 449 blocks and 1544 items registered, 962 of 962 item blocks placed, 8 of 8 self-tested entities pass. Before the `Forward1112` registry-entry
members, Biomes O' Plenty and Botania failed in preInit (`AbstractMethodError: getRegistryName` of their own `IRecipe` classes). Since 2026-12-18 the
suite also holds Brandon's Core (its shaded CoFH RF API) and has a baseline. Not run in a game client.

## Testing

Jars in `run-subtest/mods/1.11.2/` (test jars: `test-mods-1112/`, gitignored), suite `tools/dev/verify.sh mc1112`, offline probe `tools/compat/probe.py <dir> --mc 1.11.2`.

## What 1.10.2 adds on top

See the closing section of the [estimate](Legacy-1.11.2-Estimate.md): `ItemStack` null-as-empty, `stackSize` as a field, the stack parameters of `onItemUse` /
`onItemRightClick`, and `NonNullList` as a plain `List`.
