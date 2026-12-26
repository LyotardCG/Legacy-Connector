# Estimate: Fabric mods of 1.20.1 (then 1.19.2, 1.18.2, 1.16.5) on NeoForge 1.21.1

The lane: a Fabric mod of an old version goes intermediary 1.20.1 -> Mojang 1.20.1 names -> the Minecraft part of `forward/1.20.1` -> the Fabric API delta
(`forward/fabric-1.20.1`) -> intermediary 1.21.1 -> Sinytra Connector with Forgified Fabric API. This page says which mods that reaches and what they need.

**Measured** here means: counted from Modrinth's API or from the class files on 2026-12-23. Nothing on this page was translated, loaded or played. What is an
estimate is called one. Tools: `tools/compat/fabric_only_mods.py` (which mods), `tools/compat/fabric_needs.py` (what they need). Sections 1 to 4 are the state before any row was written; section 5 says what is done.

## 1. What the lane is worth

Counted: projects whose files for the version run on Fabric or Quilt only (no Forge or NeoForge file for that version), and that have no Fabric, Quilt or NeoForge
build for 1.21.1. Ranked by Modrinth's total downloads.

| | 1.20.1 | 1.19.2 | 1.18.2 | 1.16.5 |
|---|---:|---:|---:|---:|
| Fabric projects on Modrinth | 18,666 | 7,832 | 5,676 | 3,242 |
| looked at (most downloaded) | 4,000 | 2,000 | 2,000 | 2,000 |
| downloads of the last one looked at | 97,889 | 176,967 | 59,650 | 3,732 |
| only on Fabric there, first 100 / 500 / 1,000 | 0 / 5 / 21 | 0 / 8 / 40 | 0 / 10 / 62 | 1 / 28 / 82 |
| ... first 2,000 | 109 | 166 | 188 | 262 |
| ... first 4,000 | 306 | | | |
| of all looked at: content mods | 194 | 90 | 103 | 153 |
| libraries | 27 | 17 | 23 | 15 |
| client utilities / performance (not a target) | 66 / 19 | 43 / 16 | 47 / 15 | 78 / 16 |
| share of all downloads looked at | 1.69 % | 1.55 % | 1.63 % | 1.16 % |
| downloads of that version's own files, content mods | 135.2 M | 13.3 M | 2.5 M | 1.0 M |
| content mods and libraries with a Fabric or Forge 1.20.1 build too | all | 86 of 107 | 104 of 126 | 98 of 168 |
| ... for which 1.19.2 is the newest | | 21 | 20 | 26 |
| ... for which 1.18.2 is the newest | | | 2 | 27 |
| ... that need 1.16.5 itself | | | | 17 |

In plain words:

- **The number is small at the top and does not vanish further down.** None of the 100 most downloaded Fabric mods of 1.20.1 needs the lane, 5 of the first 500 and 21
  of the first 1,000 do, about one in ten from rank 1,000 on. Together they are 1.7 % of the downloads.
- **Of the 194 content mods of 1.20.1, 149 are left** after taking away 17 with a build for 1.21 (that Connector may load as it is: untested) and 30 for which another
  project of the same name has a 1.21.1 build (the two groups overlap by 2). The most used of the 194 are in that second group: Create Fabric, Farmer's Delight Fabric,
  Cultural Delights Fabric are ports of mods that exist for NeoForge 1.21.1. The match is by name only and misses some (the unofficial Twilight Forest port).
- Those 149 have 93.4 million downloads of 1.20.1 files; 33 have more than a million, 132 more than 100,000. 50 of them had their last 1.20.1 file in 2023, 49 in 2024,
  18 in 2025, 31 in 2026.
- **1.20.1 is the lane; 1.19.2, 1.18.2 and 1.16.5 add little of their own.** Most mods that are Fabric-only there have a 1.20.1 build, which is the better source.
  Only 21 content mods and libraries (first 2,000) need a 1.19.2 lane, and 2 a 1.18.2 lane. For 1.16.5 it is 17 of 168, the most used of them with 18,804 downloads of its 1.16.5 files.
- Modrinth's downloads count what a modpack launcher fetches. Several mods of the list are small add-ons written for one pack (transmog add-ons, fixes "for Prominence"),
  so a high number does not always mean that players choose the mod. That is a reading of the list, not a measurement.
- Not seen: mods that are only on CurseForge or GitHub, forks and successors under another name.

## 2. The 60 content mods and libraries used most

Without those that have a 1.21 build or a namesake with a 1.21.1 build, by downloads of their 1.20.1 files. The three "open" columns count the different names of section 3 the
jar uses that have no counterpart and no table row (its nested libraries not included).

| Mod | Downloads of 1.20.1 files | Last 1.20.1 file | Mixins | Open: Fabric API | Open: Minecraft | Open: mixins | Notes |
|---|---:|---|---:|---:|---:|---:|---|
| [Dawn API](https://modrinth.com/mod/dawn) | 5,848,945 | 2023-06-23 | 6 | 33 | 0 | 0 | library |
| [Nethers Delight Refabricated](https://modrinth.com/mod/nethers-delight-refabricated) | 4,242,729 | 2024-05-12 | 5 | 2 | 0 | 1 | port of a Forge mod |
| [Windchimes](https://modrinth.com/mod/windchimes) | 3,474,704 | 2023-07-24 | 0 | 0 | 0 | 0 |  |
| [AutoTag](https://modrinth.com/mod/autotag) | 3,292,457 | 2023-07-07 | 0 | 0 | 0 | 0 | library |
| [Minecraft Backrooms Found Footage](https://modrinth.com/mod/minecraft-found-footage) | 2,632,594 | 2026-06-17 | 72 | 14 | 0 | 3 | Cardinal Components |
| [AutoSlabs](https://modrinth.com/mod/autoslabs) | 2,439,082 | 2023-09-08 | 7 | 0 | 0 | 0 |  |
| [Better Compressed Blocks](https://modrinth.com/mod/better-compressed-blocks) | 2,318,129 | 2024-02-15 | 0 | 3 | 0 | 0 | build for 26.4.1 |
| [Forgotten Graves](https://modrinth.com/mod/forgotten-graves) | 2,208,567 | 2026-02-11 | 6 | 16 | 1 | 0 | Cardinal Components |
| [ARRP](https://modrinth.com/mod/arrp) | 2,125,666 | 2024-01-09 | 2 | 0 | 0 | 0 | library, build for 26.1.2 |
| [Mobs Attempt Parkour](https://modrinth.com/mod/mobs-attempt-parkour) | 2,013,430 | 2023-12-21 | 1 | 0 | 0 | 0 |  |
| [Polymorphic Tom's Simple Storag](https://modrinth.com/mod/polymorphic-toms-simple-storag) | 2,009,951 | 2025-08-08 | 4 | 4 | 0 | 0 |  |
| [Simply Skills](https://modrinth.com/mod/simply-skills) | 1,963,025 | 2025-03-09 | 16 | 13 | 0 | 1 |  |
| [UMU Little Maid](https://modrinth.com/mod/umu-little-maid) | 1,838,728 | 2023-07-23 | 23 | 12 | 4 | 2 | Cardinal Components |
| [Prominence OST](https://modrinth.com/mod/prominence-ost) | 1,724,650 | 2023-12-07 | 0 | 0 | 0 | 0 |  |
| [FakerLib](https://modrinth.com/mod/fakerlib) | 1,700,422 | 2025-07-30 | 12 | 12 | 0 | 1 | library |
| [Bewitchment](https://modrinth.com/mod/bewitchment) | 1,655,732 | 2024-10-17 | 80 | 10 | 4 | 5 | Trinkets, Cardinal Components |
| [Tree Hollows](https://modrinth.com/mod/tree-hollows) | 1,621,336 | 2023-09-16 | 1 | 0 | 0 | 0 |  |
| [Death Knights (RPG Series)](https://modrinth.com/mod/death-knights) | 1,578,208 | 2025-01-21 | 4 | 3 | 0 | 0 |  |
| [Spelunker](https://modrinth.com/mod/spelunker) | 1,541,667 | 2023-06-20 | 10 | 7 | 0 | 1 |  |
| [Wildlife (Fabric)](https://modrinth.com/mod/wildlife-fabric) | 1,490,857 | 2023-08-08 | 0 | 5 | 0 | 0 |  |
| [Pick Up Me](https://modrinth.com/mod/pickup-me) | 1,470,231 | 2023-06-15 | 4 | 0 | 0 | 0 |  |
| [Zenith](https://modrinth.com/mod/zenith) | 1,456,161 | 2025-06-11 | 90 | 34 | 8 | 10 | Porting Lib |
| [Tierify](https://modrinth.com/mod/tierify) | 1,438,185 | 2024-10-11 | 22 | 11 | 0 | 0 |  |
| [Eternal Attributes](https://modrinth.com/mod/eternal-attributes) | 1,434,142 | 2025-01-18 | 1 | 0 | 0 | 0 |  |
| [Couplings](https://modrinth.com/mod/couplings) | 1,419,080 | 2023-07-14 | 4 | 8 | 0 | 3 |  |
| [Exp Ores](https://modrinth.com/mod/exp-ores) | 1,410,733 | 2024-07-06 | 0 | 6 | 0 | 0 |  |
| [Zenith Attributes](https://modrinth.com/mod/zenith-attributes) | 1,407,926 | 2024-12-28 | 18 | 11 | 0 | 0 | Porting Lib, Cardinal Components |
| [Archon](https://modrinth.com/mod/archon) | 1,373,546 | 2025-04-23 | 17 | 21 | 5 | 1 | Cardinal Components |
| [Create Fabric Sodium Fix](https://modrinth.com/mod/create-fabric-sodium-fix) | 1,366,023 | 2024-02-18 | 38 | 24 | 20 | 4 | fork of Create Fabric; Create has a NeoForge 1.21.1 build, Porting Lib |
| [Pockets](https://modrinth.com/mod/pockets) | 1,325,589 | 2023-07-16 | 4 | 0 | 0 | 0 |  |
| [Time & Wind](https://modrinth.com/mod/time-wind) | 1,290,118 | 2023-12-18 | 8 | 4 | 0 | 1 | Forge build for 1.20.4 |
| [Amarite](https://modrinth.com/mod/amarite) | 1,282,289 | 2023-08-25 | 22 | 17 | 1 | 3 | Trinkets, Cardinal Components |
| [Fzzy Core](https://modrinth.com/mod/fzzy-core) | 1,278,845 | 2024-04-28 | 6 | 8 | 2 | 0 | library, Kotlin |
| [Caracal mob](https://modrinth.com/mod/caracal_mob) | 1,248,751 | 2023-07-02 | 0 | 4 | 0 | 0 |  |
| [LiLaC](https://modrinth.com/mod/lilac) | 1,219,328 | 2023-09-24 | 0 | 0 | 0 | 0 | library, Kotlin |
| [PatchouliButton](https://modrinth.com/mod/patchoulibutton) | 1,148,306 | 2023-08-29 | 3 | 6 | 0 | 0 |  |
| [Crop Growth Modifier](https://modrinth.com/mod/crop-growth-modifier) | 1,121,062 | 2024-04-27 | 1 | 0 | 0 | 0 |  |
| [All The Fan Made Discs](https://modrinth.com/mod/all-the-fan-made-discs) | 1,092,418 | 2024-05-09 | 0 | 1 | 0 | 0 |  |
| [CompleteConfig](https://modrinth.com/mod/completeconfig) | 1,049,817 | 2023-12-06 | 0 | 0 | 0 | 0 | library |
| [Chunk Save Fix](https://modrinth.com/mod/chunk-save-fix) | 1,046,835 | 2025-01-23 | 1 | 0 | 0 | 0 |  |
| [way2wayfabric](https://modrinth.com/mod/way2wayfabric) | 960,406 | 2024-01-02 | 0 | 0 | 0 | 0 | library, Kotlin |
| [Just Enough Farmer's Recipes](https://modrinth.com/mod/just-enough-farmers-recipes) | 949,905 | 2024-06-16 | 0 | 0 | 0 | 0 | library |
| [Amethyst Imbuement](https://modrinth.com/mod/amethyst-imbuement) | 919,744 | 2024-09-10 | 54 | 23 | 14 | 3 | Kotlin, Trinkets |
| [Glass Armor](https://modrinth.com/mod/glass-armor) | 905,780 | 2023-06-08 | 0 | 3 | 0 | 0 |  |
| [Infinite Banner Patterns](https://modrinth.com/mod/infinite-banner-patterns) | 880,931 | 2023-12-20 | 4 | 0 | 0 | 0 |  |
| [Amethyst Core](https://modrinth.com/mod/amethyst-core) | 859,674 | 2024-04-22 | 4 | 8 | 1 | 0 | library, Kotlin |
| [CTOV - Villagers Plus Compat](https://modrinth.com/mod/ctov-villagers-plus-compat) | 858,655 | 2023-06-22 | 0 | 0 | 0 | 0 |  |
| [Where Are My TMs](https://modrinth.com/mod/where-are-my-tms) | 844,839 | 2023-12-31 | 0 | 7 | 0 | 0 | Kotlin |
| [Icarus x Transmog compat](https://modrinth.com/mod/icarus-x-transmog-compat) | 816,137 | 2026-04-14 | 2 | 0 | 0 | 0 |  |
| [Gun Scaling](https://modrinth.com/mod/gun-scaling) | 810,061 | 2026-03-02 | 6 | 0 | 0 | 0 |  |
| [TravellersBackpack-Transmog-Compat](https://modrinth.com/mod/travellersbackpack-transmog-compat) | 799,303 | 2026-02-11 | 1 | 0 | 0 | 0 |  |
| [Convenient Name Tags](https://modrinth.com/mod/convenient-name-tags) | 780,564 | 2023-10-01 | 5 | 5 | 0 | 0 |  |
| [The Twilight Forest Unofficial](https://modrinth.com/mod/the-twilight-forest-unofficial) | 754,069 | 2024-12-21 | 19 | 20 | 26 | 1 | port; the original has a NeoForge 1.21.1 build, Porting Lib, Cardinal Components |
| [VitalityFix](https://modrinth.com/mod/vitalityfix) | 662,714 | 2026-01-13 | 1 | 0 | 0 | 0 |  |
| [Cable Fixes for Prom](https://modrinth.com/mod/cable-fixes-for-prom) | 656,496 | 2026-06-27 | 4 | 0 | 0 | 0 |  |
| [OPAC-Fixes](https://modrinth.com/mod/opac-fixes) | 653,821 | 2026-10-10 | 8 | 0 | 0 | 0 |  |
| [QuickShulker](https://modrinth.com/mod/quickshulker) | 653,674 | 2023-06-17 | 5 | 8 | 0 | 0 |  |
| [SMWYG-Fix](https://modrinth.com/mod/smwyg-fix) | 651,737 | 2026-08-29 | 5 | 0 | 0 | 0 |  |
| [Clutter: Archeology Plus](https://modrinth.com/mod/archeology-plus) | 643,963 | 2023-09-25 | 5 | 11 | 0 | 2 |  |
| [Wearable Lanterns](https://modrinth.com/mod/wearable-lanterns) | 634,438 | 2024-04-30 | 1 | 7 | 0 | 0 |  |

## 3. What they need (offline scan)

Scanned: 90 jars in the gitignored `test-mods-fabric-1201/` (57 of the 60 mods above as new downloads, 3 that came as dependencies of others, and the libraries they
require; 2 Quilt-only jars were left out). Names go to Mojang 1.20.1 names, then through the class renames of `forward/1.20.1/mc-classes.tsv`. "Open" is a name that
1.21.1 (or Forgified Fabric API 0.116.15+2.3.6+1.21.1) lacks and no table row names. "Covered" only says that a row exists, not that its helper is right for a Fabric mod.
Reflection and strings are not seen.

| | jars of 90 | of the 60 mods |
|---|---:|---:|
| no open name at all | 35 | 25 |
| open Fabric API names | 53 | 35 |
| open Minecraft names | 22 | 11 |
| open mixin targets or members | 25 | 16 |
| has mixins | 67 | 45 |
| has an access widener | 31 | |

"No open name" is not "works": it is the same measure as the link rate of the Forge lanes. Compared with Forge, two things are better than expected: the Minecraft tables
of the Forge lane already name 1,126 of the changed members these mods call and 85 of the methods they override, against 33 and 36 that are open; and the loader API
(`FabricLoader`, `ModContainer`, entry points, metadata) has **no** gap.

### 3.1 Fabric API

71 jars name 322 different Fabric API classes, 679 members. 16 classes, 89 members and 14 callback shapes are gone, and they fall into few groups:

| Group | jars | the only Fabric API gap of | what changed |
|---|---:|---:|---|
| Networking | 37 | 16 | channels by `ResourceLocation` with a `FriendlyByteBuf` are payload types now: `registerGlobalReceiver`, `send`, `PlayChannelHandler`, `PacketSender.sendPacket`, `FabricPacket`/`PacketType` |
| `FabricItemSettings` | 21 | 4 | class gone; `Item.Properties` |
| Loot events (v2) | 12 | 2 | `LootTableEvents.Modify`/`Replace` lost the resource and loot managers and the id is a `ResourceKey` |
| HUD and world render callbacks | 10 | 0 | `float` tick delta is a `DeltaTracker` |
| Item tooltip callback | 9 | 0 | a `TooltipContext` parameter more |
| Data generation providers | 9 | | registry lookup future in the constructors; never runs in a game |
| `FabricBlockSettings` | 8 | 0 | `copy` returns another type, `drops`/`dropsNothing` |
| Screen handlers | 8 | 0 | `ExtendedScreenHandlerType` needs a stream codec, the factory answers an object instead of writing a buffer; `ScreenHandlerRegistry` gone |
| Resource conditions | 8 | 1 | JSON predicates are codecs now |
| Transfer API | 4 | 0 | variants carry components, not NBT; `Storage.exactView`, `simulateInsert`/`simulateExtract` gone |
| Custom ingredients | 4 | 0 | JSON and buffer methods are codecs |
| Model loading, equipment slot provider | 4 each | 0 | `ModelLoadingRegistry` gone, context `id()` renamed; one parameter more |
| Attribute modifier callback, dimensions, mining level, criterion registry | 3, 2, 1, 1 | 0 | classes gone |

### 3.2 Libraries

Compared by name with the newest 1.21.1 build (NeoForge build when there is one): classes and members the mods use that it lacks.

| Library | jars | 1.21.1 build | gone |
|---|---:|---|---|
| Cloth Config / AutoConfig | 22 | NeoForge | nothing |
| Mod Menu | 20 | Fabric | nothing |
| Trinkets | 16 | Fabric | 1 member (`SlotAttributes.getUuid`) |
| REI | 13 | NeoForge | 1 real member (`EntryComparator.nbt`) |
| EMI | 13 | NeoForge | 2 members (`Comparison.compareNbt`, `EmiReloadLog.error`) |
| Cardinal Components | 11 | Fabric | **all 23 classes**: the package `dev.onyxstudios.cca` is `org.ladysnake.cca` now; its component methods got a registry lookup |
| JEI | 10 | NeoForge | 3 classes (Fabric fluid types) in 1 jar |
| Fabric Language Kotlin | 9 | Fabric | nothing |
| Spell Power / Spell Engine | 7 / 3 | NeoForge | 8 of 27 / 33 of 54 classes: a rewrite |
| Patchouli | 6 | NeoForge | nothing |
| Porting Lib | 6 | **none for 1.21.1 on Modrinth** | must be translated with the mod, 20 or more nested modules with many mixins |
| GeckoLib | 4 | NeoForge | 26 of 52 classes; `forward/1.20.1/lib-classes.tsv` has the moves for the Forge build |
| Architectury | 4 | NeoForge | nothing |
| PAL, Necronomicon, playerAnimator, MidnightLib | 3, 3, 2, 2 | PAL Fabric, the others NeoForge | nothing |
| Forge Config API Port | 2 | NeoForge | 4 classes moved |
| owo-lib | 0 | NeoForge | |
| Reach Entity Attributes (nested in 9), ARRP, AutoTag, Fzzy Core, Omega Config, Fabric ASM (`mm`, nested in 5) | | no 1.21.1 build found | translate with the mod; 1.21.1 has its own reach attributes; Fabric ASM changes game classes by itself |

No jar of the set names Team Reborn Energy. Whether Connector loads the Fabric builds (Mod Menu, Trinkets, Cardinal
Components, Kotlin, PAL) beside a translated mod was not tried.

### 3.3 Minecraft and mixins

Open Minecraft members by jars: `RecipeSerializer.toNetwork` 11 and `Recipe.getId` 9 as overrides (the loader handles recipe serializers in code, so these are probably
answered already), `ShapedRecipe.itemStackFromJson` 6, `ParticleOptions.writeToNetwork`/`writeToString` 6, `AdvancementHolder.getId` 4, `VertexConsumer.defaultColor` 3,
`SetNbtFunction.setTag` 3, `SetEnchantmentsFunction.Builder.withEnchantment` 2; the rest one or two jars each. The table rows are shared with the Forge lane.

Members Fabric API or a library adds to Minecraft classes by interface: `LootTable.Builder.pool` 9 (a loot API extension that is still there),
`ItemStack.getRecipeRemainder` 5, `getComponent` of Cardinal Components 5, Porting Lib's `getCustomData`, `canPerformAction`. They only link when the library is there.

Mixins: 67 jars have 1,263 mixin classes. Only one target class is gone (in Pehkui, in a mixin for other versions). Of 2,157 members that injectors, shadows and accessors
name, 93 are gone without a row (4.3 %) and 231 (10.7 %) have a row. A third of the open names (23 of 67) belong to Pehkui, which has a 1.21.1 build; only
`PlayerList.placeNewPlayer` is shared by 5 jars. An `@At` target inside a method body was **not** checked, so the true number is higher.

## 4. Work list for the Fabric API delta, by jars

1. **Networking** (37 jars, alone enough for 16): one payload type that carries the bytes of any legacy channel; `registerGlobalReceiver`, `registerReceiver`, `unregister*`,
   `send`, `canSend`, `PacketSender.sendPacket`/`createPacket`, stand-ins for `PlayChannelHandler` on both sides, then `FabricPacket`/`PacketType`. Payload types must be known before
   a connection is made, legacy channels are registered at any time: the type has to be registered with the first use of an id.
2. **`FabricItemSettings`** (21) and the changed members of `FabricBlockSettings` (8): a stand-in class over `Item.Properties`; `customDamage`, `equipmentSlot` through FabricItem's own hooks.
3. **Loot table events** (12): adapters for `Modify`, `Replace`, `AllLoaded`.
4. **Callback shapes** (17 jars together): HUD, world render context, tooltip, attribute modifiers, equipment slot, login query.
5. **Screen handlers** (8): `ExtendedScreenHandlerType` over a codec of raw bytes, `ExtendedScreenHandlerFactory`, `ScreenHandlerRegistry`.
6. **Resource conditions** (8), **custom ingredients** (4), **transfer API** (4), **model loading** (4), then dimensions, mining level, criterion registry.
7. Cardinal Components' package move (11): a library table, not Fabric API, but it stops more jars than any group after the third.
8. Data generation (9): only so that the classes link; no behaviour.

Estimate (not a measurement): groups 1 to 5 close the Fabric API gap of most of the 53 jars, because outside data generation they contain nearly every shared name. Mods
built on Porting Lib or Create Fabric (6 jars) stay out of reach longest.

## 5. Done so far (2026-12-23)

Groups 1 to 7 of the list have rows in `forward/fabric-1.20.1/` and helpers in `org/kylebeep/legacyconnector/fabric/v1_20_1/`. **Nothing of it ran in a game**; measured
offline with the tools above and `TranslateFabric`:

| | before | after |
|---|---|---|
| Symbols without a counterpart, 108 jars translated as one set (these 92 and the 16 of the local corpus) | 165 | 145 |
| Networking alone (group 1) | | 154 |
| with item and block settings (group 2) | | 147 |
| with loot events and callbacks (groups 3 and 4) | | 145 |
| with groups 5 to 7 (images and sounds removed from the jars; without these groups also 145 on the same jars) | | 123 |
| with Cardinal Components 6 for 1.21.1 installed and members that mixins add through interfaces counted | | 97 (2 only missing in the measuring setup) |
| The 16 local jars alone | 30 | 18 |
| Jars of the 90 with an open Fabric API name (a changed callback counts here, but is not a missing symbol above) | 53 | 12 |
| Jars of the 90 without any open name in Fabric API, Minecraft and mixins (data generation counts for Fabric API) | 35 | 57 |

9 of the 123 were wrong descriptors in the new fluid and item variant rows, corrected afterwards (`FabricCallRowsTest` checks every call row against its helper);
another 8 were Cardinal Components 6, which was not in that set. Both are out of the last number.

What each does, and its limits:

- **Networking by channel id** (`FabricNetworking`, `FabricClientNetworking`): messages travel as the layer's raw payload (channel id and bytes, the one the Forge lane uses for
  unowned channels), so an id needs no registration before connecting. Receivers run on the game thread, not the network thread. `canSend(id)` says whether the other
  side has Legacy Connector, not whether it listens to that id; `getSendable` and the channel events do not list these ids. A client's message over 64 KiB is dropped (1.20.1: 32 KiB).
- **Item settings**: `FabricItemSettings` is a stand-in over `Item.Properties`; the slot provider and damage handler get their old parameters.
  An item's own `getAttributeModifiers(stack, slot)` (no mod of the sample has one) has no row.
- **Loot table events**: the dropped parameters come back as the resources of the running load and an empty loot data manager.
- **Callbacks**: tooltip, HUD, `WorldRenderContext.tickDelta`, login query start, `ModifyItemAttributeModifiersCallback` (through NeoForge's event).
  `WorldRenderContext.limitTime` and `RegistryEntryRemovedCallback` have no counterpart and stay reported gaps.

- **Cardinal Components 5** (`lib-classes.tsv`, `lib-bridges.tsv`): the classes moved from `dev.onyxstudios` to `org.ladysnake` in version 6, and the NBT methods take the
  registry lookup. Needs Cardinal Components 6 for 1.21.1 installed. Item components, `PlayerCopyCallback` and `PlayerComponent` stay reported gaps (few jars).
- **Screen handlers** (`FabricScreens`): the opening data written to a buffer travels through the codec form of 1.21.1.
- **Resource conditions, custom ingredients, fluid and item variants, model loading** (`FabricConditions`, `FabricIngredients`, `FabricTransfer`, `FabricModels`): old JSON, NBT and
  buffer forms on the codecs. Data files go through the Forge lane's converter (`DataConverter1201`), which also
  turns `fabric:any_mod_loaded`, the per-kind tag conditions and `fabric:nbt` ingredients into their 1.21.1 forms; jars that hold only data are converted too.
- **Libraries** (`FabricLibraries`, `fabric/replaced-libraries.tsv`): a nested library that is installed for 1.21.1 is left out. Cardinal Components 5 and Fabric Language Kotlin
  must be there when a mod needs them; otherwise that mod stays out with a line naming what to install. Classes whose superclass an installed library dropped are named in the report.
- **Data generation** never runs in a player's game: such classes are emptied, not translated. 9 of the 90 jars have open names there; it is the only gap of 7.
  Without it, 5 of the 90 have an open Fabric API name.

**No open name does not mean that a jar works.** 36 of the 90 jars need another mod or library, whose own changes are not measured here. Reading the most downloaded jars
without open names (translated code only, not run):

| Jar | Found |
|---|---|
| dawn 5.0.0 | Nothing found in its entry points and mixins; one injection of the nested terraform sign library is dropped, so modded sign textures need a look |
| windchimes | Nothing found |
| autoslabs | Most likely broken: the nested Statement API rebuilds block states and loses 16 injections and one mixin class |
| mobs_attempt_parkour | Needs the native Fabric Language Kotlin; without it, its only mixin loses its handler and the mod does nothing |
| tree-hollows | Nothing found |
| death_knights (sixth) | Most likely fails while starting: it extends an enchantment class that Spell Power dropped for 1.21.1; its Trinkets attributes have another shape |

**Packs with Forge and Fabric mods of 1.20.1.** Fabric's callbacks hang on Forgified Fabric API's own NeoForge listeners and mixins, the Forge lane posts its own legacy event
classes, which Fabric's listeners do not hear, so each side fires once. One exception was found: the layer repeats `TagsUpdatedEvent` after login for Forge mods, which made
`CommonLifecycleEvents.TAGS_LOADED` fire twice; `FabricTagsLoadedOnceMixin` stops the repeat (not run in a game). Raw messages go to the Fabric receiver first and to the Forge lane
only when none takes them. Loot tables that a legacy hook adds after loading are not seen by Fabric's loot events.

`tools/compat/fabric_api_delta.py` lists the whole difference between the two APIs, used by a mod or not (`--open`: without a row, `--shapes`: callbacks only).
