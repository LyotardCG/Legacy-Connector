# Translation audit worklist and fix packages (2026-12-13)

Measured with the offline translation audit (`docs/wiki/Diagnostics.md`) over **2,100+ distinct legacy mod jars of 7 versions**, no game, no server.
Everything here is a lead from bytecode: a place where a mod and the layer do not meet. The ranked per-version lists are
`docs/data/audit-worklist-<mc>.tsv` (kind, member, mods, sites, example mods, example sites; 150 rows per kind; the loader allowlist is applied).
Tools: `tools/compat/audit_report.py` (ranking, allowlist filter), `tools/compat/audit_packages.py` (this grouping; regexes in `PACKAGES`).

## Status of the packages

| Package | State |
|---|---|
| P1 Entity hooks, P2 Block hooks, P5 chunk/dimension hooks, P6 fluid tanks | TAKEN by fix workers (from the preliminary list). Their member lists are below for reference only. |
| R1 ... R9 | open, ranked by distinct mods affected (all versions summed) |

## What was measured

Jars: FTB modpack files (FTB API: latest version of every FTB pack of that Minecraft version; 1.7.10: 14 packs, 1.12.2: 15, 1.6.4: 7, 1.5.2: 3, 1.4.7: 8), the
Modrinth top 200 Forge mods for 1.7.10 and 1.12.2 (`fetch_probe_mods.py`), MCArchive for Beta 1.7.3 and 1.2.5 (`fetch_mcarchive_mods.py`). Several versions of the same mod
were reduced to the newest by file-name stem. Run in batches of 150 jars (`checkLegacyMod -PcheckJson`, one mod set per batch, so cross-mod
links in other batches are missing, which does not affect the audit). Jars live in the gitignored `test-mods-audit/<version>/`, result JSON in `test-mods-audit/out/` (main checkout).

| Version | Jars audited (records with an audit) | Distinct findings, override-never-called / field-read-never-updated / field-write-never-read / call-to-stub / reflection-* / vfield-* | Sites (override-never-called) | Biggest single mods (findings) |
|---|---:|---|---:|---|
| 1.7.10 | 490 of 523 records (532 deduped files) | 878 / 216 / 187 / 125 / 38 / 8 (+102 constant stubs, 198 shim-only, 259 self-read) | 7,214 | NTM: Space 250, Extra Utilities 231, Hbm's Nuclear Tech 214, FiskTag 173, Et Futurum Requiem 161, bspkrsCore 153, TerraFirmaCraft 142, Witchery 136, Legends Mod 135, CustomNPC+ 127, Mystcraft 127 |
| 1.12.2 | 828 of 873 (882 files) | 967 / 72 / 95 / 153 / 141 / 45 (+119, 309, 80) | 5,836 | Ender IO 297, MCMultiPart 191, Pixelmon TCG 162, GregTech 146, Extra Utilities 2 113, Twilight Forest 101, Logistics Pipes 100, IndustrialCraft 2 99, Thaumcraft 94, The Aether 92 |
| 1.6.4 | 115 of 118 | 377 / 67 / 50 / 54 / 12 / 2 (+52, 69, 95) | 1,142 | MFR Compat Forestry Trees 206, Factorization 104, Tinkers' Construct 100, Binnie Core 89, Biomes O' Plenty 82, Twilight Forest 73 |
| 1.5.2 | 49 of 54 | 206 / 32 / 32 / 39 / 0 / 4 (+31, 28, 65) | 764 | TConstruct Compat: MFR 115, Factorization 101, Binnie Core 80, MineFactory Reloaded 55, DartCraft 52, IndustrialCraft 2 48 |
| 1.4.7 | 35 of 39 | 147 / 21 / 20 / 27 / 1 / 4 (+24, 23, 10) | 837 | Factorization 75, DivineRPG 63, Tubestuff 44, IndustrialCraft 2 37, Railcraft 34, MiscPeripherals 33 |
| 1.2.5 | 45 of 77 (23 are not mods: libraries, 9 skipped) | 174 / 39 / 27 / 32 / 0 / 0 (+17, 56, 33) | 477 | mod_BeachFloatHandler 97, Forestry 76, mod_Zeppelin 70, mod_TwilightForest 68, mod_ThaumCraft 50 |
| Beta 1.7.3 | 69 of 78 (86 zips) | 29 / 26 / 23 / 19 / 0 / 0 (+5, 9, 13) | 118 | The Aether 43, SAPI 17, mod Zeppelin 16, portalgun 13, ReiMinimap 12, Smart Moving 11 |

(1.7.10 and 1.12.2 numbers count one jar once; "bspkrsCore" appears twice because two jars carry it. 1.12.2 "distinct mods" 795, 1.7.10 468.)

Per-record outcome: 1.7.10 383 links, 89 missing-dependency, 18 unresolved, 17 not-legacy, 16 obsolete; 1.12.2 619 links, 187 missing-dependency, 22 unresolved, 30 obsolete;
the audit also runs for jars with a missing dependency (it reads bytecode only).

## Precision

Top 40 rows of each worklist (the TSV order: override-never-called first, ranked by mods), judged by reading the member against the layer
(R = a hook/field the legacy game used and the layer does not provide, U = unclear or low value (metadata, mod-to-mod callers, interface
helpers), B = benign, now allowlisted where it is a stable shape):

| Version | R | U | B | Precision (R) | R+U |
|---|---:|---:|---:|---:|---:|
| 1.7.10 | 32 | 7 | 1 | 80% | 98% |
| 1.12.2 | 29 | 8 | 3 | 72% | 92% |
| 1.6.4 | 27 | 6 | 7 | 68% | 83% |
| 1.5.2 | 30 | 9 | 1 | 75% | 98% |
| 1.4.7 | 35 | 4 | 1 | 87% | 98% |
| 1.2.5 | 32 | 4 | 4 | 80% | 90% |
| Beta 1.7.3 | 25 | 6 | 9 | 62% | 78% |

This judgement was made BEFORE the last allowlist additions (loadChunk aliases, NetworkMod/BaseMod metadata, mixin loaders, LoadingDisplay, ChunkSource housekeeping, crash callables,
anaglyph/touchscreen), which remove most of the B rows; precision of the current lists is therefore a little higher than the table (the B column is about 0-2 now).
Remaining U shapes: methods only other mods call (`Block.rotateBlock`, `IFluidTank.getInfo`, `Container.putStackInSlot` sync helpers, `isUsernameIndex`),
NEI/Forestry/Waila API classes that are bridged elsewhere.

Audit changes made while de-noising (generic, with unit tests in `TranslationAuditTest`):
1. An override that also implements a method of a super type or interface the layer calls is not "dead" (`Item.extractEnergy` implementing `IEnergyContainerItem`).
2. New kind `field-write-self-read`: a field the mod writes, the layer never reads, but the mod reads itself (scratch fields such as `RenderBlocks.aoBrightnessXYZ*`); listed last and left out of the packages.
3. Allowlist grown from 8 to about 45 reasoned entries (`audit-allowlist.tsv`); `audit_report.py` re-applies the allowlist, so an existing result can be re-filtered without translating again.

## Open fix packages, ranked by distinct mods

"M" = distinct mods, "S" = sites. Versions: the member exists in the shim of that version; 1.6.4/1.5.2/1.4.7/1.2.5 members show as 1.7.10 shim members (forward layer). Verification: S = headless server enough, C = needs a client.

### R1. Tile entity, container and extended-state plumbing (1.12.2: 161 mods, 1.7.10: 66)
| Member | Version | Kind | M / S | Examples | What the game did / where it belongs |
|---|---|---|---|---|---|
| `IUnlistedProperty.getName/getType/isValid` | 1.12.2 | override-never-called | 71 / 152 | AE2, Actually Additions, Chisel | `ExtendedBlockState` built the extended state by name/type for `getExtendedState`; the layer keeps one `meta` property and never builds an `IExtendedBlockState` from the mod's property list. Lead only if mods read their unlisted values from the model (CTM, Chisel). Layer: `v1_12_2/adapter/Legacy1122Block*` `getExtendedState` path, `client/ActualStateModels1122`. C |
| `IWorldEventListener.*` (onEntityAdded/Removed, notifyLightSet, broadcastSound, markBlockRangeForRenderUpdate, sendBlockBreakProgress, playRecord, playSoundToAllNearExcept) | 1.12.2 | override-never-called | 28 / 29 each | Astral Sorcery, BuildCraft Compat, Charset | `World.addEventListener(l)` made the world call these on every entity spawn/removal, light and block-break-progress event (renderers, trackers, mod tick systems). `World.addEventListener` is registered but the world never fires them. Layer: the world shim/`bridge` that owns `World`, hook the host level events (entity join/leave, light, block destroy progress). S for entity add/remove |
| `TileEntity.getDisplayName`, `hasFastRenderer` | 1.12.2 | override-never-called | 27 / 41 ; 7 / 15 | AE2, Blood Magic | `getDisplayName` titled the container GUI opened from the tile (`IInteractionObject`), `hasFastRenderer` selected the batched TESR path. Layer: `TileEntityBridge1122` / `GuiBridge1122`. C |
| `Container.putStackInSlot`, `putStacksInSlots`, `Slot.onCrafting`, `Container.retrySlotClick`, `getSlotFromInventory` | 1.7.10 (also 1.6.4/1.5.2) | override-never-called | 23 / 17 / 14 / 13 | AE2, Botania, Ender IO | the client applied slot contents from the server packet through these (`NetHandlerPlayClient` called `putStackInSlot`; crafting slots called `onCrafting` when a result was taken). `gui/LegacyMenu` syncs slots through the modern menu, so mod containers with custom slot logic never see them. Layer: `gui/LegacyMenu` (set-slot / crafting-take path). S (menu click simulation) |
| `TileEntity.onDataPacket` (1.6.4) | 1.6.4 | - | 28 | | NOT a gap: `Tiles164` finds it by reflection (allowlisted). |

### R2. Item, armor and energy-item hooks (1.12.2: 184 mods, 1.7.10: 138, 1.6.4: 37)
| Member | Version | Kind | M / S | Examples | What the game did / where |
|---|---|---|---|---|---|
| `Item.getArmorModel(entity, stack, slot, default)` | 1.12.2 | never-called | 39 / 84 | Astral Sorcery, Botania | the armor layer asked the item for a custom `ModelBiped` per slot (`LayerArmorBase.getArmorModelHook`); wanted by every mod with 3D armor. Layer: client armor layer mixin (`ArmorLayerHiddenHookMixin` is the neighbour). C |
| `ISpecialArmor.getArmorDisplay` | 1.7.10 / 1.6.4 / 1.4.7 | never-called | 37 / 9 / 5 | IC2, Blood Magic | `GuiIngame`/`ForgeHooksClient` summed it for the armor bar. Layer: the armor HUD overlay. C |
| `Item.getShareTag` / `getNBTShareTag`, `isBookEnchantable`, `isValidArmor`, `setDamage`, `getDisplayDamage`, `isRepairable` | all | never-called | 24, 19, 18, 18, 17 | Botany, AE2, Botania | `getShareTag` (Forge): whether the item's NBT is sent to clients (false drops the NBT in `S2FPacketSetSlot`); `getDisplayDamage`/`setDamage` drive the damage bar and `ItemStack.attemptDamageItem`; `isBookEnchantable` the anvil; `isValidArmor` armor slot insertion. Layer: `adapter/LegacyItemAdapter`, `bridge/ItemBridge` (damage bar and anvil are native item hooks: `isBarVisible/getBarWidth`, `isBookEnchantable`). S for damage, C for the bar |
| `Item.hasCustomEntity`, `createEntity` | 1.12.2 | never-called | 17 / 17 | AE2, Astral Sorcery | `EntityItem` creation asked the item for a replacement entity when dropped (indestructible items, special drops). Layer: `ItemEntity` drop path (`ItemCallbacks1122`). S |
| `Item.extractEnergy/receiveEnergy/getEnergyStored` | 1.7.10 | never-called (audit false positive suspected, see change 1) | 29 each | AE2, BC Transport | `IEnergyContainerItem`; re-measure after the audit fix before work |
| `Item.getFontRenderer` (constant stub) | all | call-to-constant-stub | 47 / 57 | many | tooltip font; default is right, ignore |
| `CreativeTabs.getIcon` | 1.12.2 | never-called | 20 | AE2, Chisel | creative tab icon stack (`getTabIconItem` vs `getIcon`). Layer: `bridge` tab registration. C |

### R3. Entity, living and player fields (1.7.10: 136 mods, 1.12.2: 104, 1.6.4: 36)
| Member | Version | Kind | M / S | What the game did / where |
|---|---|---|---|---|
| `Entity.chunkCoordX/Z` | 1.7.10, 1.6.4 | read, never updated | 22 / 96 | the position's chunk coordinate, kept by `Entity.onUpdate`; the layer still serves a field nobody updates (the wiki note said it was fixed; re-check the follow-up of `Entity.chunkCoordX` in `LegacyEntityHost` tick) . S |
| `Entity.preventEntitySpawning` (write) | all | never-read | 38 / 84 | set true by mods so spawning checks skip the entity; vanilla `World.checkNoEntityCollision` read it. Layer: host `canBeCollidedWith` / placement check. S |
| `Entity.ridingEntity` / `riddenByEntity` (write) | 1.7.10, 1.6.4 | never-read | 21 | mods mount entities by assigning the fields (mountEntity did the rest). Layer: `LegacyEntityHost` rider sync (`LegacyHookState.customRider`). S |
| `Entity.forceSpawn` (write) | 1.7.10/1.12.2 | never-read | 14 / 13 | forced the spawn packet for entities beyond the view range. Layer: entity type tracking range. S |
| `EntityPlayer.cameraYaw/prevCameraYaw`, `distanceWalkedModified`, `prevDistanceWalkedModified` (read) | 1.7.10 | never-updated | 19 / 133, 5 / 118 | renderer/model code (Customizable Player Models, Ears) reads the bobbing values the client player updates every tick. Layer: client player tick sync. C |
| `EntityLivingBase.limbSwing/limbSwingAmount/prevLimbSwingAmount`, `swingProgress*` (write) | 1.7.10 | never-read | 30 / 25 / 24 / 13 | mods write them to pose their own models; the layer renders with native limb swing. Layer: `LegacyLivingHost` render state. C |
| `EntityPlayer.eyeHeight`, `Entity.collided` (setters) | 1.12.2 | vfield-write-dropped | 10 / 9 | writes are lost. S |
| `EntityRenderer.anaglyphEnable` | - | allowlisted (always off is right) | | |

### R4. World and server plumbing (1.12.2: 139, 1.7.10: 114)
| Member | Version | Kind | M / S | What the game did / where |
|---|---|---|---|---|
| `World.updateEntityWithOptionalForce(entity, force)` | 1.7.10, 1.12.2 | call-to-stub | 28 / 31 | ticks one entity out of the normal loop (mods that move entities, Blood Magic teleposer). Layer: world shim -> run the host entity's tick. S |
| `World.checkLight(pos)` / `checkLightFor` | 1.12.2 | call-to-constant-stub | 33 / 22 | recompute light after a block change (returns whether light changed). Layer: `Level.getLightEngine().checkBlock`. S |
| `World.setSkylightSubtracted` / `skylightSubtracted` | both | stub / read-never-updated | 15 / 14 | the day-night sky darkness used by mob/crop checks. S |
| `Explosion.doExplosionA/B` | 1.7.10, 1.12.2, 1.6.4 | override / call-to-stub | 14 / 13 | mods call the two halves (compute blocks, apply) on their own `Explosion` subclasses (IC2 reactor, Gany). Layer: shim `Explosion` run through a modern explosion. S |
| `ServerConfigurationManager.updateTimeAndWeatherForPlayer`, `WorldServer.resetUpdateEntityTick` | 1.7.10 | call-to-stub | 17 / 16 | after a dimension change the server resent time and weather to the player. Layer: `DimensionBridge` teleport path. S |
| `World.getBlockDensity(vec, aabb)` | 1.7.10 | call-to-constant-stub | 15 | explosion exposure. S |

### R5. GUI, input, audio and options, client (1.7.10: 142, 1.12.2: 144)
`GuiScreen.allowUserInput` (write, 23 mods), `PositionedSound.pitch/repeatDelay/attenuationType` (write, 17/17/14), `GameSettings.guiScale` (set, 14), `GuiContainer.drawSlot/getGuiLeft/getGuiTop/isRightMouseClick` (1.12.2, 12/12/11/9),
`GuiScreen.onResize` (14), `KeyBinding.setKeyBindState` (12), `Minecraft.isRunningOnMac` (17, always false is fine), `PlayerControllerMP.updateController`. What the game did: `allowUserInput` let the screen receive input while
open (mods flip it for overlays), `PositionedSound.pitch` etc. were read by the sound engine for the sound instance a mod plays, `GuiContainer.drawSlot` was called for each slot by `drawScreen`. Layer: `client/LegacyScreen`, `LegacyContainerScreen` (`LegacyContainerScreen1122`), `client/sound`. All C.

### R6. Render state and renderers, client (1.7.10: 104, 1.12.2: 96)
`RenderItem.shouldSpreadItems` (1.7.10: 15, 1.6.4: 6) and 1.12.2 `RenderEntityItem.shouldBob` (10): dropped item stacks spread/bob; `RenderBlocks.brightness*/color*` read (12 mods, 58 sites in 1.7.10; ~40 fields): the block renderer's AO values mods read after `renderBlockWithAmbientOcclusion`;
`RendererLivingEntity.getColorMultiplier` (12), `TextureUtil.func_152777_a` (12, mipmap set-up), 1.12.2 `VertexBuffer.bindBuffer/unbindBuffer` (17/13), `OpenGlHelper.useVbo/isFramebufferEnabled` (15/14, constants), `TextureAtlasSprite.getDependencies`
(9). Layer: `client/IsbrhQuads`, `RenderContext`, `LegacyGlState`, `Models1122`. All C.

### R7. NEI/JEI API (1.7.10: 64 mods, 1.12.2: 85)
1.7.10/1.6.4/1.5.2/1.4.7: `API.registerGuiOverlayHandler` (23), `registerGuiOverlay` (19), `TemplateRecipeHandler.handleItemTooltip/hasOverlay/mouseClicked` (15/5/4),
`IContainerTooltipHandler` (13), `GuiCraftingRecipe.openRecipeGui` (14 constant). 1.12.2 (JEI): `IRecipeTransferRegistry.addRecipeTransferHandler` (33 stub), `IRecipeWrapper.handleClick` (26),
`IModRegistry.addGhostIngredientHandler` (14), `addRecipeRegistryPlugin` (12), `IIngredientHelper.expandSubtypes` (9). NEI never loads next to JEI; `compat/nei/NeiBridge` maps registrations.
Which of these have a JEI equivalent decides the work (recipe transfer, ghost ingredients, click handlers have). Layer: `compat/nei/NeiBridge`, the JEI plugin of 1.12.2. C (JEI GUI).

### R8. Reflection onto members the shim lacks or fakes (1.12.2: 56 mods, 1.7.10: 30)
1.7.10: `FoodStats.foodLevel/foodSaturationLevel` (phantom, AppleCore, Hbm), `EventBus.listeners`, `SoundManager.playingSounds`, `EntityLivingBase.lastDamage`, `NBTTagList.tagList`, `KeyBinding.pressed`, `GameData.idMap` (1.6.4);
1.12.2: `NetHandlerPlayServer.floatingTickCount` (4), `EntityLivingBase.ticksSinceLastSwing` (3/18, Epic Fight), `World.lightUpdateBlockList` (3), `DragonFightManager.bossInfo`, `SoundManager.loaded`, `EntityPlayerMP.invulnerableDimensionChange`.
Phantom = reflection sees a dead copy of what the layer keeps through accessors: the fix is to serve the real value through the reflection path (`Synth`/field redirect). `reflection-unresolved` = member missing: add it to the shim. S for most.

### R9. Commands, FML plumbing, other mods' APIs (1.7.10: 44 + 54 + 39 mods)
`ICommand/CommandBase.isUsernameIndex` (22/18 mods: which arguments are player names, used when substituting `@p` selectors), `ICommandSender.getFormattedCommandSenderName`; `FMLClientHandler.hasOptifine` (24 in 1.12.2, constant false is right), `FMLLaunchHandler.isDeobfuscatedEnvironment` (15),
`ForgeVersion.*`; other mods' API interfaces the layer does not call: MineTweaker `IUndoableAction.*` (15 mods, 188 sites; MineTweaker is bridged by CraftTweaker mapping, check that undo is not needed), Waila `IWailaEntityProvider.*`
(10 mods; Waila -> Jade bridge covers blocks only? verify), Forestry `IFarmLogic/IHiveDrop/IAllele*` (Forestry is not bridged: the mod's own classes call these). Mostly S.

### Old-version only (1.4.7 - 1.6.4, 1.2.5, Beta)
- `Block.getBlockTexture(IBlockAccess,x,y,z,side)` (1.4.7: 9 mods / 63 sites; 1.2.5: 11) and `Entity.getTexture` (1.4.7): the per-block-position texture index; forward layer `ForwardRedirects`/`SpriteSheets147`. C
- `MinecraftForgeClient.preloadTexture` (1.4.7: 19 mods, 89 sites; 1.2.5: 11) is a stub: the texture is never preloaded; usually harmless since textures come from the converted resources. C
- `Block.idPicked(world,x,y,z)` (1.6.4: 17 mods, 37 sites; 1.4.7: 2): middle-click pick returned the item id; must reach `getPickBlock`. S (pick simulation) (P2 territory, mention to the P2 worker).
- `LiquidTank.fill/drain`, `ITankContainer.*`, `ILiquid.*` (1.4.7-1.5.2): P6 territory.
- `Packet.isChunkDataPacket` (field, 17 mods in 1.6.4): chunk-data packets were compressed on the network thread; nothing to do on 1.21.1 (benign, allowlist candidate).
- 1.2.5: `BaseMod.load/modsLoaded/addRenderer` shim-only (45/17/13), `ISaveEventHandler.onChunkLoadData/onChunkSaveData` (2: extra chunk NBT hooks), `IShearable.isShearable/onSheared`, `EntityCreature.hasPath`, `RenderPlayer.renderSpecials`.
- Beta 1.7.3: `Block.getTickRate` (7 mods), `Feature.generate` (6, structure placement for dimension features), `Block.canGrow` (6), `EntityModel.setAngles` (5 mods / 34 sites), `Block.onDestroyedByExplosion` (4),
  `Entity.read/write`, `Dimension.isValidSpawnPoint` (2), `KeyboardInput.*` (client). Beta ecology rules in CLAUDE.md apply (hosted legacy entities only).

## Taken packages (reference)

P1 Entity hooks (1.7.10: 135 mods): `Entity.canTriggerWalking` (56 mods, 197 sites), `getShadowSize` (45), `getCollisionBorderSize` (29, constant stub), `updateFallState` (28), `getBoundingBox` (27), `getCollisionBox` (24),
`canAttackWithItem` (23), `EntityAnimal.createChild` (23, 116 sites) / `canMateWith` (16), `EntityLivingBase.isOnLadder` (22), `getDropItemId`; 1.12.2: `canTriggerWalking` (35), `playStepSound` (29, 140 sites), `getPickedResult` (20), `DamageSource.getDeathMessage` (20), `Entity.canRiderInteract` (20).
P2 Block hooks (1.7.10: 131 mods): `canConnectRedstone` (44), `getExplosionResistance` (34), `rotateBlock` (33, mostly mod-to-mod), `IPlantable.getPlantMetadata` (23), `canDropFromExplosion` (22), `getExpDrop` (20), `recolourBlock` (19), 1.6.4 `idPicked` (17);
1.12.2: `onNeighborChange` (48), `canPlaceTorchOnTop` (32), `canCreatureSpawn` (30), `onPlantGrow` (27 stub), `isBeaconBase` (22), `addLandingEffects` (18).
P5 chunk/dimension hooks (1.7.10: 77 mods): `IChunkProvider.recreateStructures` (33), `findClosestStructure` (32), `Teleporter.makePortal` (22) / `placeInExistingPortal` (20) / `removeStalePortalLocations` (19), `WorldProvider.canRespawnHere` (23), `canCoordinateBeSpawn` (17),
`calcSunriseSunsetColors` (17), `WorldChunkManager.findBiomePosition` (18); 1.12.2: `IChunkGenerator.generateStructures` (28), `calculateCelestialAngle` (18), `ForgeChunkManager.LoadingCallback.ticketsLoaded` (24), `ISaveHandler.checkSessionLock` (11).
P6 fluid tank interfaces: `IFluidTank.getFluidAmount/getInfo` (19 in 1.7.10, 29 in 1.12.2), `IFluidTankProperties.canFill/canDrain/canDrainFluidType` (26), `Fluid.getColor` constant (14), 1.5.2/1.6.4 `ITankContainer.fill/getTank/drain` (14 mods in 1.5.2, 9 in 1.4.7), `ILiquidTank`.

## Verification split

Headless server enough: R1 (listeners, slot sync via menu simulation), R3 (preventEntitySpawning, riding, chunkCoord, forceSpawn), R4, R8, parts of R2 (damage, createEntity, anvil), R9.
Needs a client: R2 armor model/HUD/creative tab, R5, R6, R7, R3 render fields, old-version texture hooks.

## What was not measured

- 1.20.1 / 1.19.2 / 1.18.2 / 1.16.5: the translation audit is shim-based; those versions are in-place remaps with no shim (see Diagnostics "Versions"); no jars audited.
- Beta 1.7.3 and 1.2.5 samples are small (46 and 45 mods, MCArchive; 9 and 11 files failed the archive checksum); 1.6.4/1.5.2/1.4.7 have only what FTB packs ship (120, 56, 41 deduped).
- Mods whose archive was not found at all (CurseForge-only 1.7.10 mods outside FTB packs and Modrinth) are missing; the FTB lists skew toward big tech mods.
- Reflection through string concatenation, reflection by the layer (`Tiles164` style) and the receiver of a live call are invisible to the audit (see Diagnostics); each "never called" lead needs a quick look at the layer for a reflective caller first.
- The 1.7.10 and 1.12.2 jar sets were audited in batches of 150: a mod whose superclass lives in another batch resolves its super type against the shim only; those cases can add a few false "override" leads.
- Duplicate mod versions were dropped by file-name stem (newest kept); a stem collision (two different mods with one prefix) may hide a jar.

## Appendix: generated package tables (top 5 members per package and version)

Generated by `python tools/compat/audit_packages.py <ver>=<json,...> ... --md out.md --top 5` from the audit records. "P" numbers are the generator's package ids (P1 entity, P2 block, P3 render, P4 fields, P5 world/dimension, P6 fluids, P7 items, P8 tile/container, P9 GUI, P10 NEI/JEI, P11 world plumbing, P12 commands, P13 FML, P15 mod APIs, P16 reflection, P14 other).

### P2 Block hooks (redstone, explosions, picking, rotation, plants, rendering flags)

**1.7.10**: 58 members, 131 distinct mods, 1287 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Block.canConnectRedstone` | override-never-called | 44 | 69 | Applied Energistics 2, Aura Cascade, Automagy |
| `Block.getExplosionResistance` | override-never-called | 34 | 79 | Biomes O' Plenty, Carpenter's Blocks, ComputerCraft |
| `Block.rotateBlock` | override-never-called | 33 | 96 | Applied Energistics 2, AutoPackager, BC Transport |
| `Block.rotateBlock` | call-to-constant-stub | 26 | 53 | Applied Energistics 2, BC Transport, Blue Power |
| `IPlantable.getPlantMetadata` | override-never-called | 23 | 54 | AgriCraft, Another One Bites The Dust: Berry Bushes, Apple&Milk&Tea! |

**1.12.2**: 67 members, 167 distinct mods, 892 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Block.onNeighborChange` | override-never-called | 48 | 68 | Actually Additions, Advanced Rocketry, Applied Energistics 2 |
| `Block.rotateBlock` | override-never-called | 45 | 102 | Applied Energistics 2, BiblioCraft, Blood Magic: Alchemical Wizardry |
| `Block.canPlaceTorchOnTop` | override-never-called | 32 | 60 | Applied Energistics 2, Binnie Core, Botania |
| `Block.canCreatureSpawn` | override-never-called | 30 | 71 | Astral Sorcery, CoFH Core, Compact Machines 3 |
| `Block.onPlantGrow` | call-to-stub | 27 | 48 | Advanced Rocketry, Animus, BiomeTweaker |

**1.6.4**: 24 members, 49 distinct mods, 213 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Block.canConnectRedstone` | override-never-called | 19 | 26 | Applied Energistics, Artifice, BC Builders |
| `Block.idPicked` | override-never-called | 17 | 37 | Advanced Genetics, BC Builders, Biomes O' Plenty |
| `Block.getExplosionResistance` | override-never-called | 17 | 34 | Applied Energistics, Artifice, BetterStorage |
| `Block.rotateBlock` | override-never-called | 14 | 32 | BC Builders, Calclavia, Chisel |
| `Block.rotateBlock` | call-to-constant-stub | 13 | 16 | Applied Energistics, BC Builders, Calclavia |

**1.5.2**: 17 members, 26 distinct mods, 84 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Block.canConnectRedstone` | override-never-called | 12 | 16 | Advanced Power Management, BC Builders, Charge Pads |
| `Block.getExplosionResistance` | override-never-called | 7 | 16 | IndustrialCraft 2, Modular Force Field System, Modular ForceField System V2 |
| `Block.rotateBlock` | call-to-constant-stub | 7 | 8 | BC Builders, DartCraft, IndustrialCraft 2 |
| `Block.rotateBlock` | override-never-called | 5 | 7 | Factorization Miscellaneous Nonsense, IndustrialCraft 2, MiscPeripherals |
| `Block.getBlockBrightness` | override-never-called | 4 | 5 | BC Builders, CoFHCore, TConstruct Compat: MFR |

**1.4.7**: 11 members, 15 distinct mods, 130 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Block.getBlockTexture` | override-never-called | 9 | 63 | BC Builders, DivineRPG, Factorization Miscellaneous Nonsense |
| `Block.canConnectRedstone` | override-never-called | 8 | 12 | BC Builders, ChickenChunks, DivineRPG |
| `BlockBush.canThisPlantGrowOnThisBlockID` | override-never-called | 3 | 14 | DivineRPG, ExtrabiomesXL, Xeno's Reliquary |
| `Block.getBlockBrightness` | override-never-called | 3 | 4 | BC Builders, DivineRPG, IndustrialCraft 2 |
| `Block.idPicked` | override-never-called | 2 | 25 | BC Builders, DivineRPG |

**1.2.5**: 8 members, 15 distinct mods, 65 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Block.getBlockTexture` | override-never-called | 11 | 31 | IndustrialCraft 2, mod_BuildCraftBuilders, mod_BuildCraftEnergy |
| `Block.isBlockSolidOnSide` | override-never-called | 4 | 13 | IndustrialCraft 2, mod_PortalGun, mod_Railcraft |
| `BlockBush.canThisPlantGrowOnThisBlockID` | override-never-called | 3 | 6 | Forestry for Minecraft, mod_ThaumCraft, mod_TwilightForest |
| `Block.getBlockBrightness` | override-never-called | 3 | 4 | IndustrialCraft 2, mod_BeachFloatHandler, mod_BuildCraftFactory |
| `Block.canConnectRedstone` | override-never-called | 2 | 4 | IndustrialCraft 2, mod_Railcraft |

**b1.7.3**: 5 members, 16 distinct mods, 32 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Block.getTickRate` | override-never-called | 7 | 8 | 1.7.3 portalgun v5-root, ForceField 1-0 1-7-3 into mods folder, NetherCraftv1.9b - Server-Side |
| `Block.canGrow` | override-never-called | 6 | 14 | NetherCraftv1.9b - Server-Side, RedstoneLogicGates, flipflop 1-1 1-7-3 into mods folder |
| `Block.onDestroyedByExplosion` | override-never-called | 4 | 5 | NetherCraftv1.9b - Server-Side, ee-v3.53scok-ModEqEx3.53scok, industrialcraft v8.55 02-root |
| `Block.getHardness` | override-never-called | 2 | 4 | IronFence 1-1, melaphyre 1-4 1-7-3 into minecraft jar |
| `Block.applyVelocity` | call-to-stub | 1 | 1 | MC 1.7.3 Beta - Smart Moving 1.8-SmartMoving for ModLoader |

### P7 Item, armor, enchantment, potion and energy-item hooks

**1.7.10**: 58 members, 138 distinct mods, 823 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Item.getFontRenderer` | call-to-constant-stub | 47 | 100 | Aura Cascade, Automagy, BC Transport |
| `ISpecialArmor.getArmorDisplay` | override-never-called | 37 | 53 | Advanced Solar Panels, Blood Arsenal, Blood Magic: Alchemical Wizardry |
| `Item.getShareTag` | override-never-called | 24 | 57 | Actually Additions, Bagginses, Botany |
| `Item.setDamage` | override-never-called | 18 | 37 | Applied Energistics 2, BC Transport, Blood Arsenal |
| `Item.isValidArmor` | override-never-called | 18 | 28 | Chisel 2, CustomNPC+, Et Futurum Requiem |

**1.12.2**: 82 members, 184 distinct mods, 872 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Item.getFontRenderer` | call-to-constant-stub | 57 | 100 | /dank/null, Artisan Worktables, Astral Sorcery |
| `Item.getArmorModel` | override-never-called | 39 | 84 | Advanced Rocketry, Astral Sorcery, Botania |
| `CreativeTabs.getIcon` | override-never-called | 20 | 22 | Applied Energistics 2, Ceramics, Chisel |
| `Item.isBookEnchantable` | override-never-called | 19 | 38 | Applied Energistics 2, Balanced Clay Tools, BiblioCraft |
| `Item.hasCustomEntity` | override-never-called | 17 | 32 | Applied Energistics 2, Astral Sorcery, Backpacks! |

**1.6.4**: 27 members, 37 distinct mods, 136 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `ISpecialArmor.getArmorDisplay` | override-never-called | 9 | 13 | BetterStorage, IndustrialCraft 2, Logistics Pipes |
| `Item.isBookEnchantable` | override-never-called | 8 | 15 | Applied Energistics, Backpack, EnhancedPortals |
| `Item.getFontRenderer` | call-to-constant-stub | 8 | 12 | Arcane Scrolls, Binnie Core, Logistics Pipes |
| `Item.getShareTag` | override-never-called | 6 | 16 | Equivalent Exchange 3, Factorization Miscellaneous Nonsense, Logistics Pipes |
| `Item.isRepairable` | override-never-called | 5 | 13 | Applied Energistics, BetterStorage, Binnie Core |

**1.5.2**: 12 members, 16 distinct mods, 80 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Item.isRepairable` | override-never-called | 6 | 27 | Advanced Power Management, Binnie Core, DartCraft |
| `Item.getShareTag` | override-never-called | 6 | 20 | Advanced Power Management, DartCraft, Equivalent Exchange 3 |
| `Item.getShareTag` | call-to-constant-stub | 6 | 8 | Andrew2448's Modular Powersuits Addon, Binnie Core, DartCraft |
| `ISpecialArmor.getArmorDisplay` | override-never-called | 5 | 7 | DartCraft, IndustrialCraft 2, Logistics Pipes |
| `Item.getFontRenderer` | call-to-constant-stub | 3 | 3 | Binnie Core, Logistics Pipes, TConstruct Compat: MFR |

**1.4.7**: 8 members, 8 distinct mods, 51 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `ISpecialArmor.getArmorDisplay` | override-never-called | 5 | 29 | DivineRPG, Factorization Miscellaneous Nonsense, IndustrialCraft 2 |
| `Item.getShareTag` | override-never-called | 3 | 11 | Equivalent Exchange 3, Factorization Miscellaneous Nonsense, Logistics Pipes |
| `Item.isRepairable` | override-never-called | 1 | 6 | IndustrialCraft 2 |
| `Item.getSmeltingExperience` | override-never-called | 1 | 1 | Railcraft |
| `ItemMap.createMapDataPacket` | override-never-called | 1 | 1 | WR-CBE Addons |

**1.2.5**: 5 members, 4 distinct mods, 31 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Item.isRepairable` | override-never-called | 3 | 18 | Forestry for Minecraft, IndustrialCraft 2, mod_ThaumCraft |
| `Item.getShareTag` | call-to-constant-stub | 3 | 4 | Forestry for Minecraft, IndustrialCraft 2, mod_ThaumCraft |
| `Item.getShareTag` | override-never-called | 1 | 6 | Forestry for Minecraft |
| `ISpecialArmor.getArmorDisplay` | override-never-called | 1 | 2 | IndustrialCraft 2 |
| `ItemFood.setPotionEffect` | override-never-called | 1 | 1 | mod_BeachFloatHandler |

**b1.7.3**: 2 members, 2 distinct mods, 3 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `ItemStack.onRemoved` | call-to-stub | 1 | 2 | aether 1.7.3 v1.01-root |
| `ItemStack.bobbingAnimationTime` | field-read-never-updated | 1 | 1 | InvTweaks |

### P1 Entity, AI and pathing hooks the hosts never fire

**1.7.10**: 214 members, 122 distinct mods, 1982 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Entity.canTriggerWalking` | override-never-called | 56 | 197 | AdventOfAscension, Adventurer's Amulets, Apple&Milk&Tea! |
| `Entity.getShadowSize` | override-never-called | 45 | 132 | AdventOfAscension, Apple&Milk&Tea!, Blood Arsenal |
| `Entity.getCollisionBorderSize` | call-to-constant-stub | 29 | 55 | Apple&Milk&Tea!, Balkon's WeaponMod: Legacy, Boilerplate |
| `Entity.updateFallState` | override-never-called | 28 | 83 | AdventOfAscension, Adventurer's Amulets, BC Transport |
| `Entity.getBoundingBox` | override-never-called | 27 | 61 | Apple&Milk&Tea!, Aura Cascade, BC Transport |

**1.12.2**: 212 members, 160 distinct mods, 1487 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Entity.canTriggerWalking` | override-never-called | 35 | 62 | Advanced Rocketry, Astral Sorcery, BiblioCraft |
| `Entity.playStepSound` | override-never-called | 29 | 140 | Astral Sorcery, Blood Magic: Alchemical Wizardry, Chickens |
| `Entity.getPickedResult` | override-never-called | 20 | 33 | Astral Sorcery, Atlas Lib, Biomes O' Plenty |
| `DamageSource.getDeathMessage` | override-never-called | 20 | 25 | Actually Additions, Apotheosis, Blood Magic: Alchemical Wizardry |
| `Entity.canRiderInteract` | call-to-constant-stub | 20 | 23 | Champions, Charset, Epic Knights: Armor and Weapons |

**1.6.4**: 58 members, 28 distinct mods, 244 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Entity.getShadowSize` | override-never-called | 13 | 34 | Gany's Surface, IndustrialCraft 2, MFR Compat Forestry Trees |
| `Entity.canTriggerWalking` | override-never-called | 11 | 28 | IndustrialCraft 2, MFR Compat Forestry Trees, MachineMuse's Modular Powersuits |
| `EntityLivingBase.getDropItemId` | override-never-called | 8 | 32 | Biomes O' Plenty, MFR Compat Forestry Trees, Mariculture |
| `Entity.getCollisionBorderSize` | call-to-constant-stub | 7 | 10 | IndustrialCraft 2, MFR Compat Forestry Trees, MachineMuse's Modular Powersuits |
| `Entity.canAttackWithItem` | override-never-called | 6 | 14 | Gany's Surface, MFR Compat Forestry Trees, MachineMuse's Modular Powersuits |

**1.5.2**: 51 members, 12 distinct mods, 105 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Entity.getCollisionBorderSize` | call-to-constant-stub | 5 | 5 | IndustrialCraft 2, MachineMuse's Modular Powersuits, MineFactory Reloaded |
| `Entity.getShadowSize` | override-never-called | 4 | 11 | DartCraft, IndustrialCraft 2, Natura |
| `EntityLivingBase.getDropItemId` | override-never-called | 4 | 8 | DartCraft, MineFactory Reloaded, Natura |
| `Entity.canTriggerWalking` | override-never-called | 4 | 7 | IndustrialCraft 2, MachineMuse's Modular Powersuits, Natura |
| `Entity.getBoundingBox` | override-never-called | 3 | 7 | Factorization Miscellaneous Nonsense, Natura, TConstruct Compat: MFR |

**1.4.7**: 55 members, 11 distinct mods, 331 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Entity.canTriggerWalking` | override-never-called | 8 | 34 | DivineRPG, IndustrialCraft 2, MachineMuse's Modular Powersuits |
| `Entity.getShadowSize` | override-never-called | 6 | 29 | DivineRPG, IndustrialCraft 2, Nether Ores |
| `Entity.canAttackWithItem` | override-never-called | 3 | 17 | DivineRPG, MachineMuse's Modular Powersuits, Xeno's Reliquary |
| `Entity.getTexture` | override-never-called | 2 | 7 | BC Builders, DivineRPG |
| `EntityPlayer.isCurrentToolAdventureModeExempt` | call-to-constant-stub | 2 | 4 | BC Builders, IndustrialCraft 2 |

**1.2.5**: 43 members, 16 distinct mods, 212 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Entity.canTriggerWalking` | override-never-called | 10 | 27 | IndustrialCraft 2, mod_BeachFloatHandler, mod_ElementalCreepers |
| `EntityLivingBase.getDropItemId` | override-never-called | 8 | 43 | mod_BeachFloatHandler, mod_ElementalCreepers, mod_HeroesGuild |
| `Entity.getShadowSize` | override-never-called | 7 | 31 | IndustrialCraft 2, mod_BeachFloatHandler, mod_ObsidianIngots |
| `Entity.getBoundingBox` | override-never-called | 5 | 9 | mod_BeachFloatHandler, mod_PortalGun, mod_SdkFps |
| `Entity.getCollisionBox` | override-never-called | 5 | 9 | mod_BeachFloatHandler, mod_PortalGun, mod_SdkFps |

**b1.7.3**: 4 members, 8 distinct mods, 41 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `EntityModel.setAngles` | override-never-called | 5 | 34 | BabyAnimals, DrZharks MoCreatures Mod v2.12.2 1-MoCreatures, aether 1.7.3 v1.01-root |
| `Entity.read` | override-never-called | 2 | 3 | ClayMan, mod Zeppelin-client |
| `Entity.write` | override-never-called | 2 | 3 | ClayMan, mod Zeppelin-client |
| `Entity.isInFluid` | override-never-called | 1 | 1 | SAPI |

### P14 Other

**1.7.10**: 100 members, 85 distinct mods, 286 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `MinecraftForgeClient.getStencilBits` | call-to-constant-stub | 7 | 10 | CustomNPC+ DBC Addon, GTNH Lib, Modular UI 2 |
| `ForgeHooksClient.renderEntityItem` | call-to-constant-stub | 7 | 9 | Balkon's WeaponMod: Legacy, Botania, CustomNPC+ |
| `IResourcePack.getPackMetadata` | override-never-called | 6 | 8 | Balkon's WeaponMod: Legacy, Blood Arsenal, Et Futurum Requiem |
| `FillBucketEvent.result` | field-read-never-updated | 4 | 11 | CustomNPC+, JAOPCA, Lucraft: World |
| `MouseHelper.deltaX` | field-write-never-read | 4 | 4 | Matter Overdrive, Morph, Origin |

**1.12.2**: 208 members, 173 distinct mods, 915 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `PooledMutableBlockPos.release` | call-to-stub | 28 | 140 | Astral Sorcery, Biomes O' Plenty, Ender Utilities |
| `IChunkGenerator.generateStructures` | override-never-called | 28 | 42 | Advanced Rocketry, Aroma1997's Dimensional World, Biomes O' Plenty |
| `LoadingCallback.ticketsLoaded` | override-never-called | 24 | 24 | Advanced Rocketry, Applied Energistics 2, ChickenChunks |
| `ForgeEventFactory.onHoeUse` | call-to-constant-stub | 15 | 16 | Actually Additions, Draconic Evolution, Ender IO |
| `IRangedAttackMob.setSwingingArms` | override-never-called | 11 | 41 | EmberRoot Zoo, Ice and Fire, Mowzie's Mobs |

**1.6.4**: 25 members, 20 distinct mods, 80 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Pre.renderCape` | field-write-never-read | 7 | 7 | BetterStorage, Biomes O' Plenty, Gany's End |
| `PlayerOrderedLoadingCallback.playerTicketsLoaded` | override-never-called | 2 | 2 | ChickenChunks, Railcraft |
| `GetVillageBlockMeta.replacement` | field-write-never-read | 1 | 42 | Biomes O' Plenty |
| `Loader.getMCVersionString` | call-to-constant-stub | 1 | 5 | Equivalent Exchange 3 |
| `AxisAlignedBB.calculateXOffset` | override-never-called | 1 | 2 | Factorization Miscellaneous Nonsense |

**1.5.2**: 25 members, 14 distinct mods, 58 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `ILiquid.isMetaSensitive` | override-never-called | 4 | 6 | BC Builders, DartCraft, MineFactory Reloaded |
| `ILiquid.stillLiquidId` | override-never-called | 4 | 6 | BC Builders, DartCraft, MineFactory Reloaded |
| `ILiquid.stillLiquidMeta` | override-never-called | 4 | 6 | BC Builders, DartCraft, MineFactory Reloaded |
| `LiquidTank.fill` | override-never-called | 2 | 5 | BC Builders, Railcraft |
| `LiquidTank.drain` | override-never-called | 2 | 3 | BC Builders, Railcraft |

**1.4.7**: 24 members, 19 distinct mods, 132 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `MinecraftForgeClient.preloadTexture` | call-to-stub | 19 | 89 | BC Builders, ChickenChunks, DivineRPG |
| `Loader.getMCVersionString` | call-to-constant-stub | 2 | 5 | DivineRPG, Equivalent Exchange 3 |
| `LiquidTank.fill` | override-never-called | 2 | 4 | BC Builders, Railcraft |
| `PlayerOrderedLoadingCallback.playerTicketsLoaded` | override-never-called | 2 | 3 | ChickenChunks, Railcraft |
| `LiquidTank.drain` | override-never-called | 2 | 2 | BC Builders, Railcraft |

**1.2.5**: 30 members, 17 distinct mods, 76 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `MinecraftForgeClient.preloadTexture` | call-to-stub | 11 | 32 | Forestry for Minecraft, Logistics Pipes, mod_BeachFloatHandler |
| `MinecraftForge.versionDetect` | call-to-stub | 4 | 4 | Forestry for Minecraft, IndustrialCraft 2, mod_EE3 |
| `IShearable.isShearable` | override-never-called | 2 | 4 | mod_ThaumCraft, mod_TwilightForest |
| `IShearable.onSheared` | override-never-called | 2 | 4 | mod_ThaumCraft, mod_TwilightForest |
| `ISaveEventHandler.onChunkLoadData` | override-never-called | 2 | 2 | Forestry for Minecraft, Logistics Pipes |

**b1.7.3**: 55 members, 19 distinct mods, 135 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Feature.generate` | override-never-called | 6 | 24 | Millenaire0.9-millenaire, NetherCraftv1.9b - Server-Side, aether 1.7.3 v1.01-root |
| `LivingEntity.interpolateOnly` | field-read-never-updated | 5 | 9 | BabyAnimals, DrZharks MoCreatures Mod v2.12.2 1-MoCreatures, SAPI |
| `GL11.glClear` | call-to-stub | 3 | 7 | 1.7.3  Somnia, 1.7.3 ReiMinimap, aether 1.7.3 v1.01-root |
| `LivingEntity.killedByOtherEntity` | field-write-never-read | 2 | 13 | DrZharks MoCreatures Mod v2.12.2 1-MoCreatures, Millenaire0.9-millenaire |
| `LivingEntity.scoreAmount` | field-read-never-updated | 2 | 6 | DrZharks MoCreatures Mod v2.12.2 1-MoCreatures, battletowers-root |

### P9 GUI, input, audio and options (client)

**1.7.10**: 148 members, 139 distinct mods, 1461 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `GuiScreen.allowUserInput` | field-write-never-read | 23 | 41 | Advanced Solar Panels, AdventOfAscension, Antique Atlas |
| `PositionedSound.repeatDelay` | field-write-never-read | 17 | 42 | CustomNPC+, DeepResonance, Et Futurum Requiem |
| `PositionedSound.pitch` | field-write-never-read | 17 | 33 | CustomNPC+, CustomNPC+ DBC Addon, Draconic Evolution |
| `Minecraft.isRunningOnMac` | field-read-never-updated | 17 | 29 | AppleCore, Botania, CustomNPC+ |
| `PositionedSound.attenuationType` | field-write-never-read | 14 | 26 | CustomNPC+, DeepResonance, Et Futurum Requiem |

**1.12.2**: 155 members, 144 distinct mods, 658 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `GameSettings.guiScale` | vfield-write-dropped | 14 | 55 | Botania, Brandon's Core, CreativeCore |
| `GuiScreen.onResize` | override-never-called | 14 | 24 | Conquest Reforged, CraftPresence, Good Ol' Currency Mod |
| `GuiContainer.drawSlot` | override-never-called | 12 | 22 | Applied Energistics 2, Brandon's Core, Chisel |
| `GuiContainer.getGuiLeft` | override-never-called | 12 | 13 | Athenaeum, Decocraft, EnderCore |
| `Keyboard.isCreated` | call-to-constant-stub | 11 | 19 | CraftPresence, Cucumber, Cyclic |

**1.6.4**: 42 members, 25 distinct mods, 87 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `GuiScreen.allowUserInput` | field-write-never-read | 5 | 6 | CompactWindmills, EnderStorage, MFR Compat Forestry Trees |
| `Mouse.next` | call-to-constant-stub | 4 | 4 | Autoutils, Ender IO, Logistics Pipes |
| `GuiScreen.renderToolTip` | override-never-called | 3 | 3 | Applied Energistics, Remote IO, Tinkers' Construct |
| `Minecraft.running` | field-read-never-updated | 2 | 3 | Factorization Miscellaneous Nonsense, Logistics Pipes |
| `KeyBinding.pressed` | vfield-write-dropped | 2 | 3 | Factorization Miscellaneous Nonsense, OpenBlocks |

**1.5.2**: 26 members, 8 distinct mods, 45 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Minecraft.running` | field-read-never-updated | 2 | 3 | Factorization Miscellaneous Nonsense, Logistics Pipes |
| `GuiScreen.allowUserInput` | field-write-never-read | 2 | 2 | Charge Pads, EnderStorage |
| `PlayerControllerMP.mc` | field-read-never-updated | 1 | 11 | Factorization Miscellaneous Nonsense |
| `Minecraft.objectMouseOver` | field-write-never-read | 1 | 4 | Factorization Miscellaneous Nonsense |
| `PlayerControllerMP.updateController` | call-to-stub | 1 | 3 | MachineMuse's Modular Powersuits |

**1.4.7**: 15 members, 7 distinct mods, 20 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Minecraft.currentScreen` | field-write-never-read | 2 | 3 | ChickenChunks, WR-CBE Core |
| `Minecraft.objectMouseOver` | field-write-never-read | 1 | 4 | Factorization Miscellaneous Nonsense |
| `Minecraft.isGamePaused` | field-read-never-updated | 1 | 1 | Factorization Miscellaneous Nonsense |
| `Minecraft.running` | field-read-never-updated | 1 | 1 | Logistics Pipes |
| `KeyBinding.pressed` | vfield-write-dropped | 1 | 1 | Factorization Miscellaneous Nonsense |

**1.2.5**: 20 members, 7 distinct mods, 35 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Minecraft.isGamePaused` | field-read-never-updated | 2 | 7 | mod_BeachFloatHandler, mod_ThaumCraft |
| `Mouse.isInsideWindow` | call-to-constant-stub | 2 | 2 | mod_InvTweaks, mod_Somnia |
| `Minecraft.debug` | field-read-never-updated | 1 | 3 | mod_BeachFloatHandler |
| `Minecraft.running` | field-read-never-updated | 1 | 3 | mod_Somnia |
| `Minecraft.currentScreen` | field-write-never-read | 1 | 2 | mod_NotEnoughItems |

**b1.7.3**: 8 members, 4 distinct mods, 10 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Display.update` | call-to-stub | 2 | 2 | 1.7.3  Somnia, aether 1.7.3 v1.01-root |
| `Mouse.isInsideWindow` | call-to-constant-stub | 2 | 2 | 1.7.3  Somnia, InvTweaks |
| `Minecraft.focused` | field-read-never-updated | 1 | 1 | ee-v3.53scok-ModEqEx3.53scok |
| `Keyboard.create` | call-to-stub | 1 | 1 | InvTweaks |
| `Keyboard.destroy` | call-to-stub | 1 | 1 | InvTweaks |

### P11 World and server plumbing (entity lists, light, explosions, players)

**1.7.10**: 149 members, 114 distinct mods, 919 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `World.updateEntityWithOptionalForce` | call-to-stub | 28 | 61 | Applied Energistics 2, Blood Magic: Alchemical Wizardry, Brandon's Core |
| `ServerConfigurationManager.updateTimeAndWeatherForPlayer` | call-to-stub | 17 | 20 | Blood Magic: Alchemical Wizardry, Brandon's Core, CoFH Core |
| `WorldServer.resetUpdateEntityTick` | call-to-stub | 16 | 36 | Blood Magic: Alchemical Wizardry, CustomNPC+, DivineRPG |
| `ServerConfigurationManager.func_72375_a` | call-to-stub | 16 | 18 | Blood Magic: Alchemical Wizardry, Brandon's Core, CoFH Core |
| `World.getBlockDensity` | call-to-constant-stub | 15 | 25 | Apple&Milk&Tea!, Balkon's WeaponMod: Legacy, Extra Utilities |

**1.12.2**: 168 members, 139 distinct mods, 804 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `World.checkLight` | call-to-constant-stub | 33 | 64 | Applied Energistics 2, Blood Magic: Alchemical Wizardry, Botania |
| `World.updateEntityWithOptionalForce` | call-to-stub | 31 | 58 | Advanced Rocketry, Bed Patch, Blood Magic: Alchemical Wizardry |
| `World.checkLightFor` | call-to-constant-stub | 22 | 61 | Advanced Rocketry, CoFH Core, Ender IO |
| `World.setSkylightSubtracted` | call-to-stub | 15 | 36 | Ender IO, EvilCraft, Inventory Pets |
| `World.restoringBlockSnapshots` | field-read-never-updated | 15 | 21 | Charset, Dawn Of Time : Builder Edition, Extra Bit Manipulation |

**1.6.4**: 122 members, 20 distinct mods, 269 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Explosion.doExplosionA` | override-never-called | 5 | 5 | Gany's Nether, IndustrialCraft 2, Metallurgy 3 Core |
| `Explosion.doExplosionB` | call-to-stub | 5 | 5 | BC Builders, Gany's Nether, IndustrialCraft 2 |
| `WorldServer.resetUpdateEntityTick` | call-to-stub | 4 | 8 | EnhancedPortals, MFR Compat Forestry Trees, Thaumic Tinkerer |
| `World.addTileEntity` | call-to-stub | 4 | 7 | Applied Energistics, Forge Microblocks, MFR Compat Forestry Trees |
| `World.getBlockDensity` | call-to-constant-stub | 4 | 5 | MFR Compat Forestry Trees, Metallurgy 3 Core, Tinkers' Construct |

**1.5.2**: 13 members, 9 distinct mods, 16 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Explosion.doExplosionB` | call-to-stub | 3 | 3 | BC Builders, IndustrialCraft 2, MiscPeripherals |
| `ServerConfigurationManager.func_72375_a` | call-to-stub | 1 | 2 | Factorization Miscellaneous Nonsense |
| `Explosion.doExplosionA` | override-never-called | 1 | 1 | IndustrialCraft 2 |
| `World.extendedLevelsInChunkCache` | override-never-called | 1 | 1 | MachineMuse's Modular Powersuits |
| `WorldProviderHell.canRespawnHere` | override-never-called | 1 | 1 | Natura |

**1.4.7**: 14 members, 6 distinct mods, 60 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `World.getBlockDensity` | call-to-constant-stub | 2 | 2 | IndustrialCraft 2, Xeno's Reliquary |
| `World.editingBlocks` | field-write-never-read | 1 | 42 | DivineRPG |
| `World.destroyBlockInWorldPartially` | call-to-stub | 1 | 3 | Tubestuff |
| `World.scheduledUpdatesAreImmediate` | field-write-never-read | 1 | 2 | DivineRPG |
| `ServerConfigurationManager.func_72375_a` | call-to-stub | 1 | 2 | Factorization Miscellaneous Nonsense |

**1.2.5**: 27 members, 14 distinct mods, 132 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `World.getBlockDensity` | call-to-constant-stub | 5 | 7 | IndustrialCraft 2, mod_ElementalCreepers, mod_ObsidianIngots |
| `World.editingBlocks` | field-write-never-read | 3 | 16 | mod_BeachFloatHandler, mod_MagicWands, mod_TwilightForest |
| `World.lastLightningBolt` | field-read-never-updated | 3 | 6 | IndustrialCraft 2, mod_ReiMinimap, mod_TwilightForest |
| `MinecraftServer.serverConfigManager` | field-read-never-updated | 2 | 59 | IndustrialCraft 2, mod_PortalGun |
| `World.chunkProvider` | field-read-never-updated | 2 | 5 | mod_PortalGun, mod_ThaumCraft |

**b1.7.3**: 4 members, 4 distinct mods, 12 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `World.setBlocksDirty` | call-to-stub | 2 | 8 | 1.7.3 portalgun v5-root, industrialcraft v8.55 02-root |
| `World.ambientDarkness` | field-read-never-updated | 2 | 2 | 1.7.3 ReiMinimap, mod Zeppelin-client |
| `World.method_1781` | override-never-called | 1 | 1 | mod Zeppelin-client |
| `World.setBlocksDirty` | override-never-called | 1 | 1 | mod Zeppelin-client |

### P4 Entity, living and player fields (animation, movement, riding)

**1.7.10**: 146 members, 126 distinct mods, 3079 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Entity.preventEntitySpawning` | field-write-never-read | 38 | 84 | Apple&Milk&Tea!, BC Transport, Balkon's WeaponMod: Legacy |
| `Entity.chunkCoordZ` | field-read-never-updated | 22 | 98 | Applied Energistics 2, Brandon's Core, Distant Horizons |
| `Entity.chunkCoordX` | field-read-never-updated | 22 | 96 | Applied Energistics 2, Brandon's Core, Distant Horizons |
| `Entity.ridingEntity` | field-write-never-read | 21 | 45 | AdventOfAscension, Apple&Milk&Tea!, Botania |
| `Entity.riddenByEntity` | field-write-never-read | 21 | 38 | Apple&Milk&Tea!, Balkon's WeaponMod: Legacy, Botania |

**1.12.2**: 81 members, 96 distinct mods, 327 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Entity.preventEntitySpawning` | field-write-never-read | 22 | 28 | Biomes O' Plenty, CreativeCore, Draconic Evolution |
| `Entity.forceSpawn` | field-write-never-read | 13 | 16 | Advanced Rocketry, Blood Magic: Alchemical Wizardry, Cyclic |
| `EntityPlayer.eyeHeight` | vfield-write-dropped | 10 | 17 | Angel of Vengeance, ArtemisLib, Cyberware |
| `Entity.collided` | vfield-write-dropped | 9 | 20 | Embers, Funky Locomotion, Future MC |
| `EntityXPOrb.delayBeforeCanPickup` | vfield-write-dropped | 7 | 8 | Clumps, Cyclic, Future MC |

**1.6.4**: 38 members, 27 distinct mods, 117 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Entity.preventEntitySpawning` | field-write-never-read | 8 | 17 | Agriculture, BC Builders, IndustrialCraft 2 |
| `Entity.riddenByEntity` | field-write-never-read | 6 | 8 | IndustrialCraft 2, Mariculture, Railcraft |
| `Entity.chunkCoordX` | field-read-never-updated | 5 | 7 | Applied Energistics, EnhancedPortals, Railcraft |
| `Entity.chunkCoordZ` | field-read-never-updated | 5 | 7 | Applied Energistics, EnhancedPortals, Railcraft |
| `Entity.ridingEntity` | field-write-never-read | 4 | 5 | Railcraft, Thaumic Tinkerer, Tinkers' Construct |

**1.5.2**: 28 members, 12 distinct mods, 60 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Entity.preventEntitySpawning` | field-write-never-read | 4 | 10 | BC Builders, IndustrialCraft 2, Natura |
| `Entity.riddenByEntity` | field-write-never-read | 4 | 7 | IndustrialCraft 2, Natura, Railcraft |
| `Entity.ridingEntity` | field-write-never-read | 3 | 3 | DartCraft, Railcraft, TConstruct Compat: MFR |
| `EntityPlayer.cameraYaw` | field-read-never-updated | 2 | 3 | MineFactory Reloaded, TConstruct Compat: MFR |
| `Entity.myEntitySize` | field-write-never-read | 1 | 6 | TConstruct Compat: MFR |

**1.4.7**: 16 members, 10 distinct mods, 48 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Entity.preventEntitySpawning` | field-write-never-read | 5 | 7 | BC Builders, ExtrabiomesXL, IndustrialCraft 2 |
| `Entity.chunkCoordX` | field-read-never-updated | 2 | 3 | Railcraft, WR-CBE Addons |
| `Entity.chunkCoordZ` | field-read-never-updated | 2 | 3 | Railcraft, WR-CBE Addons |
| `Entity.field_70135_K` | field-write-never-read | 1 | 16 | DivineRPG |
| `EntityLivingBase.prevLimbSwingAmount` | field-write-never-read | 1 | 4 | DivineRPG |

**1.2.5**: 35 members, 18 distinct mods, 180 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Entity.preventEntitySpawning` | field-write-never-read | 8 | 20 | IndustrialCraft 2, mod_BeachFloatHandler, mod_BuildCraftCore |
| `EntityLivingBase.revengeTimer` | field-write-never-read | 3 | 17 | mod_BeachFloatHandler, mod_ThaumCraft, mod_sucker |
| `EntityPlayer.foodStats` | field-read-never-updated | 3 | 10 | mod_BeachFloatHandler, mod_HeroesGuild, mod_NotEnoughItems |
| `EntityPlayer.sleeping` | field-read-never-updated | 3 | 6 | mod_SmartMoving, mod_SmartMovingMp, mod_sucker |
| `Entity.riddenByEntity` | field-write-never-read | 3 | 6 | mod_BeachFloatHandler, mod_SdkFps, mod_ThaumCraft |

**b1.7.3**: 15 members, 10 distinct mods, 75 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Entity.lastTickX` | field-write-never-read | 5 | 17 | 1.7.3 portalgun v5-root, BabyAnimals, NetherCraftv1.9b - Server-Side |
| `Entity.lastTickY` | field-write-never-read | 5 | 17 | 1.7.3 portalgun v5-root, BabyAnimals, NetherCraftv1.9b - Server-Side |
| `Entity.lastTickZ` | field-write-never-read | 5 | 17 | 1.7.3 portalgun v5-root, BabyAnimals, NetherCraftv1.9b - Server-Side |
| `Entity.ignoreFrustumCull` | field-write-never-read | 2 | 7 | 1.7.3 portalgun v5-root, aether 1.7.3 v1.01-root |
| `Entity.skinUrl` | field-read-never-updated | 2 | 5 | DrZharks MoCreatures Mod v2.12.2 1-MoCreatures, mod Fossil |

### P8 Tile entity, world-view, container and packet plumbing

**1.7.10**: 61 members, 66 distinct mods, 233 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Container.putStackInSlot` | override-never-called | 23 | 25 | AgriCraft, Applied Energistics 2, Big Reactors |
| `Container.putStacksInSlots` | override-never-called | 17 | 19 | Applied Energistics 2, Botania, Botany |
| `Slot.onCrafting` | override-never-called | 14 | 22 | Applied Energistics 2, Ender IO, FiskTag |
| `Container.retrySlotClick` | override-never-called | 13 | 22 | Blue Power, Ewy's Workshop, Extra Cells 2 |
| `Container.getSlotFromInventory` | override-never-called | 7 | 7 | Ender IO, Ewy's Workshop, GregTech |

**1.12.2**: 86 members, 161 distinct mods, 1100 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `IUnlistedProperty.getType` | override-never-called | 71 | 152 | AE2 Stuff Unofficial, Actually Additions, Applied Energistics 2 |
| `IUnlistedProperty.getName` | override-never-called | 71 | 138 | AE2 Stuff Unofficial, Actually Additions, Applied Energistics 2 |
| `IWorldEventListener.markBlockRangeForRenderUpdate` | override-never-called | 28 | 30 | Astral Sorcery, BuildCraft Compat, Charset |
| `IWorldEventListener.broadcastSound` | override-never-called | 28 | 29 | Astral Sorcery, BuildCraft Compat, Charset |
| `IWorldEventListener.notifyLightSet` | override-never-called | 28 | 29 | Astral Sorcery, BuildCraft Compat, Charset |

**1.6.4**: 35 members, 31 distinct mods, 164 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Packet.isChunkDataPacket` | field-write-never-read | 17 | 73 | Agriculture, Applied Energistics, BC Builders |
| `Slot.onCrafting` | override-never-called | 8 | 12 | Advanced Genetics, Applied Energistics, BetterChests |
| `Container.retrySlotClick` | override-never-called | 6 | 7 | ExtraCells, Factorization Miscellaneous Nonsense, Logistics Pipes |
| `Container.putStackInSlot` | override-never-called | 6 | 6 | Big Reactors, Binnie Core, Ender IO |
| `Container.getSlotFromInventory` | override-never-called | 3 | 3 | Applied Energistics, Ender IO, Logistics Pipes |

**1.5.2**: 19 members, 14 distinct mods, 64 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Packet.isChunkDataPacket` | field-write-never-read | 11 | 25 | Advanced Power Management, BC Builders, Binnie Core |
| `Container.putStackInSlot` | override-never-called | 5 | 5 | Binnie Core, DartCraft, Factorization Miscellaneous Nonsense |
| `Container.putStacksInSlots` | override-never-called | 3 | 3 | Binnie Core, DartCraft, Factorization Miscellaneous Nonsense |
| `Container.retrySlotClick` | override-never-called | 2 | 12 | DartCraft, Logistics Pipes |
| `TileEntity.addInfoToCrashReport` | override-never-called | 1 | 4 | Logistics Pipes |

**1.4.7**: 19 members, 9 distinct mods, 48 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Packet.isChunkDataPacket` | field-write-never-read | 6 | 18 | BC Builders, Equivalent Exchange 3, Immibis Core |
| `Container.putStackInSlot` | override-never-called | 3 | 3 | BC Builders, Factorization Miscellaneous Nonsense, Logistics Pipes |
| `TileEntityFurnace.getBurnTimeRemainingScaled` | override-never-called | 1 | 5 | DivineRPG |
| `TileEntityFurnace.getCookProgressScaled` | override-never-called | 1 | 5 | DivineRPG |
| `TileEntityMobSpawner.setMobID` | override-never-called | 1 | 3 | DivineRPG |

**1.2.5**: 11 members, 9 distinct mods, 32 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Packet.isChunkDataPacket` | field-write-never-read | 6 | 15 | Forestry for Minecraft, IndustrialCraft 2, Logistics Pipes |
| `TileEntityChest.prevLidAngle` | field-read-never-updated | 1 | 6 | mod_BeachFloatHandler |
| `TileEntityChest.lidAngle` | field-read-never-updated | 1 | 3 | mod_BeachFloatHandler |
| `Container.putStackInSlot` | override-never-called | 1 | 1 | mod_NotEnoughItems |
| `Container.retrySlotClick` | override-never-called | 1 | 1 | mod_BeachFloatHandler |

**b1.7.3**: 7 members, 4 distinct mods, 36 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Packet230ModLoader.modId` | field-write-never-read | 2 | 8 | 1.7.3 portalgun v5-root, BlockHelper-1.0.0-b1.7.3-server |
| `Packet230ModLoader.dataString` | field-write-never-read | 1 | 10 | 1.7.3 portalgun v5-root |
| `Packet230ModLoader.dataFloat` | field-write-never-read | 1 | 8 | 1.7.3 portalgun v5-root |
| `Packet.worldPacket` | field-write-never-read | 1 | 6 | 1.7.3 portalgun v5-root |
| `Slot.getBackgroundTextureId` | override-never-called | 1 | 2 | Millenaire0.9-millenaire |

### P3 Render-state fields, lightmap/AO and renderer stubs (client)

**1.7.10**: 169 members, 114 distinct mods, 1801 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `EntityRenderer.disableLightmap` | call-to-stub | 19 | 60 | Aura Cascade, CoFH Core, CustomNPC+ |
| `EntityRenderer.enableLightmap` | call-to-stub | 18 | 51 | Aura Cascade, CoFH Core, Curvy Pipes |
| `RenderItem.shouldSpreadItems` | override-never-called | 15 | 32 | BC Transport, BiblioCraft, Botany |
| `EntityRenderer.setupOverlayRendering` | call-to-stub | 13 | 26 | Flan's Mod, ForeverLoveSword, FoxLib |
| `RenderBlocks.brightnessBottomLeft` | field-read-never-updated | 12 | 58 | Campfire Backport, Chance Cubes, Chisel 2 |

**1.12.2**: 111 members, 114 distinct mods, 681 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `EntityRenderer.setupFogColor` | call-to-stub | 22 | 81 | Armored Arms, AzureLib, Botania |
| `VertexBuffer.bindBuffer` | call-to-stub | 17 | 32 | Astral Sorcery, Botania, BuildCraft Compat |
| `OpenGlHelper.useVbo` | call-to-constant-stub | 15 | 45 | Astral Sorcery, Botania, BuildCraft Compat |
| `EntityRenderer.setupOverlayRendering` | call-to-stub | 15 | 29 | Angel of Vengeance, Gnetum, HammerLib |
| `OpenGlHelper.isFramebufferEnabled` | call-to-constant-stub | 14 | 29 | Advancement Plaques, Gnetum, GregTech |

**1.6.4**: 62 members, 26 distinct mods, 288 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `RenderItem.shouldSpreadItems` | override-never-called | 6 | 7 | Applied Energistics, BC Builders, Logistics Pipes |
| `RenderBlocks.brightnessBottomLeft` | field-read-never-updated | 3 | 12 | Chisel, Ender IO, OpenMods |
| `RenderBlocks.brightnessBottomRight` | field-read-never-updated | 3 | 12 | Chisel, Ender IO, OpenMods |
| `RenderBlocks.brightnessTopLeft` | field-read-never-updated | 3 | 12 | Chisel, Ender IO, OpenMods |
| `RenderBlocks.brightnessTopRight` | field-read-never-updated | 3 | 12 | Chisel, Ender IO, OpenMods |

**1.5.2**: 20 members, 10 distinct mods, 36 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `ActiveRenderInfo.objectY` | field-read-never-updated | 2 | 6 | CoFHCore, EnderStorage |
| `Render.shadowOpaque` | field-write-never-read | 2 | 5 | DartCraft, TConstruct Compat: MFR |
| `RenderItem.shouldSpreadItems` | override-never-called | 2 | 2 | BC Builders, Logistics Pipes |
| `ActiveRenderInfo.objectX` | field-read-never-updated | 2 | 2 | CoFHCore, EnderStorage |
| `ActiveRenderInfo.objectZ` | field-read-never-updated | 2 | 2 | CoFHCore, EnderStorage |

**1.4.7**: 15 members, 9 distinct mods, 41 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `TextureFX.anaglyphEnabled` | field-read-never-updated | 5 | 10 | BC Builders, Equivalent Exchange 3, IndustrialCraft 2 |
| `TextureFX.tileSize` | field-write-never-read | 3 | 4 | BC Builders, Equivalent Exchange 3, Logistics Pipes |
| `RenderGlobal.doSpawnParticle` | call-to-constant-stub | 1 | 10 | Xeno's Reliquary |
| `ActiveRenderInfo.objectY` | field-read-never-updated | 1 | 3 | Tubestuff |
| `ColorizerFoliage.getFoliageColorBirch` | call-to-constant-stub | 1 | 3 | IndustrialCraft 2 |

**1.2.5**: 24 members, 13 distinct mods, 129 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `TextureFX.anaglyphEnabled` | field-read-never-updated | 7 | 17 | Forestry for Minecraft, mod_BeachFloatHandler, mod_BuildCraftCore |
| `RendererLivingEntity.getColorMultiplier` | override-never-called | 3 | 8 | mod_BeachFloatHandler, mod_ElementalCreepers, mod_ThaumCraft |
| `RendererLivingEntity.inheritRenderPass` | override-never-called | 3 | 8 | mod_BeachFloatHandler, mod_ElementalCreepers, mod_ThaumCraft |
| `RenderPlayer.renderSpecials` | override-never-called | 3 | 3 | mod_BeachFloatHandler, mod_SmartMoving, mod_SmartMovingMp |
| `RenderPlayer.rotatePlayer` | override-never-called | 3 | 3 | mod_BeachFloatHandler, mod_SmartMoving, mod_SmartMovingMp |

**b1.7.3**: 2 members, 1 distinct mods, 2 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `ModelPart.renderForceTransform` | override-never-called | 1 | 1 | MC 1.7.3 Beta - Smart Moving 1.8-SmartMoving for ModLoader |
| `ModelPart.hidden` | field-read-never-updated | 1 | 1 | MC 1.7.3 Beta - Smart Moving 1.8-SmartMoving for ModLoader |

### P5 World storage, chunk providers, teleporters, dimensions, biomes

**1.7.10**: 113 members, 77 distinct mods, 2393 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `IChunkProvider.recreateStructures` | override-never-called | 33 | 88 | AI Improvements, AdventOfAscension, Biomes O' Plenty |
| `IChunkProvider.findClosestStructure` | override-never-called | 32 | 80 | AI Improvements, AdventOfAscension, Biomes O' Plenty |
| `WorldProvider.canRespawnHere` | override-never-called | 23 | 72 | AdventOfAscension, Applied Energistics 2, Aroma1997's Dimensional World |
| `Teleporter.makePortal` | override-never-called | 22 | 48 | AdventOfAscension, Applied Energistics 2, Aroma1997's Dimensional World |
| `Teleporter.placeInExistingPortal` | override-never-called | 20 | 45 | AdventOfAscension, Applied Energistics 2, Aroma1997's Dimensional World |

**1.12.2**: 175 members, 91 distinct mods, 688 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Chunk.isEmpty` | call-to-constant-stub | 18 | 49 | Astral Sorcery, CodeChicken Lib, Extra Utilities 2 |
| `WorldProvider.calculateCelestialAngle` | override-never-called | 18 | 22 | Advanced Rocketry, Applied Energistics 2, Aroma1997's Dimensional World |
| `IChunkProvider.tick` | override-never-called | 11 | 13 | Advanced Rocketry, BuildCraft Compat, Compact Machines 3 |
| `WorldProvider.calcSunriseSunsetColors` | override-never-called | 11 | 12 | Advanced Rocketry, Applied Energistics 2, Extra Utilities 2 |
| `IChunkProvider.isChunkGeneratedAt` | override-never-called | 11 | 11 | Advanced Rocketry, BuildCraft Compat, Compact Machines 3 |

**1.6.4**: 40 members, 17 distinct mods, 132 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `IChunkProvider.findClosestStructure` | override-never-called | 9 | 12 | Alternate Terrain Generation, Applied Energistics, Biomes O' Plenty |
| `IChunkProvider.recreateStructures` | override-never-called | 8 | 11 | Alternate Terrain Generation, Biomes O' Plenty, Factorization Miscellaneous Nonsense |
| `Teleporter.makePortal` | override-never-called | 7 | 7 | Applied Energistics, Biomes O' Plenty, Modular Powersuits Addon |
| `Teleporter.placeInExistingPortal` | override-never-called | 7 | 7 | Applied Energistics, Biomes O' Plenty, Modular Powersuits Addon |
| `WorldChunkManager.findBiomePosition` | override-never-called | 6 | 8 | Alternate Terrain Generation, Biomes O' Plenty, Natura |

**1.5.2**: 13 members, 5 distinct mods, 23 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `IChunkProvider.findClosestStructure` | override-never-called | 4 | 4 | Factorization Miscellaneous Nonsense, MachineMuse's Modular Powersuits, Natura |
| `IChunkProvider.recreateStructures` | override-never-called | 4 | 4 | Factorization Miscellaneous Nonsense, MachineMuse's Modular Powersuits, Natura |
| `WorldProvider.canRespawnHere` | override-never-called | 2 | 2 | Factorization Miscellaneous Nonsense, TConstruct Compat: MFR |
| `WorldChunkManager.findBiomePosition` | override-never-called | 2 | 2 | Natura, TConstruct Compat: MFR |
| `WorldChunkManager.getRainfall` | override-never-called | 2 | 2 | Natura, TConstruct Compat: MFR |

**1.4.7**: 19 members, 4 distinct mods, 95 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `IChunkProvider.findClosestStructure` | override-never-called | 3 | 10 | DivineRPG, Factorization Miscellaneous Nonsense, MiscPeripherals |
| `IChunkProvider.recreateStructures` | override-never-called | 3 | 6 | DivineRPG, Factorization Miscellaneous Nonsense, MiscPeripherals |
| `WorldProvider.canRespawnHere` | override-never-called | 2 | 9 | DivineRPG, Factorization Miscellaneous Nonsense |
| `WorldProvider.getDepartMessage` | override-never-called | 2 | 9 | DivineRPG, Factorization Miscellaneous Nonsense |
| `WorldProvider.getWelcomeMessage` | override-never-called | 2 | 9 | DivineRPG, Factorization Miscellaneous Nonsense |

**1.2.5**: 40 members, 4 distinct mods, 59 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `WorldChunkManager.cleanupCache` | override-never-called | 3 | 3 | mod_BeachFloatHandler, mod_TwilightForest, mod_Zeppelin |
| `WorldChunkManager.findBiomePosition` | override-never-called | 3 | 3 | mod_BeachFloatHandler, mod_TwilightForest, mod_Zeppelin |
| `WorldChunkManager.getBiomesToSpawnIn` | override-never-called | 3 | 3 | mod_BeachFloatHandler, mod_TwilightForest, mod_Zeppelin |
| `WorldChunkManager.getRainfall` | override-never-called | 3 | 3 | mod_BeachFloatHandler, mod_TwilightForest, mod_Zeppelin |
| `WorldChunkManager.getTemperatures` | override-never-called | 3 | 3 | mod_BeachFloatHandler, mod_TwilightForest, mod_Zeppelin |

### P10 NEI and JEI API stubs

**1.7.10**: 81 members, 64 distinct mods, 771 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `API.registerGuiOverlayHandler` | call-to-stub | 23 | 36 | AE2 Stuff, Actually Additions, Automagy |
| `API.registerGuiOverlay` | call-to-stub | 19 | 37 | Actually Additions, Apple&Milk&Tea!, Automagy |
| `TemplateRecipeHandler.handleItemTooltip` | override-never-called | 15 | 34 | BuildCraft Compat, Campfire Backport, Ender IO |
| `GuiCraftingRecipe.openRecipeGui` | call-to-constant-stub | 14 | 34 | AE2 Stuff, BuildCraft Compat, Campfire Backport |
| `IContainerTooltipHandler.handleItemTooltip` | override-never-called | 13 | 14 | AE2 Stuff, Applied Energistics 2, Blue Power |

**1.12.2**: 31 members, 85 distinct mods, 261 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `IRecipeTransferRegistry.addRecipeTransferHandler` | call-to-stub | 33 | 76 | AE2 Fluid Crafting, Applied Energistics 2, Artisan Worktables |
| `IRecipeWrapper.handleClick` | override-never-called | 26 | 58 | Actually Additions, Astral Sorcery, Bonsai Trees |
| `IModRegistry.addGhostIngredientHandler` | call-to-stub | 14 | 17 | Ender IO, FTB Library, GregTech |
| `IDrawable.draw` | override-never-called | 12 | 17 | Advanced Rocketry, Extra Bit Manipulation, Extra Utilities 2 |
| `IModRegistry.addRecipeRegistryPlugin` | call-to-stub | 12 | 13 | AE2 Fluid Crafting, Applied Energistics 2, Binnie Core |

**1.6.4**: 38 members, 17 distinct mods, 286 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `API.registerGuiOverlayHandler` | call-to-stub | 8 | 22 | Gany's Surface, Logistics Pipes, NEI Addons |
| `API.registerGuiOverlay` | call-to-stub | 8 | 18 | Gany's Surface, IndustrialCraft 2, Logistics Pipes |
| `TemplateRecipeHandler.handleItemTooltip` | override-never-called | 6 | 14 | Ender IO, Factorization Miscellaneous Nonsense, GenDustry |
| `TemplateRecipeHandler.hasOverlay` | override-never-called | 5 | 16 | Applied Energistics, GenDustry, IndustrialCraft 2 |
| `API.addSetRange` | call-to-stub | 4 | 77 | Forge Microblocks, IndustrialCraft 2, Logistics Pipes |

**1.5.2**: 32 members, 11 distinct mods, 181 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `API.addSetRange` | call-to-stub | 6 | 82 | Charge Pads, IndustrialCraft 2, Logistics Pipes |
| `API.registerGuiOverlay` | call-to-stub | 4 | 10 | IndustrialCraft 2, NEI Addons, NEI Plugins |
| `API.registerGuiOverlayHandler` | call-to-stub | 4 | 8 | DartCraft, Logistics Pipes, NEI Addons |
| `TemplateRecipeHandler.hasOverlay` | override-never-called | 3 | 12 | IndustrialCraft 2, Logistics Pipes, NEI Plugins |
| `TemplateRecipeHandler.handleItemTooltip` | override-never-called | 3 | 7 | Factorization Miscellaneous Nonsense, IndustrialCraft 2, NEI Plugins |

**1.4.7**: 22 members, 9 distinct mods, 127 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `API.addSetRange` | call-to-stub | 6 | 63 | IndustrialCraft 2, Logistics Pipes, Minefactory Reloaded |
| `TemplateRecipeHandler.hasOverlay` | override-never-called | 3 | 10 | IndustrialCraft 2, Logistics Pipes, NEI Plugins |
| `TemplateRecipeHandler.handleItemTooltip` | override-never-called | 3 | 8 | Factorization Miscellaneous Nonsense, IndustrialCraft 2, NEI Plugins |
| `IContainerTooltipHandler.handleTooltipFirst` | override-never-called | 3 | 3 | IndustrialCraft 2, Logistics Pipes, NEI Plugins |
| `API.setMaxDamageException` | call-to-stub | 2 | 5 | NEI Plugins, WR-CBE Addons |

**1.2.5**: 1 members, 1 distinct mods, 1 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `SubSetRangeTag.saveTag` | field-write-never-read | 1 | 1 | mod_NotEnoughItems |

### P6 Fluid tank and liquid interfaces

**1.7.10**: 10 members, 40 distinct mods, 139 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `IFluidTank.getFluidAmount` | override-never-called | 19 | 32 | BD Lib, Blood Arsenal, Blood Magic: Alchemical Wizardry |
| `IFluidTank.getInfo` | override-never-called | 19 | 30 | BD Lib, Blood Arsenal, Blood Magic: Alchemical Wizardry |
| `Fluid.getColor` | call-to-constant-stub | 14 | 42 | BD Lib, Carbon Config Library, Ex Astris |
| `Fluid.getSpriteNumber` | call-to-constant-stub | 8 | 15 | Apple&Milk&Tea!, CoFH Core, EnderTech |
| `IFluidBlock.getFilledPercentage` | override-never-called | 4 | 6 | Engineer's Toolbox, TerraFirmaCraft, Witchery |

**1.12.2**: 12 members, 50 distinct mods, 233 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `IFluidTank.getFluidAmount` | override-never-called | 29 | 38 | ArchitectureCraft, Astral Sorcery, BD Lib |
| `IFluidTank.getInfo` | override-never-called | 29 | 38 | ArchitectureCraft, Astral Sorcery, BD Lib |
| `IFluidTankProperties.canDrain` | override-never-called | 26 | 35 | Applied Energistics 2, Astral Sorcery, BD Lib |
| `IFluidTankProperties.canDrainFluidType` | override-never-called | 26 | 35 | Applied Energistics 2, Astral Sorcery, BD Lib |
| `IFluidTankProperties.canFill` | override-never-called | 26 | 35 | Applied Energistics 2, Astral Sorcery, BD Lib |

**1.6.4**: 7 members, 12 distinct mods, 33 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `Fluid.getColor` | call-to-constant-stub | 4 | 9 | Binnie Core, EnhancedPortals, Logistics Pipes |
| `IFluidTank.getFluidAmount` | override-never-called | 4 | 7 | CoFH Core, Ender IO, Mariculture |
| `IFluidTank.getInfo` | override-never-called | 4 | 7 | CoFH Core, Ender IO, Mariculture |
| `Fluid.getSpriteNumber` | call-to-constant-stub | 3 | 5 | Calclavia, Logistics Pipes, MFR Compat Forestry Trees |
| `FluidTank.tile` | field-write-never-read | 2 | 2 | BC Builders, Railcraft |

**1.5.2**: 6 members, 16 distinct mods, 263 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `ITankContainer.fill` | override-never-called | 14 | 76 | BC Builders, Binnie Core, DartCraft |
| `ITankContainer.getTank` | override-never-called | 14 | 75 | BC Builders, Binnie Core, DartCraft |
| `ITankContainer.drain` | override-never-called | 14 | 74 | BC Builders, Binnie Core, DartCraft |
| `ILiquidTank.fill` | override-never-called | 6 | 14 | CoFHCore, DartCraft, MiscPeripherals |
| `ILiquidTank.drain` | override-never-called | 6 | 12 | CoFHCore, DartCraft, MiscPeripherals |

**1.4.7**: 6 members, 10 distinct mods, 161 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `ITankContainer.fill` | override-never-called | 9 | 48 | BC Builders, EnderStorage, Factorization Miscellaneous Nonsense |
| `ITankContainer.getTank` | override-never-called | 9 | 47 | BC Builders, EnderStorage, Factorization Miscellaneous Nonsense |
| `ITankContainer.drain` | override-never-called | 9 | 46 | BC Builders, EnderStorage, Factorization Miscellaneous Nonsense |
| `ILiquidTank.fill` | override-never-called | 3 | 8 | MiscPeripherals, Railcraft, Tubestuff |
| `ILiquidTank.drain` | override-never-called | 3 | 6 | MiscPeripherals, Railcraft, Tubestuff |

### P13 FML and Forge plumbing (loading, registries, events, crash, reflection targets)

**1.7.10**: 22 members, 40 distinct mods, 60 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `FMLClientHandler.hasOptifine` | call-to-constant-stub | 13 | 15 | Carpenter's Blocks, Default Keyconfig, Ender IO |
| `FMLCommonHandler.getModName` | call-to-constant-stub | 6 | 6 | ChickenChunks, Customizable Player Models, Ender IO |
| `DummyModContainer.getDisplayVersion` | override-never-called | 3 | 3 | Applied Energistics 2, Thaumic Energistics, Thaumic Tinkerer |
| `GL11Guard.glPopClientAttrib` | call-to-stub | 3 | 3 | Modular UI 2, OpenComputers, UniversalModCore |
| `GL11Guard.glPushClientAttrib` | call-to-stub | 3 | 3 | Modular UI 2, OpenComputers, UniversalModCore |

**1.12.2**: 26 members, 60 distinct mods, 158 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `FMLClientHandler.hasOptifine` | call-to-constant-stub | 24 | 54 | Applied Energistics 2, CTM, Chisels & Bits |
| `FMLLaunchHandler.isDeobfuscatedEnvironment` | call-to-constant-stub | 15 | 45 | Actually Additions, Baubley Elytra, Dynamic Surroundings |
| `ForgeVersion.getVersion` | call-to-constant-stub | 6 | 13 | Advanced Rocketry, Custom Main Menu, Ears |
| `FMLCommonHandler.getModName` | call-to-constant-stub | 3 | 3 | Customizable Player Models, Ender IO, Forge Microblocks |
| `ForgeVersion.getBuildVersion` | call-to-constant-stub | 2 | 4 | RandomTweaks, Wynntils |

**1.6.4**: 8 members, 8 distinct mods, 14 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `DummyModContainer.getDisplayVersion` | override-never-called | 3 | 3 | Applied Energistics, Switches, Tinkers' Construct |
| `FMLCommonHandler.getModName` | call-to-constant-stub | 3 | 3 | ChickenChunks, Forge Microblocks, Logistics Pipes |
| `ForgeVersion.getBuildVersion` | call-to-constant-stub | 2 | 3 | Factorization Miscellaneous Nonsense, IndustrialCraft 2 |
| `NBTTagCompound.tagMap` | field-write-never-read | 1 | 1 | Logistics Pipes |
| `FMLClientHandler.hasOptifine` | call-to-constant-stub | 1 | 1 | Tinkers' Construct |

**1.5.2**: 7 members, 3 distinct mods, 7 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `GL11Guard.glPopClientAttrib` | call-to-stub | 1 | 1 | MachineMuse's Modular Powersuits |
| `GL11Guard.glPushClientAttrib` | call-to-stub | 1 | 1 | MachineMuse's Modular Powersuits |
| `FMLCommonHandler.getModName` | call-to-constant-stub | 1 | 1 | Logistics Pipes |
| `ForgeVersion.getBuildVersion` | call-to-constant-stub | 1 | 1 | IndustrialCraft 2 |
| `ForgeVersion.getMajorVersion` | call-to-constant-stub | 1 | 1 | IndustrialCraft 2 |

**1.4.7**: 4 members, 3 distinct mods, 10 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `ForgeVersion.getMajorVersion` | call-to-constant-stub | 3 | 3 | IndustrialCraft 2, MachineMuse's Modular Powersuits, Minefactory Reloaded |
| `ForgeVersion.getMinorVersion` | call-to-constant-stub | 3 | 3 | IndustrialCraft 2, MachineMuse's Modular Powersuits, Minefactory Reloaded |
| `ForgeVersion.getRevisionVersion` | call-to-constant-stub | 3 | 3 | IndustrialCraft 2, MachineMuse's Modular Powersuits, Minefactory Reloaded |
| `ForgeVersion.getBuildVersion` | call-to-constant-stub | 1 | 1 | IndustrialCraft 2 |

**1.2.5**: 2 members, 1 distinct mods, 7 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `GL11Guard.glPopClientAttrib` | call-to-stub | 1 | 6 | mod_ReiMinimap |
| `GL11Guard.glPushClientAttrib` | call-to-stub | 1 | 1 | mod_ReiMinimap |

### P16 Reflection onto members the shim lacks or only fakes

**1.7.10**: 35 members, 30 distinct mods, 50 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `FoodStats.foodLevel` | reflection-phantom-field | 4 | 4 | AppleCore, Hbm's Nuclear Tech, NTM: Space |
| `EventBus.listeners` | reflection-unresolved | 3 | 3 | Factorization Miscellaneous Nonsense, Hbm's Nuclear Tech, NTM: Space |
| `EntityLivingBase.lastDamage` | reflection-phantom-field | 2 | 4 | Hbm's Nuclear Tech, NTM: Space |
| `SoundManager.playingSounds` | reflection-unresolved | 2 | 2 | Extra Utilities, Flaxbeard's Steam Power |
| `NBTTagList.tagList` | reflection-phantom-field | 2 | 2 | MPUtils, Neo ECO AE Extension |

**1.12.2**: 133 members, 56 distinct mods, 183 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `NetHandlerPlayServer.floatingTickCount` | reflection-phantom-field | 4 | 4 | GregTech, IndustrialCraft 2, Moving Elevators |
| `EntityLivingBase.ticksSinceLastSwing` | reflection-phantom-field | 3 | 18 | Epic Fight Mod, Mahou Tsukai, Quark |
| `World.lightUpdateBlockList` | reflection-unresolved | 3 | 3 | GregTech, ModularUI, Multiblock'd |
| `FoodStats.foodSaturationLevel` | reflection-phantom-field | 2 | 4 | SaturationOverflow, Stats Keeper |
| `EntityPlayerMP.invulnerableDimensionChange` | reflection-phantom-field | 2 | 3 | The Aether, ThutCore Compat |

**1.6.4**: 11 members, 8 distinct mods, 14 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `GameData.idMap` | reflection-unresolved | 2 | 2 | Biomes O' Plenty, Factorization Miscellaneous Nonsense |
| `GuiCreateWorld.` | reflection-unresolved | 1 | 2 | Lockdown |
| `World.perWorldStorage` | reflection-phantom-field | 1 | 2 | MFR Compat Forestry Trees |
| `FMLDeobfuscatingRemapper.classNameBiMap` | reflection-unresolved | 1 | 1 | Random Things |
| `GuiCreateWorld.folderName` | reflection-unresolved | 1 | 1 | Lockdown |

**1.4.7**: 1 members, 1 distinct mods, 2 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `GuiScreen.i` | reflection-unresolved | 1 | 2 | Inventory Tweaks (Forge) |

### P15 Other mods' API interfaces the layer does not call (Waila, Forestry, MineTweaker, ...)

**1.7.10**: 175 members, 39 distinct mods, 1031 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `IUndoableAction.undo` | override-never-called | 15 | 188 | AgriCraft, Blood Magic: Alchemical Wizardry, BuildCraft Compat |
| `IUndoableAction.canUndo` | override-never-called | 15 | 157 | AgriCraft, Blood Magic: Alchemical Wizardry, BuildCraft Compat |
| `IUndoableAction.describeUndo` | override-never-called | 15 | 155 | AgriCraft, Blood Magic: Alchemical Wizardry, BuildCraft Compat |
| `IUndoableAction.getOverrideKey` | override-never-called | 15 | 132 | AgriCraft, Blood Magic: Alchemical Wizardry, BuildCraft Compat |
| `IWailaEntityProvider.getWailaHead` | override-never-called | 10 | 14 | Automagy, BuildCraft Compat, Ender Zoo |

**1.12.2**: 22 members, 18 distinct mods, 94 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `IIngredient.getAmount` | override-never-called | 7 | 9 | ContentTweaker, GregTech, Mekanism |
| `IIngredient.getLiquids` | override-never-called | 7 | 8 | ContentTweaker, GregTech, Mekanism |
| `IIngredient.amount` | override-never-called | 6 | 7 | GregTech, Mekanism, Mekanism Community Edition |
| `IBakeryProvider.getBakery` | override-never-called | 3 | 13 | Thermal Dynamics, Thermal Expansion, WirelessRedstone-CBE |
| `IItemBakery.bakeItemQuads` | override-never-called | 3 | 13 | Thermal Dynamics, Thermal Expansion, WirelessRedstone-CBE |

**1.6.4**: 72 members, 7 distinct mods, 118 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `IToolGrafter.getSaplingModifier` | override-never-called | 3 | 3 | GenDustry, MachineMuse's Modular Powersuits, Magic Bees |
| `IBackpackDefinition.addValidItem` | override-never-called | 3 | 3 | Magic Bees, Mariculture, Railcraft |
| `IIconProvider.getIcon` | override-never-called | 2 | 5 | Binnie Core, Magic Bees |
| `IIconProvider.registerIcons` | override-never-called | 2 | 5 | Binnie Core, Magic Bees |
| `IFlowerProvider.isAcceptedPollinatable` | override-never-called | 2 | 5 | Binnie Core, Magic Bees |

**1.5.2**: 72 members, 7 distinct mods, 115 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `IToolGrafter.getSaplingModifier` | override-never-called | 3 | 4 | DartCraft, MachineMuse's Modular Powersuits, Magic Bees |
| `IBackpackDefinition.addValidItem` | override-never-called | 3 | 3 | Magic Bees, MiscPeripherals, Railcraft |
| `IIconProvider.getIcon` | override-never-called | 2 | 5 | Binnie Core, Magic Bees |
| `IFlowerProvider.isAcceptedPollinatable` | override-never-called | 2 | 5 | Binnie Core, Magic Bees |
| `IAlleleSpecies.getIconProvider` | override-never-called | 2 | 4 | Binnie Core, Magic Bees |

**1.4.7**: 15 members, 7 distinct mods, 42 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `IBackpackDefinition.addValidItem` | override-never-called | 3 | 3 | MiscPeripherals, Railcraft, ThaumicBees |
| `Forward152.no` | call-to-constant-stub | 3 | 3 | DivineRPG, MiscPeripherals, Tubestuff |
| `LivingHurtEvent.ammount` | vfield-write-dropped | 1 | 23 | DivineRPG |
| `Forward152.empty` | call-to-constant-stub | 1 | 2 | BC Builders |
| `IHiveFrame.frameUsed` | override-never-called | 1 | 1 | ThaumicBees |

**1.2.5**: 40 members, 2 distinct mods, 46 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `IBeverageEffect.doEffect` | override-never-called | 1 | 2 | Forestry for Minecraft |
| `IIndividual.addTooltip` | override-never-called | 1 | 2 | Forestry for Minecraft |
| `IIndividual.analyze` | override-never-called | 1 | 2 | Forestry for Minecraft |
| `IIndividual.getDisplayName` | override-never-called | 1 | 2 | Forestry for Minecraft |
| `IInfuserManager.addMixture` | override-never-called | 1 | 2 | Forestry for Minecraft |

### P12 Commands

**1.7.10**: 5 members, 44 distinct mods, 114 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `ICommand.isUsernameIndex` | override-never-called | 22 | 39 | BC Transport, BiomeTweaker, Campfire Backport |
| `CommandBase.isUsernameIndex` | override-never-called | 18 | 65 | Automagy, Blood Magic: Alchemical Wizardry, D3Core |
| `ICommandSender.getFormattedCommandSenderName` | override-never-called | 6 | 7 | AromaBackup, Block Properties, FTBLib |
| `CommandBase.compareTo` | override-never-called | 2 | 2 | D3Core, Factorization Miscellaneous Nonsense |
| `ICommandSender.translateString` | override-never-called | 1 | 1 | Steve's Carts 2 |

**1.6.4**: 2 members, 7 distinct mods, 10 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `ICommand.isUsernameIndex` | override-never-called | 6 | 9 | Factorization Miscellaneous Nonsense, MineTweaker, OpenBlocks |
| `CommandBase.isUsernameIndex` | override-never-called | 1 | 1 | Numina |

**1.5.2**: 2 members, 2 distinct mods, 9 sites

| Member | Kind | Mods | Sites | Example mods |
|---|---|---:|---:|---|
| `ICommand.isUsernameIndex` | override-never-called | 1 | 7 | DartCraft |
| `CommandBase.isUsernameIndex` | override-never-called | 1 | 2 | Nucleum Omnium |
