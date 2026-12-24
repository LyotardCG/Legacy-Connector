# Legacy 1.8.9 (alpha, started 2026-12-21)

Back to [Home](Home.md). Design and the delta list with corpus counts: [Legacy 1.8.9 estimate](Legacy-1.8.9-Estimate.md). Same idea as [Legacy 1.11.2](Legacy-1.11.2.md).

**Status: the first slice is in. Nothing has been run in a game client, and the Gradle gate and the link probe had not run when this was written (the shared build lock never reached the worker); every number below comes from the offline constant-pool scan.** Mods work only as far as they link and their registered content loads; hand-less interaction, sounds, `DataWatcher`, mutable bounds and 1.8 models are still to do.

## How it is hosted

A Forge 1.8.9 jar is a SOURCE version (`LegacyVersion.V1_8_9`, `LegacyJar.sourceVersion`), hosted as 1.12.2 (`jar.version` stays `V1_12_2`): same shim, same platform, no shim of its own. It is recognised by `Mc189Jars` (mcmod.info `mcversion` 1.8 / 1.8.8 / 1.8.9, `@Mod(acceptedMinecraftVersions)`, folder `mods/1.8.9/`, or class evidence: `net.minecraft.util.BlockPos`, `IChatComponent`, `MovingObjectPosition` and none of 1.9's `EnumHand`, `SoundEvent`). Toggle `versions.minecraft189` (default on), system property `legacyconnector.mc189`.

Tables: `LegacyVersion.forwardTableIds()` is `1.11.2, 1.10.2, 1.9.4, 1.8.9`, later entries win and missing folders are skipped. A 1.8.9 jar therefore gets the 1.11.2 tables (registration, recipes in code, `getSubItems`, ...) and, once the other stages land, theirs. The rows of `forward/1.8.9/` name final 1.12.2 classes and shapes because merged tables are keyed by the old shape and never chain.

| File | Content |
|---|---|
| `class-renames.tsv` | 244 rows, generated from the 1.8.9 SRG class list (`tools/gen_forward_189.py`): `BlockPos`, `Vec3` -> `Vec3d`, `MovingObjectPosition` -> `RayTraceResult`, `ChatComponentText`, `EnumChatFormatting`, packets `S35PacketUpdateTileEntity` -> `SPacketUpdateTileEntity`, `BiomeGenBase` -> `Biome`, ... |
| `member-renames.tsv` | methods whose SRG id 1.12.2 no longer has, paired with the one same-descriptor method that appeared in the shim's hierarchy and shares a word with the old name (25 rows: `getConfigurationManager` -> `getPlayerList`, `provideChunk` -> `generateChunk`, `getPosition` -> `getPos`, ...) |
| `member-manual.tsv` | `getCurrentEquippedItem`/`getHeldItem()` -> `getHeldItemMainhand`, `getDimensionId` -> `getDimension` |
| `call-redirects.tsv` | `GameRegistry.registerBlock/registerItem/findItem/findBlock`, `ItemStack.loadItemStackFromNBT`, `AxisAlignedBB.fromBounds`, `playSoundAtEntity/playSoundEffect/playSound(String..)`, `markBlockForUpdate`, `swingItem`, equipment accessors, all to `v1_8_9/bridge/Redirects189` |

MCP names: `McpMappings` chains `mcp_stable:22-1.8.9` under the 1.12.2 names (extracted at build time, never committed). SRG ids that survive resolve to the 1.12.2 name automatically; ids that changed in 1.9 stay orphans (see "Not done").

## Measuring

`py -3 tools/compat/forward_delta.py <jar dir> --mcp mcp_stable-22-1.8.9.zip --mcp-host mcp_stable-39-1.12.zip --renames forward/1.8.9/class-renames.tsv --only-old` reads the constant pools of the jars (no game, no Gradle) and lists what the 1.12.2 shim lacks: classes, members, changed signatures, overrides of changed methods and orphan overrides. On the 166 genuine 1.8.x jars of `test-mods-189` (fetched with `tools/compat/fetch_probe_mods.py 1.8.9 test-mods-189`) it reports, after the class table and before the member tables of this slice, 103 jars with a missing class, 148 with a missing member, 125 with a changed signature, 92 with an override the engine never calls. `tools/compat/probe.py <dir> --mc 1.8.9` is the real link probe (the shim index and the loader decide there, not the text scan); its first numbers go below when the lock allows a run.

## Bridges and shim classes (second batch)

- `bridge-methods.tsv` (31 rows): hands (`Item.onItemRightClick`, `onItemUse`, `Block.onBlockActivated`, `itemInteractionForEntity`, `EntityLiving.interact`) run the mod's 1.8 method for the main hand only (a `guard` column: the off hand returns PASS/false), the held stack comes from the new `heldPH` token, `boolean` becomes `EnumActionResult`, a returned stack replaces the held one (`Redirects189.rightClickResult`); commands (`processCommand` to `execute`, tab completion, permission), `TileEntity`/`WorldSavedData.writeToNBT` (void to returning the tag), `getDescriptionPacket` to `getUpdatePacket`, `Container.slotClick` (int mode to `ClickType`), `onNeighborBlockChange` to `neighborChanged`, `addCollisionBoxesToList`, block hooks that gained the state (`getMaterial`, `isOpaqueCube`, `isFullCube`, `getBlockHardness`, `getSelectedBoundingBox`, `shouldSideBeRendered`), mob sound names to `SoundEvent`.
- Shim: `DataWatcher` (facade over `EntityDataManager`, id N is key 100+N; `entity.dataWatcher` is `Redirects189.dataWatcher(entity)`), `ChestGenHooks` and `WeightedRandomChestContent` (1.8 list API; additions are recorded for legacy code, not injected into loot tables), `PlayerInteractEvent.Action` (the `action` field is computed from the 1.12 subclass; `pos`, `face`, `world` read the getters), `LivingHurtEvent.ammount` field rules.
- Known gaps of these: 1.12 fires `PlayerInteractEvent` once per hand (a 1.8.9 listener can run twice); `getRenderType` (int to enum) and mutable block bounds (`setBlockBounds*`) have no row yet; `FluidContainerRegistry`, `FishingHooks`, `BossStatus`, `LongHashMap`, `IExtendedEntityProperties`, `EntityInteractEvent` are not ported.

## Link probe (offline, 2026-12-21; gate ok)

`tools/compat/probe.py test-mods-189 --mc 1.8.9` over 272 jars of the corpus (166 genuine 1.8.x jars, the rest multi-version jars; one mod set, so cross-mod references link):

| Run | links | unresolved | missing dependency | not legacy | obsolete |
|---|---|---|---|---|---|
| first slice (tables, bridges, DataWatcher, ChestGenHooks) | 147 | 82 | 6 | 28 | 7 |
| after the Object-receiver helper fix and the static `MinecraftServer.getServer` redirect | 226 | 3 | 6 | 28 | 7 |

The 3 left: IC2's `IKineticSource` (synthesized `ForgeDirection`), `Packet.<init>`, `OBJLoader.<init>`, Guava `HostAndPort.getHostText` and Chameleon's `ChamRender`. A link is not behaviour: nothing has been run in a server or client.

## Not done (in order)

1. Block bounds (`setBlockBounds`, `setBlockBoundsBasedOnState`, `getBlockBounds*`), `getRenderType`, `Item.getColorFromItemStack`.
2. The rest of the 1.7.10 donor classes (above), `Potion`/`Enchantment` numeric ids, 1.8 baked models (`getFaceQuads`/`getGeneralQuads`, `ISmartBlockModel`), chunk generators, loot injection of `ChestGenHooks`.
3. `ItemStack` nulls and `stackSize` are the 1.10.2 to 1.11.2 stage's, the 1.9.4 to 1.10.2 rows are the 1.9.4 stage's: until they merge, a 1.8.9 jar gets 1.11.2's tables and the runtime part of those stages only if they have landed.
4. Sound names: `Redirects189` maps about 100 common 1.8 names to 1.9's; the rest is tried as given (a mod's `modid:name` plays, an unknown vanilla name is silent).
5. `tools/dev/verify.sh` suite `mc189` and the picker entry.
