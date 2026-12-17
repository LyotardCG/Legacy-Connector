# Library and integration survey for NeoForge 1.21.1 (2026-12-13)

Question from the maintainer: which library and API mods of NeoForge 1.21.1 should the layer hook into, when they are installed, so that
legacy content joins what modern packs do instead of living beside it. Two kinds of candidate:

- **Stand-ins** (table A): a modern library that replaces a legacy library or a hand-rolled legacy feature (the Baubles -> Curios pattern,
  `LibraryBridges.java`).
- **Integrations** (table B): a modern library or tag convention that legacy content can be fed into (tags, data-pack entries, registry
  entries, a capability or an API call), so modern mods see legacy blocks, items, mobs, structures and fluids.

Desk research only: no jar was downloaded or run, nothing was tested in a game. The repository was read at commit `006a8ab96`. Download figures
are marked with their source; both sources give the project's all-time total over every Minecraft version and loader, not 1.21.1 NeoForge
installs. "From memory" marks statements about other mods' APIs that I did not check against a source in this survey; check those against the
mod's jar or source before building on them.

Sources: MR = Modrinth API (`/v2/search`, `/v2/projects`), 2026-12-13. CF = `api.cfwidget.com` totals, 2026-12-13. "n/a" = not obtainable
by those routes (see the last section).

The 1.20.1 lane is mostly out of scope here: 1.20.1 mods call the modern libraries themselves and `forward/1.20.1/libraries.tsv` (74 rows)
already maps them onto the native builds. The survey is about 1.7.10, 1.12.2 and the older versions that run on the 1.7.10 shim.

## Table A: stand-ins for legacy libraries and hand-rolled features (ranked)

| # | Modern library (downloads) | Stands in for | Already bridged? | Verdict |
|---|---|---|---|---|
| 1 | The One Probe (CF 99.8 M; MR 0.34 M) and Jade (CF 292.3 M; MR 76.8 M) | 1.12.2 TOP API (`mcjty.theoneprobe.api`) providers of tech mods | No: no reference to `theoneprobe` in `src/main/java` (only the 1.20.1 `libraries.tsv` row) | Bridge now: TOP providers drawn in Jade, the same pattern as Waila -> Jade |
| 2 | CC: Tweaked (CF 81.3 M; MR 5.5 M) | ComputerCraft 1.7.10/1.12.2 API (`dan200.computercraft.api`), later OpenComputers (`li.cil.oc.api`) | No (only the reserved mod id `computercraft` in `core/Ids.java` and `loader/.../LegacyModDecl.java`) | Bridge now (CC API), OC later |
| 3 | (none: NeoForge damage pipeline) with AttributeFix optional (CF 241.6 M; MR 24.0 M) | 1.7.10 armour formula (4% per point, ratios of `ISpecialArmor`), `getArmorDisplay` on the armour bar | Partly: plain armour is `Attributes.ARMOR` modifiers (`v1_7_10/bridge/ItemBridge.java:1045`), `ISpecialArmor` absorbs through `EventBridge1710.specialArmor` | Bridge now, in the layer, no dependency |
| 4 | Patchouli (CF 312.7 M; MR 38.2 M) | Guide-API books (`amerifrance.guideapi.api`, 1.7.10 and 1.12.2) | No (listed under "Possible book bridges" in `docs/wiki/Bridges.md`); 1.12 Patchouli is bridged | Bridge later |
| 5 | Game Stages (1.21.1 build listed in `libraries.tsv`) | 1.12.2 Game Stages API (`net.darkhax.gamestages`) and its stage add-ons in expert packs | Only for 1.20.1 (native row in `libraries.tsv`) | Bridge later |
| 6 | Curios (CF 329.5 M; MR 35.0 M) | Travellers' Gear 1.7.10 slots (`travellersgear.api`) | Baubles -> Curios done (`compat/curios/CuriosBaubles*.java`); Travellers' Gear not | Bridge later (small) |
| 7 | Mekanism (CF 181.6 M; MR 4.1 M) chemical API | Mekanism 1.7.10/1.12.2 gas API (`mekanism.api.gas`) | No | Bridge later (low value) |
| 8 | Applied Energistics 2 (CF 234.2 M; MR 6.6 M) | AE2 rv2/rv3/rv6 add-on API (cells, grid nodes, P2P) | No; legacy AE2 runs as a hosted mod (`compat/mods/appliedenergistics`, `loader/.../Ae2CoremodConfig.java`) | Not worth (grid API too large); item interop through capabilities already works |
| 9 | JourneyMap (CF 362.0 M; MR 16.0 M), Xaero's Minimap (CF 266.6 M; MR 124.6 M) | 1.12.2 JourneyMap client API (`journeymap.client.api`), legacy waypoint code | No | Not worth now (few legacy users) |
| 10 | REI (MR 28.0 M) | NEI handlers in REI-only packs | NEI -> JEI and NEI -> EMI done (`compat/jei`, `compat/emi/LegacyConnectorEmiPlugin.java`) | Not worth now |
| 11 | Accessories (MR 16.0 M) | Baubles in packs that use Accessories instead of Curios | No | Not worth now (Curios is the common slot API) |
| 12 | Create (CF 223.8 M; MR 29.0 M) | BuildCraft kinesis, RotaryCraft shaft power, Immersive Engineering rotation | No | Not worth: Create's kinetic network has no external source API; FE adapters (Create Crafts & Additions) already take legacy FE |
| 13 | CraftTweaker (CF 232.3 M), KubeJS (CF 176.9 M; MR 23.6 M) | MineTweaker 3, CraftTweaker 4, legacy scripts | Done: MineTweaker 3 and CT4 bridges, `core/scripts/LegacyScripts` | Already done; one later item (MineTweaker 3 original compiler beside CT, as for 1.12.2) |
| 14 | FTB Quests (n/a) | Better Questing, HQM | Done (`compat/betterquesting`, `compat/hqm`) | Already done |
| 15 | JEI / EMI / Jade / Curios / Patchouli 1.12 / Forestry CE / Thaumaturge / Modern Foundry | NEI, JEI 4, Waila, Baubles, Patchouli 1.12, Forestry 4, TC4/TC6 API, Tinkers | Done (`LibraryBridges.java`, `compat/CompatLibraryBridges.java`) | Already done |
| 16 | Kotlin for Forge (MR 56.5 M), Scala bundled | Forgelin, Shadowfacts' Forgelin, Scala 2.10/2.11 of Forge 1.7.10 | Done: Scala 2.10/2.11 as plain resources (`build.gradle:244-294`), Forgelin language adapters (`v1_7_10/cpw/mods/fml/common/ILanguageAdapter.java`, `v1_12_2/bridge/CoreModPlugins1122.java:153`) | Already done |
| 17 | Caelus (MR 9.3 M) | elytra-like flight | Done for 1.20.1 (`v1_20_1/migrate/CaelusCompat.java`); 1.7.10 and 1.12.2 have no common elytra API to translate | Not worth for older versions |
| 18 | GeckoLib (MR 81.2 M), Player Animator (MR 29.5 M) | legacy animation code | 1.20.1 natively (`libraries.tsv`); legacy versions ship Java models | Not worth (see `Library-Candidates.md`) |
| 19 | Cloth Config (MR 193.9 M), YACL (MR 140.6 M), Configured | legacy config GUIs | Own screens (`client/LegacyConfigScreens`) | Not worth (as `Library-Candidates.md` already says) |
| 20 | Fusion (MR 17.0 M), Athena (MR 25.6 M), Continuity (MR 82.8 M) | Chisel/CTM connected textures | Done: OptiFine-format CTM for Continuity plus own runtime fallback (`docs/wiki/Rendering.md`, "Connected textures") | Already done; Fusion/Athena formats not worth adding |
| 21 | Pehkui (MR 10.9 M) | entity size | Done (`Library-Candidates.md`) | Already done |

## Table B: integration candidates (legacy content fed into modern systems, ranked by value per unit of work)

| # | Modern system (downloads) | What the layer would emit or call | Dependency | Already there? | Verdict |
|---|---|---|---|---|---|
| 1 | Common `c:` tags beyond ores: entity, food, tool, armour, fluid and bucket tags (read by mob catchers, Farmer's Delight, AppleSkin-style HUDs, diet mods, backpacks' filters, Create, Jade) | `c:bosses`, `c:capturing_not_supported`, `c:teleporting_not_supported`; `c:foods` and subtags; `c:tools/*`, armour tags; `c:gaseous`, `c:milk`, `c:honey`, `c:experience`; `c:buckets/*` | None (data) | Ore, ingot, crop, seed tags done (`v1_7_10/bridge/OreDictBridge.java`, `CommonTags.java`); vanilla tool and enchantable tags done (`v1_7_10/Data1710.java:83-174`, `v1_12_2/bridge/ToolTags1122.java`); no entity-type tags at all, no `c:foods`, no fluid tags for 1.7.10 fluids | Bridge now |
| 2 | NeoForge permission API, used by LuckPerms (MR 3.3 M) and FTB Ranks (n/a) | a `PermissionNode<Boolean>` per legacy command and per 1.12.2 `PermissionAPI.registerNode` node; `hasPermission` asks NeoForge | None (NeoForge built in) | 1.12.2 `PermissionAPI` shim exists but keeps its own default handler (`legacyconnector/v1_12_2/net/minecraftforge/server/permission/PermissionAPI.java`); commands use `canCommandSenderUseCommand` (`CommandBridge1710.java:69`) | Bridge now |
| 3 | Loot modifier mods: LootJS (MR 12.5 M), global loot modifiers of other mods; Lootr (CF 178.5 M; MR 25.1 M) | one loot table per legacy entity type (`<mod>:entities/<name>`) whose single entry runs the legacy drop code | None (data + a loot entry type of the layer's own) | Chest loot: done (extra pools on vanilla tables, legacy chests filled from `ChestGenHooks` get the vanilla table, `docs/wiki/Bridges.md` "Chest loot"), so Lootr should see them; mob drops: not loot tables | Bridge later (high) |
| 4 | Better Combat (MR 18.0 M), Epic Fight (MR 4.1 M) | `data/<ns>/weapon_attributes/<item>.json` with a `parent` per legacy weapon class | None (data) | No | Bridge later (small, data only) |
| 5 | Iris shader packs (MR 202.0 M) `block.properties` ids | the shader id of a vanilla template block for each legacy block (leaves, plants, emissive, water-like) | Soft (Iris internals, reflection); Iris is already reached by reflection in `compat/IrisState.java` | No: `docs/wiki/Rendering.md:270` says legacy blocks are plain blocks under packs | Bridge later |
| 6 | Claims: Open Parties and Claims (CF 67.8 M; MR 24.7 M), FTB Chunks (n/a) | make every legacy block change by a player or machine go through NeoForge's `BlockEvent.BreakEvent`/`EntityPlaceEvent` with the owner's fake player | None (events) | Legacy fake players are NeoForge `FakePlayer`s (`core/LegacyFakePlayers.java`, `v1_12_2/.../FakePlayer.java`); `EventBridge1710` handles `BreakEvent`; not audited end to end | Verify now, fix what the audit finds |
| 7 | Spawn and difficulty frameworks: In Control! (CF 141.7 M; MR 4.4 M), Apotheosis (CF 139.7 M) | nothing new if each legacy mob has its own entity type; tags from row 1 | None | Spawns are biome modifiers; mob categories set (`LegacyEntitySpawns.java`); some legacy entities share a fallback type (`compat/jade/LegacyConnectorJadePlugin.java:49`) | Already works by design, except shared-type entities |
| 8 | Polymorph (CF 237.5 M; MR 27.4 M) | nothing: legacy recipes are data-pack recipes or `legacyconnector:legacy_recipe` in the recipe manager | None | Recipes in the recipe manager (`docs/wiki/Bridges.md`, "Bridges at a glance") | Already works by design for the crafting table (not verified in a client); legacy crafting blocks are not covered |
| 9 | Almost Unified (CF 75.3 M; MR 3.4 M) | nothing: it unifies by `c:` tags the layer already writes | None | `c:ingots/*`, `c:ores/*`, ... done | Already works by design for data-pack recipes; outputs computed in legacy code are not unified |
| 10 | Storage and readouts: Jade, TOP, Tom's Storage (MR 21.9 M), Sophisticated Storage, pipes | capabilities | None | Done: legacy containers are item/fluid/energy capabilities (`api/internal/CapabilityRules.java`, `BuiltinAdapters.java`, `v1_7_10/bridge/ForeignEnergy1710.java`) | Already done; gaps are legacy energy APIs without adapters (1.12.2 IC2 EU, BuildCraft MJ, Tesla), which are layer work, not a library |
| 11 | Structure frameworks and spacing mods: Sparse Structures (CF 21.8 M), Structurify (MR 3.6 M), YUNG's API (CF 192.8 M), Structure Gel API (CF 127.6 M), Explorer's Compass (MR 13.1 M) | nothing new | None | Legacy structures are registered structures with structure sets (spacing 1) and `has_structure` biome tags; `/locate` works (`docs/wiki/World-Generation.md:202-286`) | Already done; YUNG's API and Structure Gel offer nothing for foreign structures |
| 12 | Villager trade mods: VillagerConfig (MR 5.0 M), Easy Villagers (MR 1.8 M) | nothing new | None | Legacy trades go through `VillagerTradesEvent` (`v1_7_10/bridge/VillagerBridge.java:270`, `v1_12_2/entity/VillagerTrades1122.java:16`) | Already done |
| 13 | Biome frameworks: TerraBlender (MR 45.0 M), Biolith (MR 1.9 M), Terralith/Tectonic biome tags | nothing new | Already a dependency (TerraBlender) | Done: legacy biomes are TerraBlender regions, End biomes through Biolith (`compat/biolith/BiolithEnd.java`), each legacy biome inherits the vanilla and `c:` biome tags of its template (`v1_7_10/bridge/LegacyBiomes.java:190-233`) | Already done |
| 14 | Dynamic lights: LambDynamicLights (MR 66.6 M), Sodium Dynamic Lights (MR 20.8 M) | resource-pack item light files for non-block items | None (data) | Block items should get light from their block (from memory: both mods read the block's light emission) | Not worth now; verify block items |
| 15 | Recipe viewers for legacy machines | categories | JEI/EMI already | Done (NEI -> JEI/EMI, JEI 4 -> JEI) | Already done |
| 16 | Serene Seasons (CF 120.9 M), Tough As Nails, Diet, Spice of Life Onion | season crop tags, temperature, food groups | None | No | Not worth: legacy mods carry no season or temperature data, so tags would have to be guessed per mod; food groups follow from row 1 |
| 17 | Map mods for legacy dimensions and structures (Xaero, JourneyMap) | dimension display names | None (lang) | Dimensions are `legacyconnector:dim_<id>`; legacy biome names are translated for maps (`v1_7_10/bridge/LegacyBiomes.java:72`) | Later, low: a lang entry per legacy dimension named after `WorldProvider.getDimensionName` |
| 18 | Carry On (CF 229.9 M; MR 29.0 M) | blacklist tag entries for legacy tiles that do not survive a save/load round trip | None (tag `carryon:block_blacklist`, from memory) | No | Verify, then tag only what fails |
| 19 | Economy, placeholder APIs (Lightman's Currency, MR 3.5 M) | nothing | n/a | n/a | Not worth (no legacy shop API with users) |
| 20 | Dimension frameworks (Immersive Portals, Dimensional Doors) | nothing | n/a | n/a | Not worth |

## Bridge now

### A1. 1.12.2 The One Probe API -> Jade (and the native TOP when Jade is absent)

- **Stands in for**: the 1.12.2 TOP jar, which tech mods talk to through `FMLInterModComms.sendFunctionMessage("theoneprobe", "getTheOneProbe",
  "<their class>")` and through blocks implementing `IProbeInfoAccessor`. TOP did not exist on 1.7.10 (that era used Waila, already bridged).
- **Legacy classes to translate**: `mcjty.theoneprobe.api.ITheOneProbe` (`registerProvider`, `registerEntityProvider`, `registerProbeConfigProvider`,
  `registerEntityDisplayOverride`, `registerBlockDisplayOverride`), `IProbeInfoProvider`, `IProbeInfoEntityProvider`, `IProbeInfoAccessor`,
  `IProbeInfoEntityAccessor`, `IProbeHitData`, `IProbeHitEntityData`, `ProbeMode`, `IProbeInfo` (`text`, `item`, `entity`, `progress`,
  `horizontal`/`vertical`, `icon`), the style classes (`IProgressStyle`, `ILayoutStyle`, `TextStyleClass`), `IElement`/`IElementFactory`
  (custom elements: accept and draw nothing, as the Waila bridge does with custom renderers). The `{*key*}` translation markers in TOP text must be
  resolved through the layer's legacy language lookup.
- **Value**: 1.12.2 tech and magic mods add TOP providers (from memory, not counted in this survey: Mekanism, Immersive Engineering, the McJty
  mods (RFTools, Deep Resonance, XNet), Ender IO, Industrial Foregoing, Actually Additions, NuclearCraft, Draconic Evolution, Integrated Dynamics,
  Astral Sorcery, Embers, Blood Magic, Refined Storage, Thermal (via its own TOP plugin? unverified)). The player would see machine progress,
  stored energy and modes in the Jade tooltip, exactly what a 1.12.2 pack showed. Generic: an API translation, no mod names.
- **Cost and risk**: medium, smaller than the Waila bridge because the element model is narrow (lines of text, items, progress bars). The Waila
  bridge (`compat/jade/LegacyJade1122.java`, `LegacyConnectorJadePlugin.java`) already does server-data sync and line appending; TOP providers run
  on the server and send the element tree, so the bridge runs the provider on the server (Jade `IServerDataProvider`), serialises the elements
  and draws them as Jade lines and progress elements on the client. TOP's 1.12 API is frozen; Jade's 1.21.1 API is stable and already compiled
  against. TOP is MIT; Jade CC-BY-NC-SA-4.0, compile-only as today. Soft: without Jade (or TOP) the IMC call is answered with nothing, as now.
  Loader side: a `Bridge("theoneprobe", "mcjty/theoneprobe/", "jade", "top1122")` row so the 1.12.2 TOP jar is skipped when Jade is installed.
- **Second target**: when only the native TOP is installed, its 1.21.1 API keeps the same package and nearly the same interface names (from
  memory), so the same shim could feed it; do Jade first, it is about three times as installed (CF figures above).

### A2. ComputerCraft API -> CC: Tweaked peripherals

- **Stands in for**: ComputerCraft 1.7.10 (1.75) and 1.12.2 (CC: Tweaked 1.12 kept the `dan200.computercraft.api` package) for mods that
  expose peripherals. Players would build their legacy reactor and machine control programs on modern CC: Tweaked computers.
- **Legacy classes to translate**: `dan200.computercraft.api.ComputerCraftAPI` (`registerPeripheralProvider`, `registerBundledRedstoneProvider`,
  `registerMediaProvider`, `getWirelessNetwork`, `createUniqueNumberedSaveDir`, `mount` helpers), `peripheral.IPeripheral` (`getType`,
  `getMethodNames`, `callMethod(IComputerAccess, ILuaContext, int, Object[])`, `attach`, `detach`, `equals`), `IPeripheralProvider`,
  `IComputerAccess` (`queueEvent`, `getAttachmentName`, `mount`), `lua.ILuaContext` (`pullEvent`, `yield`), `lua.LuaException`,
  `redstone.IBundledRedstoneProvider`. The legacy `getMethodNames`/`callMethod(int, Object[])` shape is what CC: Tweaked's
  `IDynamicPeripheral` offers (from memory: `getMethodNames()` and `callMethod(IComputerAccess, ILuaContext, int, IArguments)` returning a
  `MethodResult`), so the adapter is mostly argument conversion (`IArguments` -> `Object[]` with Lua numbers as `Double`, tables as `Map`).
  Exposure: CC: Tweaked's NeoForge peripheral capability on the hosted block entity (an entry in `CapabilityRules`), plus the legacy
  provider list asked for blocks without a peripheral tile.
- **Value**: from memory, 1.7.10 and 1.12.2 mods with CC peripherals include Big Reactors / Extreme Reactors, Mekanism, Draconic Evolution,
  OpenPeripheral (which adds peripherals to many other mods' tiles), Immersive Engineering, Railcraft, Thaumic Tinkerer, Plethora (1.12), ProjectRed
  (bundled cables). Generic API translation. Legacy ComputerCraft itself (computers, turtles) stays a hosted legacy mod when CC: Tweaked is absent;
  the mod id `computercraft` is already reserved for the modern mod (`core/Ids.java:27`).
- **Cost and risk**: medium (one shim package plus a capability adapter; the threading rule matters: CC: Tweaked calls peripherals on the computer
  thread, legacy code expects the server thread unless it was written for CC's main-thread tasks, so calls must hop to the server thread the way
  legacy CC's `ILuaContext.executeMainThreadTask` did). CC: Tweaked's API is stable (it has kept its 1.x API since 2019). Licence: Modrinth lists it as
  `LicenseRef-CCPL`; compile-only use is fine because nothing is redistributed. Soft dependency through the `LibraryBridges` class-presence pattern.
- **OpenComputers** (`li.cil.oc.api`: `network.Environment`, `network.SimpleComponent`, `machine.Callback`, `machine.Arguments`,
  `machine.Context`, `driver.SidedBlock`) could map onto the same CC: Tweaked peripherals (each `@Callback` method becomes a peripheral method).
  Later, after the CC part; OC itself has no NeoForge 1.21.1 build on Modrinth.

### A3. 1.7.10 armour: legacy formula in the layer; AttributeFix optional

- **The problem**: 1.7.10 reduced damage by 4% per armour point; Forge 1.7.10's `ArmorProperties.ApplyArmor` turns each worn piece into a ratio
  (`damageReduceAmount / 25` for plain armour, the piece's own for `ISpecialArmor`), so 25 points stopped all damage (from memory; check against
  the 1.7.10 Forge source before implementing). The layer maps plain legacy armour to `Attributes.ARMOR` modifiers (`ItemBridge.java:1045-1054`).
  The modern attribute is capped at 30 points and the modern formula caps the reduction at 80% (20 effective points, less against big hits without
  toughness). So legacy armour sets above 20 points (DivineRPG, Thaumcraft-era and many RPG mods; exact list not gathered) protect less than they
  did, and sets above 30 points show a capped bar.
- **What AttributeFix does**: raises attribute ceilings (from memory: armour to 1024 by default). That changes the bar and the attribute value but
  not the 80% reduction cap of the formula, so it does not by itself restore 1.7.10 behaviour. It needs no bridge: when it is installed, the existing
  modifiers simply stop being clipped at 30.
- **Recommendation**: in the layer, without a dependency. In the `LivingIncomingDamageEvent` handler that already runs `ISpecialArmor`
  (`EventBridge1710.java:1527`), when the wearer has legacy armour pieces, replace the vanilla armour reduction for those pieces with 1.7.10's ratio
  (NeoForge 21.1's damage container lets a listener set the armour reduction; from memory: `addReductionModifier(DamageContainer.Reduction.ARMOR, ...)`).
  Mixed sets: legacy pieces by the legacy ratio, modern pieces by the modern formula on their own points. Keep it behind a config switch
  (`armor.legacyFormula`, default on for 1.7.10 and older) because modern-balance packs may prefer the cap. Also call `ISpecialArmor.getArmorDisplay`
  for the armour bar (the audit lists it as never called: 37 mods on 1.7.10, `docs/agent-notes/audit-worklist-2026-12-13.md:80`), e.g. as a
  transient `Attributes.ARMOR` modifier on the client-visible value only, or through the armour HUD layer.
- **Cost**: small to medium; risk: double counting with mods that also hook damage (Apotheosis, AttributeFix's own formula changes if any; check).
- **1.12.2**: already uses the modern attribute model of its own era (1.12 had toughness and the same 80% cap), so nothing to change there.

### B1. Common `c:` tags beyond ores (data only)

What to emit, from information the legacy objects already carry (no mod names):

- **Entity types** (no entity-type tag is written today; the only entity data map is the 1.20.1 `DungeonMobs1201`): `c:bosses` for 1.7.10
  `IBossDisplayData` and 1.12.2 entities whose `isNonBoss()` is false; `c:capturing_not_supported` and `c:teleporting_not_supported` for the same
  bosses (mob catchers, Ars-style containment, spawners and Easy Villagers-style pickup read these; from memory these are NeoForge 1.21.1
  `Tags.EntityTypes` names). Entities hosted by a shared fallback type cannot be tagged one by one; tag only real per-entity types.
- **Foods**: every legacy `ItemFood` in `c:foods`; ore dictionary food lists (`listAllfruit`, `listAllveggie`, `listAllmeatraw`, `listAllmeatcooked`,
  `listAllfishraw`, `listAllfishcooked`, `foodX`, used by Pam's HarvestCraft and its add-ons on both versions) into `c:foods/fruit`,
  `c:foods/vegetable`, `c:foods/raw_meat`, `c:foods/cooked_meat`, `c:foods/raw_fish`, `c:foods/cooked_fish` (an `OreDictBridge` prefix table
  entry, as `crop` -> `c:crops/` is today, `OreDictBridge.java:41`). Ore-dictionary names are a cross-mod convention, so this is generic.
- **Tools and armour**: `c:tools/*` and the armour tags next to the vanilla `minecraft:swords`/`enchantable/*` tags `Data1710` already writes;
  `toolKnife`-style ore names into `c:tools/knife` (the Farmer's Delight 1.12 bridge already writes that tag for its own knives,
  `compat/farmersdelight/FarmersDelightNative1122.java:223`).
- **Fluids and buckets**: `Fluid.isGaseous()` -> `c:gaseous`; the shared Forge fluid names (`milk`, `honey`, `xpjuice`/`experience`) -> `c:milk`,
  `c:honey`, `c:experience`; legacy filled buckets -> `c:buckets/<fluid>`. 1.12.2 writes `minecraft:water`/`lava` fluid tags already
  (`v1_12_2/bridge/FluidBridge1122.java:214`); 1.7.10 has none.
- **Value**: every content mod on every version; players see legacy food in AppleSkin-style and diet mods' groups, legacy bosses refused by mob
  catchers, legacy milk and honey used by Create and Farmer's Delight recipes, legacy experience fluid accepted by modern XP tanks.
- **Cost**: small (tag writers exist in `Data1710` and `RecipeBridge`), no dependency, no API risk. Check tag names against the NeoForge 21.1
  `Tags` class before writing them (the list above is from memory).

### B2. Legacy commands and 1.12.2 permission nodes -> NeoForge permission API

- **What**: register one NeoForge `PermissionNode<Boolean>` per legacy command (`<modid>.command.<name>`, default resolver = the legacy
  `canCommandSenderUseCommand` / required level) in `PermissionGatherEvent.Nodes`, and let the Brigadier `requires` in `CommandBridge1710`
  (and the 1.12.2 equivalent) ask `PermissionAPI.getPermission(player, node)`. Route the 1.12.2 shim's `PermissionAPI.registerNode`/`hasPermission`
  (currently its own `DefaultPermissionHandler`) to NeoForge nodes, unless a legacy mod sets its own handler (FTB Utilities 1.12 did).
- **Value**: server owners running LuckPerms (MR 3.3 M) or FTB Ranks can grant or deny legacy commands and 1.12.2 mods' nodes (from memory:
  FTB Utilities, Waystones 1.12, several admin mods use them) like modern ones. Generic.
- **Cost**: small; no compile dependency (NeoForge built in). Risk: node registration timing (nodes are gathered at server start; legacy mods
  register during their init, which runs earlier). 1.7.10 had no permission API in Forge (ForgeEssentials had its own), so only commands there.

## Bridge later

### A4. Guide-API -> Patchouli books

- **Legacy classes**: `amerifrance.guideapi.api.GuideAPI` / `GuideRegistry`, `IGuideBook`/`@GuideBook` (1.12), `Book`/`BookBuilder`,
  `CategoryAbstract`, `EntryAbstract`, page classes (`PageText`, `PageImage`, `PageIRecipe`, `PageFurnaceRecipe`, `PageItemStack`, `PageJsonRecipe`).
- **Value**: from memory, Blood Magic (1.7.10 and 1.12.2), Blood Arsenal, Sanguimancy, Guide-API-using tech mods; the player gets the guide as a
  modern Patchouli book with working search and recipe pages. Generic: a walk of the registered structure written as Patchouli JSON in the
  generated pack, the 1.12 Patchouli converter (`compat/patchouli`, `BookConverter`) is the model.
- **Cost**: medium; custom page classes that draw themselves cannot be converted (show as text-only). Patchouli is already compiled against.
  Modonomicon (MR 1.6 M) and GuideME (MR 3.5 M) offer nothing extra for this case.

### A5. Game Stages 1.12.2 -> native Game Stages

`net.darkhax.gamestages.GameStageHelper` (`hasStage`, `addStage`, `removeStage`), `GameStageSaveHandler`, the stage events; stage add-ons
(Item Stages, Recipe Stages, Dimension Stages) are CraftTweaker add-ons in expert packs. Value is limited to those packs and only once their
CT4 scripts run (the CT4 original-compiler route in `docs/wiki/Bridges.md`). Small API, soft dependency. Later.

### A6. Travellers' Gear -> Curios

`travellersgear.api.ITravellersGear` (`getSlot`: cloak, shoulder, vambraces, title), `TravellersGearAPI.getExtendedInventory`. Map the four slots onto
Curios slot types (`back`, `body`, `hands`, `charm`) and reuse `CuriosBaubles` for ticking and equip callbacks. Small; users are a handful of
1.7.10 magic add-ons (from memory: Witching Gadgets, Thaumic Exploration's cloaks). Later.

### A7. Mekanism gas API -> Mekanism chemical capability

`mekanism.api.gas.IGasHandler`, `ITubeConnection`, `GasStack`, `GasRegistry` (1.7.10 and 1.12.2). Adapter in `CapabilityRules` to Mekanism 1.21.1's
chemical handler capability (from memory: `IChemicalHandler` since Mekanism 10.7). Users outside Mekanism itself are few (Mekanism Generators and
add-ons), so the case is a pack with both a legacy and a modern Mekanism, which is rare. Licence MIT, stable API. Later, low.

### B3. Legacy mob drops as entity loot tables

Write a loot table per legacy entity type whose only entry is a layer entry type that runs the legacy drop code (`dropFewItems`, `dropRareDrop`,
equipment drops) under the loot context's looting level, the same idea as `legacyconnector:legacy_recipe`. Then LootJS scripts, other mods'
global loot modifiers (bonus drops, head drops, Apotheosis-style affix drops, from memory) and `/loot` apply to legacy mobs. Medium cost; risk:
legacy drop code that reads entity state at death must run with the entity still valid. No dependency. Lootr needs nothing new for chests the layer
already gives a loot table; chests that legacy structure code fills slot by slot stay outside Lootr (no loot table to defer).

### B4. Better Combat and Epic Fight weapon data

Data only: `data/<ns>/weapon_attributes/<item>.json` with `"parent": "bettercombat:sword"` (or `axe`, `spear`, `claymore` by legacy class:
`ItemSword`, `ItemAxe`, reach-extending items) for legacy weapons; Epic Fight has a similar datapack weapon capability (from memory). Generic by
legacy class, small. Players with Better Combat would get swing animations and combos with legacy swords instead of the default one-hand attack.

### B5. Iris block ids for legacy blocks

Shader packs assign effects (waving plants and leaves, emissive ores, water) by block id in `block.properties`; legacy blocks match nothing.
Two routes: (1) if Iris accepts block tags in `block.properties` (from memory, uncertain), packs that use `#minecraft:leaves` style entries already
see legacy leaves through the tags `Data1710` writes, and nothing is needed; (2) otherwise give each legacy block the id of a vanilla template
block (leaves -> oak leaves, crops/plants -> short grass or wheat, light-emitting full blocks -> glowstone) by adding entries to Iris's block id
map after it loads a pack (Iris internals through reflection, like `compat/IrisState.java`). Visible to every shader user (Iris MR 202.0 M);
risk: internal API, re-check on each Iris update. Check route (1) first.

### B6. Claims and protection (Open Parties and Claims, FTB Chunks)

No bridge to their APIs: legacy mods had no claim API worth translating (FTB Utilities 1.12's claims are its own mod). What matters is that claims
see legacy actions: audit that (a) legacy `BlockEvent.BreakEvent`/`PlaceEvent`/`PlayerInteractEvent` posts reach NeoForge listeners so a claim mod can
cancel them, (b) legacy fake players carry a stable name/UUID (OPAC can trust fake players by name, from memory), (c) legacy explosions fire
`ExplosionEvent.Detonate`. Legacy machines that change blocks without any event did the same on 1.7.10, so that is not a layer bug. Chunk loading
needs nothing: legacy tickets force chunks through `ServerLevel.setChunkForced` (`legacyconnector/v1_7_10/net/minecraftforge/common/ForgeChunkManager.java:385`).

### Other later items (one line each)

- MineTweaker 3 original compiler beside CraftTweaker for 1.7.10 ModTweaker scripts (the 1.12.2 route exists; `mods.*` statements are logged
  and skipped today).
- Lang entries for legacy dimension names so map mods show "Twilight Forest" rather than `dim_7`.
- Polymorph's API for legacy crafting blocks (Tinkers' crafting station, Forestry worktable) if conflicts are reported there.
- Carry On: test hosted tile entities' save/load round trip and tag the ones that fail.
- Legacy energy APIs without adapters (1.12.2 IC2 EU, BuildCraft MJ `buildcraft.api.mj`, Tesla `net.darkhax.tesla.api`): layer work under the
  capabilities rule of CLAUDE.md, not a library question, noted because modern pipes and Jade bars depend on it.

## Already done (no new work)

Baubles -> Curios, NEI -> JEI and EMI, JEI 4 -> JEI, Waila -> Jade, Patchouli 1.12, Forestry 4 -> Forestry CE, CoFH RF/Redstone Flux -> FE,
IC2 EU and BuildCraft MJ (1.7.10) -> FE, CraftTweaker 4 and MineTweaker 3 -> CraftTweaker, Better Questing and HQM -> FTB Quests, Thaumcraft 4/6 API
-> Thaumaturge, Tinkers' -> Modern Foundry/Neo Tinkers', Fluidlogged API -> waterlogging, MixinBooter and GTNH Mixins, RPLE -> Colorful Lighting,
Pehkui sizes, TerraBlender and Biolith biomes, Continuity CTM, Scala and Forgelin, Iris/Sodium render paths, villager trades through
`VillagerTradesEvent`, chest loot and fishing loot as loot tables and modifiers, structures as registered structures, ore and crop `c:` tags,
capabilities for items, fluids and energy, and the whole 1.20.1 native-library table.

## Rejected (one line each)

- Applied Energistics 2 add-on API (rv2/rv3/rv6) on modern AE2: the grid, storage-channel and crafting APIs changed completely; a bridge would be a
  rewrite. Capabilities already let modern AE2 buses read legacy inventories.
- Create as a sink for legacy rotation: no external kinetic-source API; legacy FE reaches Create through FE-to-SU add-ons.
- REI next to JEI/EMI: packs that use REI usually also run JEI; revisit only on a report.
- Accessories next to Curios: Curios is the common slot API; revisit if Accessories-only packs report Baubles items without slots.
- JourneyMap/Xaero waypoint APIs: very few legacy users (1.12.2 JourneyMap client API); waypoint mods of 1.7.10 were their own map mods.
- GeckoLib, Player Animator, Azurelib: legacy mods ship Java models (see `Library-Candidates.md`).
- Cloth Config, YACL, Configured, Forge Config API Port: the layer's own config screens are enough.
- Fusion, Athena: Continuity format plus the runtime fallback covers connected textures.
- ModernFix, FerriteCore, Embeddium, Sodium Extra, ImmediatelyFast, EntityCulling, MoreCulling: no API to hook; they stay in the graphical test set.
- Distant Horizons API, Chunky: no API to feed; they only stress legacy generators (thread safety, speed), which is a test item.
- Veinminer, Controlling, Searchables, Mouse Tweaks, Inventory Profiles Next: work through tags, key mappings and menus the layer already emits.
- Lithostitched, YUNG's API, Structure Gel API, Integrated API, Structure Pool API: aimed at their authors' own data-driven structures; nothing for
  legacy code-built structures beyond what the structure sets already give.
- Serene Seasons, Tough As Nails, Thermoo, Diet: need season/temperature data legacy mods do not have; guessing per mod breaks the generic rule.
- Sound Physics Remastered, Ambient Sounds: work on any sound event; legacy sounds are sound events.
- Immersive Portals, Dimensional Doors: no shared dimension framework to feed.
- Lightman's Currency and other economy/placeholder APIs: no legacy API with users.
- Code-sharing libraries of modern mods (Architectury, Balm, Collective, Puzzles Lib, Bookshelf, owo-lib, Moonlight, CreativeCore, Konkrete, Melody,
  Iceberg, Resourceful Lib, Citadel, GlitchCore, Zeta, Kiwi, MRU, Cristel/Prism Lib, Shatterbyte Lib, Forgified Fabric API): they matter only for
  the 1.20.1 lane, which `libraries.tsv` already handles.
- Forge Multipart / CB Multipart: unrelated to the legacy classes old jars call (see `Library-Candidates.md`).
- Simple Voice Chat, Essential, Cobblemon, Waystones, Supplementaries, Quark and similar content or client mods in the top 200: no API a legacy mod
  could be fed into.

## How the list was gathered

Modrinth: `/v2/search` with facets `categories:library`, `categories:neoforge`, `versions:1.21.1`, sorted by downloads (first 200 hits), and the
same without the library facet (first 200 mods), plus `/v2/projects` for 120 named slugs (downloads, licence, loaders, last update), all on
2026-12-13 with a generic User-Agent. CurseForge: totals for 37 named projects from `api.cfwidget.com` on 2026-12-13; CurseForge's own API was not
called. Not obtainable: FTB Chunks, FTB Quests and FTB Ranks (cfwidget returned an empty body twice; they are not on Modrinth under those slugs,
from memory FTB publishes only on CurseForge), and 1.21.1-only install counts (both sources give totals over all versions and loaders, so the
figures overstate 1.21.1 use, most for old mods such as JourneyMap or AttributeFix). Repository state was read from `LibraryBridges.java`,
`compat/CompatLibraryBridges.java`, `forward/1.20.1/libraries.tsv`, `docs/wiki/Bridges.md`, `docs/wiki/Library-Candidates.md`,
`docs/wiki/Rendering.md`, `docs/wiki/World-Generation.md` and greps of `src/main/java` and `loader/src/main/java` (file references in the tables).
Not checked: the actual API signatures of TOP 1.12, CC: Tweaked 1.21.1, Mekanism's chemical API, Better Combat's weapon attribute format, Iris's
`block.properties` tag support, NeoForge 21.1's damage container method names and `Tags` names (all marked "from memory"), and how many legacy
mods use each legacy API (no legacy jars are on this machine; a `tools/compat/probe.py` pass over a corpus with a reference count per API package
would give real numbers). Nothing in this file was run in a game.
