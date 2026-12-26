# Legacy 1.7.2 (Forge 10.12.x): design and results

Minecraft 1.7.2 support, added on the maintainer's request on 2026-12-13 ("should be easy"; outside the order of the [Version roadmap](Version-Roadmap.md)). Back to [Home](Home.md).
Status: **alpha, on by default (`versions.minecraft172=false` turns it off)**. Checked offline and in one headless server run (below); nothing was played in a game client.

## What it is

Not a new shim. 1.7.2 and 1.7.10 Forge jars are both compiled against SRG names (`func_` / `field_`) and `cpw.mods.fml`, and the SRG ids of every member that exists in both
versions are the same, so a 1.7.2 jar links against the 1.7.10 shim as it is. 1.7.2 is a **source version**, the way 1.2.5 is for 1.4.7
([Legacy 1.2.5](Legacy-1.2.5.md)): `LegacyVersion.V1_7_2` (loader and addon API) marks it, `LegacyJar.version` stays `V1_7_10` and `LegacyJar.sourceVersion` is `V1_7_2`.
The work is the delta between the two versions: the members 1.7.6+ removed or changed, which a 1.7.2 mod still calls.

## Before this change

A 1.7.2 jar already loaded, as a 1.7.10 jar: the loader maps a declared version starting with `1.7` to the 1.7.10 shim (`LegacyVersion.fromMinecraftVersion`), and a jar with
`cpw.mods.fml` code and no declaration is a 1.7.10 jar anyway. Nothing rejected or ignored it. What was wrong was the members that do not exist in 1.7.10: the offline
check reported them as "synthesized legacy APIs (link, but have no behaviour yet)", that is empty placeholders that return null or do nothing. So the jars loaded and then
failed (a null vector pool) at the first call of such a member. The report and the addon API said "1.7.10".

## Recognition

A jar is a 1.7.2 jar when it **says** it is 1.7.2 and it links against `cpw.mods.fml` (`Mc172Jars.evidence`, called by `LegacyJarInspector` after the version is chosen):

1. it sits in `mods/1.7.2/`, or
2. an `@Mod(acceptedMinecraftVersions=...)` names exactly 1.7.2 (`1.7.2`, `[1.7.2]`, `1.7.2-10.12.0.1000`), or
3. an `mcmod.info` `mcversion` does. A range such as `[1.7.2,1.7.10]` does not count: that jar claims both.

A jar that says nothing is a 1.7.10 jar and is hosted as before (it runs the same way; the delta below is applied to every 1.7.x jar). The Minecraft version a jar declares is often
wrong or blank (many 1.7.2 mods never filled `mcmod.info`), so this is a label, not a gate: nothing is refused because it does not say. Evidence is shown in the report line
(`[1.7.10, Minecraft 1.7.2, mcmod.info mcversion=1.7.2 (hosted as 1.7.10; ...)]`), the translation cache key carries the source version, and the addon API
(`LegacyMod.minecraftVersion()`, `versionOf`) answers `V1_7_2` through the `sourceVersion` metadata key. With the toggle off, a jar that is 1.7.2 by this rule is listed under
"Mods of a Minecraft version that is not supported yet" and not loaded.

## The delta 1.7.2 to 1.7.10

Compared: `joined.srg` of MCP 1.7.2 and of MCP 1.7.10 (`maven.minecraftforge.net` `de/oceanlabs/mcp/mcp/<version>/mcp-<version>-srg.zip`, downloaded into a scratch folder and not committed),
class names mapped through the `CL:` lines, so a changed descriptor counts. Result: 73 classes only in 1.7.2, 347 fields and 599 methods only in 1.7.2 (or with another descriptor),
of which most are Realms / `mco` GUI, the old `BanList` / `BanEntry`, `PlayerUsageSnooper`, `access$` synthetics, the skin download code of `AbstractClientPlayer`, and the NBT
reader. SRG ids are stable between the two versions (renames show as a removed and an added id of the same name, only 11 descriptors changed). What mods use of it, verified
against the shim sources and by the offline link check of 17 real 1.7.2 jars (see "Results"):

| 1.7.2 member | 1.7.10 | Class | How it is bridged |
|---|---|---|---|
| `Vec3Pool` / `World.getWorldVec3Pool()` / `IBlockAccess.getWorldVec3Pool()` / `Vec3.fakePool` | pool removed (`Vec3.createVectorHelper` is the way) | needs bridge | `Vec3Pool` on the 1.7.10 shim, stateless: `getVecFromPool` allocates; `getWorldVec3Pool` is a default of `IBlockAccess` |
| `AABBPool` / `AxisAlignedBB.getAABBPool()` | removed | needs bridge | `AABBPool` on the shim, stateless, `getAABB` = `getBoundingBox` |
| `ServerConfigurationManager.getPlayerForUsername(String)` (`func_72361_f`) | `func_152612_a` (`getPlayerByUsername`) | needs bridge (renamed) | shim method that delegates |
| `ServerConfigurationManager.isPlayerOpped(String)` | asks the `GameProfile` (`func_152596_g`) | needs bridge | shim method that compares with the op names |
| `CommandBase.notifyAdmins(sender, message, args)` and the `(sender, flags, message, args)` form (`func_71522_a`, `func_71524_a`) | `func_152373_a(sender, command, message, args)` | needs bridge | two shim statics that call `notifyOperators` with no command |
| `EntityTameable.getOwnerName()` / `setOwner(String)` (`func_70905_p`, `func_70910_a`) | owner is a UUID (`func_152113_b`, `func_152115_b`) | needs bridge | shim methods: the name of the online owner, `setOwner` tames for an online player of that name |
| `new GameProfile(String id, String name)` (authlib) | `(UUID, String)` | needs bridge | `transform.Mc172Calls` rewrites the constructor call; `Compat172.profileId` parses the id (offline UUID of the name when it is not one) |
| `Property.<init>()` of Forge's config | three-argument constructor only | same (linker already adapts it) | existing synthesis, no change |
| `Blocks.sand` and similar fields typed `BlockSand` in 1.7.2 | typed `Block` | same (the linker already narrows the field type) | existing, see `ShimLinker` |
| `EntityPlayer` name API (`getCommandSenderName`, `username`) | name stays; the UUID is added | same | nothing to do |
| `TileEntitySkull.func_145905_a(int, String)`, `func_145907_c()` (owner as a string) | present on the shim | same | the shim already has them |
| `CompressedStreamTools.func_74792_a(byte[])` | `decompress` | same | present as `decompress` |
| realms / `mco` / `GuiMainMenu` extras, `GameSettings.USE_SERVER_TEXTURES`, `ServerData` flags | removed | not bridged | client menu internals; no mod found that uses them |
| `BanList` / `BanEntry` / `DedicatedPlayerList` ban members | replaced by `UserListBans` (1.7.6) | not bridged | no mod found that uses them; add on request |
| `AbstractClientPlayer` skin download statics, `TileEntitySkullRenderer.func_147530_a(..., String)` | profile based | not bridged | client rendering of player heads; add on request |
| `Enchantment.func_77323_a(int, EntityLivingBase)` | `func_152376_a(int, EnumCreatureAttribute)` | not bridged | mods that override it for creature-type damage keep working through the shim's `calcModifierDamage`; no real jar called it |
| `MinecraftServer.func_71210_a(ServerConfigurationManager)`, `SaveHandler.func_75764_a(String)` | removed | not bridged | no mod found that uses them |

"Same" = nothing is needed (the SRG id or its meaning is unchanged, or the shim already has the member); "needs bridge" = a 1.7.2-only member now lives on the 1.7.10 shim or in
`Mc172Calls`; "not bridged" = in the SRG delta but not called by any of the real jars tested (they would show as synthesized placeholders in the offline check, which is the worklist).
The Forge and FML API did not change in a way a 1.7.2 mod notices: `GameRegistry`, `GameData` (`blockRegistry` / `itemRegistry`), `FluidContainerRegistry`, the FML network
(`SimpleNetworkWrapper`, `FMLEventChannel`) and `IChatComponent` are the same in 10.12.x and 10.13.x as far as the 17 jars reach; the shim members the 1.7.2 jars link against
that are not in the table above all resolved (0 unresolved).

The additions live on the 1.7.10 shim, so they are visible to 1.7.10 jars as well. That is harmless: no 1.7.10 mod calls a member 1.7.10 does not have. The 1.6.4 forward layer
keeps its own facades (`legacyconnector.v1_6_4.net.minecraft.util.Vec3Pool` / `AABBPool`), so 1.6.4 jars do not see these.

## Results

Test jars: the 1.7.2 builds of 17 Forge mods from Modrinth (`versions:1.7.2`, `forge`, by downloads), in the gitignored `test-mods-172/`: Super TNT Mod, Altimit mine, The Chaos Mod,
The Better Minerals Mod, Mystcraft 0.10.15, RedLogic, Immibis Core, Immibis Microblocks, Immibis Peripherals, Advanced Repulsion Systems, Dimensional Anchors, Infinitubes,
Liquid XP, Tubestuff, Cloud Storage, Autofood and Simple Recycling. Mods whose last or only build is 1.7.2 are Super TNT Mod, Altimit mine, The Chaos Mod and Better Minerals; the
others also have a 1.7.10 build, but the 1.7.2 file is the one tested.

Offline link check (`checkLegacyMod`, all 17 jars as one mod set), before and after the bridges:

- **Before:** 0 unresolved references in every jar, but 9 jars used empty placeholders: the pools (`AABBPool`, `Vec3Pool`, `getAABBPool`, `getWorldVec3Pool`, `Vec3.fakePool`) in Super TNT Mod, Mystcraft, RedLogic, Immibis Microblocks, Infinitubes, Liquid XP, Advanced Repulsion Systems and Immibis Peripherals; `getPlayerForUsername` in Immibis Core, Dimensional Anchors, Immibis Peripherals and Mystcraft; `isPlayerOpped` (Immibis Core); `notifyAdmins` (Mystcraft); the string-id `GameProfile` constructor (Tubestuff).
- **After:** 0 unresolved in all 17; no placeholder of the delta is left. What remains is not 1.7.2 API: `TileEntity.initOC` and the `IComputerAccess` / `ILuaContext` classes (ComputerCraft and OpenComputers integration of Immibis Peripherals and Infinitubes), `IRecipeHandler` (NEI, Tubestuff), `Property.<init>()` (adapted by the linker, Dimensional Anchors), and `org.junit.Assert` (a test class inside RedLogic).
- Labelled 1.7.2 by the loader: 16 of 17 (15 by `@Mod(acceptedMinecraftVersions=1.7.2)`, Immibis Microblocks by mcmod.info). Mystcraft declares nothing and stays a plain 1.7.10 jar (it links the same).
- The translation check reports 0 findings in 2031 classes / 10714 methods; the asset check lost no reference.
- Gate (`tools/dev/gate.sh`): compile, shim index and all tests pass, `Mc172JarsTest` included.

**Headless server run (2026-12-22, `tools/dev/verify.sh mc172`, 15 suite lines, at 610ab0216).** Five of the mods still failed to load (AutoFood, Cloud Storage, InfiniTubes, Liquid XP, RedLogic: "GUI ID already used"); 156 blocks placed with 0 block problems, 2 item problems, 9 entities alive, 0 failed. Three load defects came up with this suite and Thermal Expansion 1.6.4, all in shared code:

- Mods were ordered by a queue, FML orders them depth-first, so a library comes right before the first mod that requires it (Cloud Storage declares no dependency on Immibis Core and only works because AutoFood pulls the core forward). Fixed in 2ab582a3c; before it 8 mods failed.
- `@EventHandler` methods of superclasses were called, FML asks the mod class only (Immibis' `ModBase` ran twice, the cause of the five failures above). Fixed in 044f92eb6, **not run on a server yet**.
- The 2 item problems (`liquidxp:renamer`, `tubestuff:retrievulator`) are the mods' own: retired subtypes that are in no creative tab and have no tile entity.

## What was not tested

Nothing was played in a game client. No 1.7.2 mod with a client renderer was seen to draw. Mods that need other mods (RedLogic and Immibis' mods need Immibis Core; some need IC2,
ComputerCraft or NEI) were tested with their library only. The 1.7.2 world format is the 1.7.10 one (anvil, same block names), so saves from 1.7.2 are not a concern of this layer.

## Tools

- `tools/compat/probe.py <jar-dir> --mc 1.7.2` is the offline link probe (the results are filed as 1.7.2).
- `tools/dev/verify.sh mc172` runs the jars of `test-mods-172` through the headless server test (the loader scans `mods/1.7.2/`).
- Unit tests: `Mc172JarsTest` (toggle, what counts as 1.7.2, the `GameProfile` rewrite).
