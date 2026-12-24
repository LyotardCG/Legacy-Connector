# Estimate and design: legacy 1.8.9 Forge mods

Requested by the maintainer on 2026-12-21 as the last step of the 1.8 to 1.10 pipeline (1.11.2 is done; 1.10.2, 1.9.4 and 1.8.9 are built in parallel, each a forward
stage over the next one). Back to [Home](Home.md). Status and results: [Legacy 1.8.9](Legacy-1.8.9.md). Related: [Legacy 1.11.2 estimate](Legacy-1.11.2-Estimate.md)
(the design this copies), [Version roadmap](Version-Roadmap.md), [Name mappings](Name-Mappings.md).

## Short answer

**A 1.8.9 jar runs on the 1.12.2 shim through a forward layer, the 1.11.2 way: a SOURCE version (`LegacyVersion.V1_8_9`, hosted as 1.12.2, tables in `forward/1.8.9/`).
No new shim. The 1.12.2 host is the right one, but the 1.7.10 shim is the donor for about a dozen classes.** What 1.8.9 and 1.12.2 share is the whole modern shape:
`net.minecraftforge.fml`, `BlockPos`, `IBlockState` with JSON blockstates and models, `ITickable`, registry-less `GameRegistry` names, capabilities (Forge added them in 1.8.9),
`ItemStack` metadata. What 1.9 changed on top (the combat update: off hand, sound events, text components, `ActionResult`, `EntityDataManager`, immutable `AxisAlignedBB`,
packet renames, `ClickType`) is the delta of this stage; 1.10 (loot, capabilities for fluids, `neighborChanged`...) and 1.11 (`ItemStack.EMPTY`, `getCount`) are the
stages of the other two workers and the existing 1.11.2 one, run after this one on the same jar.

Effort (honest): about **2 days** to a jar set that links (class renames, member renames, shim members for the removed calls: done in part, see
[Legacy 1.8.9](Legacy-1.8.9.md)), **4 to 6 more days** for the behaviour that makes mods work and not only link (hand-less interaction bridges, sounds, `DataWatcher`,
bounds, models, commands), and a long tail after that (rendering, dimension chunk generators, fluids). This is the biggest of the three steps, but most of its volume is
mechanical (renames), and the tooling to measure it (`tools/compat/forward_delta.py`) exists now.

## What was measured (2026-12-21)

Corpus: `tools/compat/fetch_probe_mods.py 1.8.9 test-mods-189` (all Forge 1.8.9 files on Modrinth, plus `--content` for the content mods; gitignored, 272 jars). Only jars with
the 1.8 class names and none of 1.9's count (`forward_delta.py --only-old`, the same evidence `Mc189Jars` uses): **166 jars** (the others list 1.8.9 among many versions, they are
1.12.2 or 1.21 jars). Half of them are client utilities (the Hypixel scene), the rest content: BuildCraft 7.2, RFTools, Deep Resonance, Ender Utilities, TechReborn, Reliquary,
Biomes O' Plenty, Blood Magic, Actually Additions, Storage Drawers, Factorization, Securitycraft, Wawla, JEI, ...

`tools/compat/forward_delta.py <dir> --mcp mcp_stable-22-1.8.9.zip --mcp-host mcp_stable-39-1.12.zip --renames forward/1.8.9/class-renames.tsv --only-old` reads the constant
pools (no game, no Gradle) and reports what has no counterpart in the 1.12.2 shim (`legacy/1.12.2/{hierarchy,methods,fields}.txt` plus the hand-written Forge sources). With the
class-rename table applied (244 rows, see below), jars of the 166 with at least one hit:

| Kind | Jars | Distinct | Meaning |
|---|---|---|---|
| class | 103 | 67 | a class neither the shim nor a rename knows (half of them `launchwrapper`, client tweakers) |
| member | 148 | 943 | a call or field read with no counterpart (renamed by MCP, removed, or a Forge method the shim lacks) |
| sig | 125 | 281 | the name exists, the parameters do not (changed signature) |
| override | 92 | 932 | a mod method overriding an inherited one with the 1.8.9 descriptor: the engine never calls it |
| orphan | 113 | 487 | a mod method whose SRG id 1.12.2 no longer has: never called, whatever its name (`processCommand`) |

Before the class table (all 246 jars of that run): 398 distinct missing classes, `ChatComponentText` in 103 jars, `EnumChatFormatting` 92, `WorldRenderer` 78, `Vec3` 68, `MovingObjectPosition` 61.

## Hosting: 1.12.2 shim or 1.7.10 shim

| 1.8.9 shares with 1.7.10 | 1.8.9 shares with 1.12.2 |
|---|---|
| sounds as strings, `ItemStack.stackSize` and null stacks, `DataWatcher`, `ChestGenHooks`/`WeightedRandomChestContent`, `FluidContainerRegistry`, `FishingHooks`, `Potion.id`, `Enchantment.effectId`, `getCurrentEquippedItem`, `IExtendedEntityProperties` | `net.minecraftforge.fml` packages, `BlockPos`, `IBlockState` + blockstate JSON + models + `ModelBakery`, `ITickable`, `EnumFacing`, capabilities, `ResourceLocation` registries for names, `IChatComponent` shape, `EnumParticleTypes`, `TileEntity` hosting, tick and event buses |

The first column is API surface (classes and methods); the second is the object model (what a block, an item, a model IS). The 1.7.10 shim is built on `cpw.mods.fml`, `IIcon`, int
coordinates and `ForgeDirection`: hosting 1.8.9 there would mean rebuilding `BlockPos`, `IBlockState` and the model system, which are the expensive parts. **1.12.2 is the right host.**
The first column's classes are small and self-contained: they are **ported from the 1.7.10 shim** into the 1.12.2 shim as hand-written classes (`ChestGenHooks` 158 lines,
`WeightedRandomChestContent` 58, `FluidContainerRegistry` 154, `FishingHooks` 191, `BossStatus` 20, `LongHashMap` 29, `IExtendedEntityProperties`, `EntityInteractEvent`), the loot ones over
`Loot1122`/`LootTables1122` instead of `ChestLootBridge1710`. `DataWatcher` is not a port (below).

## The delta, 1.8.9 to 1.9.4 (this stage) and what is not this stage

Mechanisms: **rename** (`class-renames.tsv`, `member-renames.tsv`), **shim member** (the removed method is added to the 1.12.2 shim, as the 1.11.2 work did for
`EnumDyeColor.getMapColor`), **bridge** (`bridge-methods.tsv`: a mod override with the old signature gets a method with the new one that calls it), **redirect**
(`call-redirects.tsv`: a static or virtual call becomes a helper call in `v1_8_9/bridge/Redirects189`), **pass** (a loader class like `Forward1112`), **shim class** (hand-written).
Rows of this stage name the **final 1.12.2** classes and signatures (not 1.9.4's): the tables of the stages are merged by old name, not applied one after the other, so a
two-step rename would never fire. The 1.9.4, 1.10.2 and 1.11.2 stages therefore only matter for what their own jars use; a 1.8.9 jar needs their *runtime* (null-ItemStack
conversion, `getCount`) and their passes, not their rows.

| # | Change 1.8.9 to 1.9 | Evidence (jars of 166) | Mechanism | Size | Risk |
|---|---|---|---|---|---|
| 1 | Classes moved or renamed: `util.BlockPos`, `AxisAlignedBB`, `MathHelper`, `Vec3` -> `Vec3d`, `MovingObjectPosition` -> `RayTraceResult`, `WorldRenderer` -> `BufferBuilder`, `BiomeGenBase` -> `Biome`, `ChunkCoordIntPair` -> `ChunkPos`, `EnumWorldBlockLayer` -> `BlockRenderLayer`, `BlockState` -> `BlockStateContainer`, `EffectRenderer`/`EntityFX` -> `ParticleManager`/`Particle`, models to `renderer.block.model`, 180 packets `S35PacketUpdateTileEntity` -> `SPacketUpdateTileEntity`, ... | up to 103 | rename table, generated from the 1.8.9 SRG class list (`tools/gen_forward_189.py`) | done (244 rows) | low |
| 2 | Text components: `IChatComponent`, `ChatComponentText`, `ChatStyle`, `EnumChatFormatting`, `StatCollector` -> `ITextComponent`, `TextComponentString`, `Style`, `TextFormatting`, `I18n` | 49 to 103 | rename + member renames (`addChatMessage` -> `sendMessage` follows the SRG id) | done with #1 | low |
| 3 | Members whose SRG id Minecraft changed (names differ in the 1.12 table): `getConfigurationManager` -> `getPlayerList`, `getDimensionId`, `getBiomeGenArray`, `markBlockForUpdate`, `loadItemStackFromNBT` -> `new ItemStack(nbt)`, `PotionEffect.getPotionID`, `Potion.id`, `Enchantment.effectId`, `ItemStack.copyItemStack` ... | 148 jars / 943 names | generated `member-renames.tsv` + `member-heuristic.tsv` (as `gen_forward_164.py`), the rest in `member-manual.tsv` (R/G/S/C rows) | M | low-medium |
| 4 | Off hand: `Item.onItemRightClick(stack, world, player)` -> `(world, player, EnumHand)` returning `ActionResult`, `onItemUse(stack, ...)` (boolean) -> `EnumActionResult`, `itemInteractionForEntity`, `Block.onBlockActivated` (+hand, held stack), `Entity.interact` -> `processInteract`, `getCurrentEquippedItem()` / `getHeldItem()` / `swingItem()` / `getCurrentArmor(i)` / `setCurrentItemOrArmor`, `getEquipmentInSlot`, `isUsingItem`/`setItemInUse`, `InventoryPlayer.consumeInventoryItem` | override 39 + 27 + 24 + 17 (container) + 7; calls 31 + 15 + 9 + 20 | bridge rows with new `from` tokens (`heldStack`, `mainHand`) and return converters (`Z` -> `EnumActionResult`, `ItemStack` -> `ActionResult`), call redirects to `getHeldItem(MAIN_HAND)` | M | **medium**: every item and block of a content mod goes through it; a wrong default shows as "nothing happens when I click" |
| 5 | Sounds: `playSoundAtEntity(Entity, String, F, F)`, `playSoundEffect(D, D, D, String, F, F)`, `Block.SoundType` strings -> `SoundType`/`SoundEvent`, `getHurtSound()`/`getDeathSound()`/`getLivingSound()` returning strings, `PositionedSoundRecord.create(ResourceLocation, F)`, `EntityPlayer.playSound(String..)` | 31 + 26 + 16 + 15 calls, 6 + 6 + 6 overrides | shim members that resolve a string to a `SoundEvent` (vanilla old-name table `random.click` -> `block.dispenser...`; "modid:name" through the mod's `sounds.json`, unregistered events play by location) + bridges for the mob sound overrides | M | medium (vanilla name table is hand data, ~400 entries) |
| 6 | Commands: `CommandBase.processCommand(sender, args)` -> `execute(server, sender, args)`, `addTabCompletionOptions` -> `getTabCompletionOptions(server, sender, args, pos)`, `canCommandSenderUseCommand` -> `checkPermission`, `ICommand` | 58 + 30 + 18 orphan overrides | bridge rows (`server` token: the game server) | S | low |
| 7 | `TileEntity.writeToNBT(nbt)` void -> returns `NBTTagCompound`; `getDescriptionPacket()` -> `getUpdatePacket()`; `onDataPacket`; `readFromNBT` unchanged | 30 + 24 overrides, 38 calls | bridge rows (return the argument) + class renames for the packet | S | low |
| 8 | `DataWatcher` -> `EntityDataManager` with typed keys (`addObject(id, value)`, `updateObject`, `getWatchableObjectInt`, ...) | 25 | a facade class `DataWatcher` in the 1.12.2 shim that allocates a `DataParameter` per id lazily and stores through `EntityDataManager` (ids a mod never declares in `entityInit` cannot be registered later: the facade owns its own parameters per entity class) | M | medium-high: entity sync is easy to get subtly wrong; the 1.7.10 `DataWatcher` (397 lines) is the model |
| 9 | Mutable block bounds: `setBlockBounds(...)`, `setBlockBoundsBasedOnState(world, pos)`, `setBlockBoundsForItemRender()`, `getBlockBoundsMinX()...`, `getCollisionBoundingBox(world, pos)`/`getSelectedBoundingBox` and `addCollisionBoxesToList`; `AxisAlignedBB` becomes immutable (`fromBounds`, `expand`, `offset` keep working, in-place edits do not) | override 24 + 13 + 14 + 16, calls 7 to 11 | bridge `getBoundingBox(state, source, pos)` / `getCollisionBoundingBox(state, source, pos)` / `addCollisionBoxToList(...)` that run the mod's `setBlockBoundsBasedOnState` and read the captured fields; shim Block keeps `minX..maxZ` as virtual fields | M | medium: ThreadLocal state per call, and mods that set bounds in the constructor |
| 10 | Rendering: `isOpaqueCube`/`isFullCube`/`isNormalCube`/`getRenderType` (no more `-1`/`3` render types), `getRenderLayer` -> `getBlockLayer`/`canRenderInLayer`, `IBakedModel.getFaceQuads`/`getGeneralQuads` -> `getQuads(state, side, rand)`, `ISmartBlockModel`/`ISmartItemModel` + `IFlexibleBakedModel` -> `ItemOverrideList`, `GlStateManager` (same), `ModelBakery.addVariantName`/`registerItemVariants` -> `ModelLoader`, `ItemModelMesher`, `TextureAtlasSprite` | 21 + 24 + 22 + 8, 11 to 24 | `isOpaqueCube(state)`-style bridges (1.9.4 added the state parameter to these), model wrappers in `CustomModels1122` (`getQuads` over the old pair), the model loader name moves | L | medium-high (client only, and the stage where nothing can be seen offline) |
| 11 | Registration: `GameRegistry.registerBlock(block, name)`, `registerBlock(block, ItemBlock.class, name, args...)`, `registerItem(item, name)`, `GameData.getItemRegistry()`, `findItem(mod, name)`, `item.getRegistryName()` as a String, `ItemBlock` pairing, `Block.setUnlocalizedName` (kept) | 46 + 50 + 17 + 15 + 21 | shim members on `GameRegistry` + redirects (as 1.11.2's `register`), `Redirects189` | S-M | low |
| 12 | Recipes in code: `GameRegistry.addRecipe`, `CraftingManager.getInstance().addRecipe`/`getRecipeList`, `IRecipe.getRemainingItems` returning `ItemStack[]` | 46 + 23 + 20 + 13 | already done by the 1.11.2 stage (`Redirects1112`); `getRemainingItems` is V10's (`NonNullList`) | none here | low |
| 13 | Potions, enchantments: `Potion.id`, `Potion.poison` constants as objects (`MobEffects`), `new PotionEffect(int id, ...)`, `Potion.potionTypes[id]`, `Enchantment.effectId`, `getEnchantmentById(int)` | 20 + 18 + 18 + 9 | `Potion` and `Enchantment` id tables as shim members over the registry (a stable numeric id per registry entry), `PotionEffect(int, ...)` constructors | M | medium (ids must match what mods save in NBT: use the vanilla 1.8 ids, `mod` potions get ids by registration order, as 1.12 had) |
| 14 | Events: `PlayerInteractEvent.action`/`Action` (one event) -> `RightClickBlock`/`LeftClickBlock`/... subclasses, `EntityInteractEvent` (removed), `PlayerUseItemEvent`, `LivingHurtEvent.ammount`, `FMLMissingMappingsEvent`, `PlayerOpenContainerEvent` | 26 + 20 + 13 + 11 | shim event base fields as `G` rules (`action` read from the subclass), `EntityInteractEvent` posted next to `PlayerInteractEvent.EntityInteract`, `ammount` -> `amount` rename | S-M | low |
| 15 | Forge fluids: `IFluidHandler` with sides (`fill(EnumFacing, FluidStack, boolean)`), `FluidContainerRegistry`, `IFluidContainerItem`, `Fluid.getID` | 19 + 8 + 11 | **1.10's capability fluids**: port `FluidContainerRegistry` and the sided `IFluidHandler` (the layer already exposes legacy fluid containers as capabilities by default, `CapabilityRules`) | M | medium; shared with V9's 1.9.4 to 1.10.2 stage (sided `IFluidHandler` is also a 1.9.4 type) |
| 16 | Chunk generators: `IChunkProvider` -> `IChunkGenerator` (`provideChunk(x, z)`, `populate`, `recreateStructures`), `WorldProvider.createChunkGenerator`, `getDimensionName` -> `getDimensionType`, `WorldChunkManager` -> `BiomeProvider`, `BiomeGenBase.biomeID`/`getBiomeGenArray` -> registry | 9 + 8 + 8 + 7 + 16 | bridges + renames; the layer's world generation already hosts 1.12.2 chunk generators | M | medium (mod dimensions, "never throw" rule applies) |
| 17 | `ItemStack.stackSize` as a field, `null` stacks, `ItemStack` NBT | 78 field reads | **V10's stage** (1.10.2 to 1.11.2: `EMPTY`, `getCount`) | none here | n/a |
| 18 | `ICommandSender.addChatMessage`, `EntityPlayer.addChatComponentMessage`, `NetworkRegistry`/`SimpleNetworkWrapper`, `IMessage` | same as 1.12 | nothing (`net.minecraftforge.fml.common.network` is the same package and shape) | none | low |
| 19 | Capabilities (present from 1.8.9): `TileEntity.getCapability(Capability, EnumFacing)` | 11 + 9 | nothing: Forge 1.8.9 had the 1.9-style API already; check `ICapabilityProvider` generics | none | low |
| 20 | Packets: `S..Packet`/`C..Packet` -> `SPacket..`/`CPacket..`, `C08PacketPlayerBlockPlacement` -> `CPacketPlayerTryUseItemOnBlock`, `S29PacketSoundEffect` -> `SPacketCustomSound` | 4 to 30 | rename (done with #1) | done | low |
| 21 | Loot: `ChestGenHooks`, `WeightedRandomChestContent`, `WeightedRandomFishable`, `FishingHooks` (absent in 1.12 entirely) | 21 + 21 + 3 + 4 | ported shim classes feeding loot tables / global loot modifiers (the 1.7.10 `ChestLootBridge1710` is the model) | M | medium |
| 22 | Achievements | 18 + 13 + 7 | already on the 1.12.2 shim (1.11.2's `Achievements1112`) | none | low |
| 23 | `launchwrapper` (`ITweaker`, `IClassTransformer`, `Launch`) | 46 + 33 + 17 | not hosted: client tweakers and coremods; the existing coremod support handles `IClassTransformer` jars (as for 1.12.2) | none | n/a |

**Left to V9 and V10 (their tables, my jars use them through the chain):** `ItemStack` null to `EMPTY` and `stackSize`; `onItemUse` loses the stack parameter (1.11); `Block.neighborChanged`
(1.10: 5-argument form, 1.11: from-pos); `getCollisionBoundingBox`/`addCollisionBoxToList` shapes of 1.10 and 1.11; `IFluidHandler` capabilities; loot tables (1.9 added loot tables, but the
1.8.9 `ChestGenHooks` stays a shim of this stage); `Entity.getHurtSound(DamageSource)` (1.10.2). Until their stages merge, a 1.8.9 jar with items still gets nulls where 1.12 expects `EMPTY`: this
stage hands off at 1.9.4's shapes for those calls and V10's passes finish them. **Order of work that is mine alone: 1, 2, 3, 11, 4, 5, 6, 7, 8, 9, 13, 14, 21, 16, 10, 15.**

## Staged plan

1. **Recognition, names, probe** (done, committed): `V1_8_9`, `Mc189Jars`, toggle `versions.minecraft189`, MCP `22-1.8.9` chained under 1.12.2, class table, `forward_delta.py`, probe/fetch/site entries.
2. **Names** (day 1): member renames generated from the SRG lists (`mcp-1.8.9-srg` + the 1.12.2 shim data), manual table for what the generator cannot see (`loadItemStackFromNBT`, `copyItemStack`), ported shim classes #21.
3. **Calls the shim lacks** (day 2): `GameRegistry.registerBlock/registerItem`, sound members, `getCurrentEquippedItem`/`swingItem`/...: shim members and `Redirects189`; re-run the probe.
4. **Overrides** (days 3 to 5): bridge rows for #4, #6, #7, #9, #13 with the new `from` tokens and return converters in `BridgeMethods` (small separated hunks), `DataWatcher` facade #8.
5. **Events, dimensions, models, fluids** (days 6 to 8): #14, #16, #10, #15.
6. **Verify**: probe after each batch, suite `mc189` (headless server self test with the content mods of the corpus), nothing in a game client.

Risks: the sound name table (hand data), `DataWatcher` semantics, mutable bounds on mods that read `minX` fields directly (the loader needs a field-read pass), and that **every number above is a link check**: the probe says a jar links, not that it
behaves. The 1.11.2 stage found real failures only in the server self test (`AbstractMethodError: getRegistryName` of a mod's own `IRecipe`), so the same suite is planned here.
