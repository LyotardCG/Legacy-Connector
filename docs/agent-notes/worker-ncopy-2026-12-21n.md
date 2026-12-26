# Worker ncopy: could the old game's own code fill the stubs? (measurement)

Question (contributor's idea): copy a stubbed Minecraft method from the player's own old jar at translation time instead of leaving an empty stub. This is a measurement only;
the loader does nothing new in the game. Tool: `tools/compat/copy_survey.py`, Gradle task `copySurvey`, rules `loader/.../tools/copysurvey/CopyRules` (wiki Development, "Copy survey").

**Result: do not build the copier; write the few useful members by hand.** 34 rows over nine versions, no member serves more than 3 mods, 4 of about 1540 mods would lose their last stub.

## Numbers (2026-12-22, locally available jars, limit 40 methods)

| Version | Mods | Stubbed members | Other mods' API | Not in the old game | Forge's own | Refused | Copyable | Mods using them | Mods without a lossy stub: now | with copies |
|---|---:|---:|---:|---:|---:|---:|---:|---:|---:|---:|
| 1.7.10 | 460 | 664 | 394 | 139 | 32 | 94 | 2 | 2 | 336 | 336 |
| 1.12.2 | 781 | 2854 | 1946 | 451 | 94 | 324 | 25 | 19 | 538 | 542 |
| 1.6.4 | 106 | 197 | 116 | 16 | 8 | 52 | 3 | 2 | 59 | 59 |
| 1.5.2 | 39 | 147 | 115 | 5 | 7 | 18 | 1 | 2 | 17 | 17 |
| 1.4.7 | 28 | 94 | 67 | 6 | 8 | 12 | 1 | 1 | 10 | 10 |
| 1.2.5 | 45 | 366 | 184 | 175 | 1 | 5 | 1 | 1 | 22 | 22 |
| 1.3.2 | 24 | 429 | 154 | 253 | 12 | 10 | 0 | 0 | 8 | 8 |
| 1.1 | 31 | 52 | 18 | 22 | 0 | 12 | 0 | 0 | 17 | 17 |
| 1.0 | 29 | 371 | 19 | 333 | 0 | 17 | 1 | 1 | 13 | 13 |

The rest is stub already right, answered at run time, or without a body. 1.2.5, 1.3.2, 1.1 and 1.0 are judged against the 1.4.7 jar they are hosted as, not against their own: weak rows.
"Not in the old game" was checked on 1.7.10, 1.12.2 and 1.6.4: coremod hooks, other mods' or CraftBukkit classes and wrong-version jars; no member was missed through its name.
Size limit on 1.12.2: 1 method 18, 3 methods 23, 5 to 10 methods 24, 20 or more 25; it is not what holds the idea back.

One rule relaxed on 1.12.2 (324 refused; such copies would not be right, the state they read is not in the shim): INSTANCE_STATE 95 more, CLIENT 43, STATIC_STATE 12, GAME_OBJECT 6,
OVERRIDDEN 1, any other 0. INSTANCE_STATE and CLIENT together 231. 46 stay refused with every rule off (they reach a stub or are too large).

## Copyable members, for writing by hand

1.12.2, 3 mods: `TileEntityHopper.getCaptureItems`. 2 mods: `TileEntityHopper.putDropInInventoryAllSlots`. 1 mod each: `Block`/`BlockContainer.getStateAtViewpoint` (returns the state),
`EntityMinecart.getComparatorLevel` (-1), `MathHelper.normalizeAngle`, `PlayerList.addWhitelistedPlayer`, `removePlayerFromWhitelist`, `getWhitelistedPlayerNames`, `getAvailablePlayerDat`,
`changePlayerDimension`, `EntityPlayer.bedInRange`, `spawnShoulderEntities`, `EntityEnderman.teleportTo`, `AdvancementProgress.getFirstProgressDate`, `BlockRenderLayer.$VALUES`,
`ResourceLocation$Serializer`, `CryptManager` (`createNewSharedKey`, `decodePublicKey`, `getServerIdHash`, `encryptData`): all a few lines. Longer: `FlatGeneratorInfo.getLayersFromString`,
`ItemFireworkCharge.addExplosionInfo`, `Advancement$Builder.readFrom`. `AdvancementTreeNode.layout`: not as a copy (see below).
1.7.10: `Potion.shouldRenderInvText` (true), `CommandTestForBlock.func_147181_a`. 1.6.4: `BlockRedstoneComparator.func_94490_c`, `BlockTripWire.func_72148_a`,
`WorldType.getBiomesForWorldType`. 1.5.2, 2 mods: `Item.isValidArmor`. 1.4.7 and 1.2.5: `BlockRail.hasPowerBit`. 1.0: `RegionFile.isChunkSaved`.
Refused as copies but one-line forwards by hand: `EntityAnimal.func_110196_bT` (1.6.4, 2 mods; to `func_146082_f(null)`), `EntityMinecart.func_96094_a` (1.5.2; to `setMinecartName`).

## Hand check (old bytecode against the shim)

- First random sample, 15 of 28 copyable on 1.12.2: 2 wrong. All 28: 4 wrong. Then, with the first fixes, the 11 copyable rows of the other versions: 2 wrong. So about one in six before each fix.
- Causes: the shim object is a view of a modern one, so its old-looking fields are empty (`Advancement.copy`, `Advancement$Builder.writeTo`) or not listened to (`EntityAnimal.func_110196_bT`,
  `EntityMinecart.func_96094_a`); an override only the dedicated server has (`MinecraftServer.allowSpawnMonsters`); a write into an object the shim makes anew on every call
  (`AdvancementTreeNode.layout`). There are rules for all but the last, which still counts as copyable: 1 known wrong in the final 34 rows. The rules were fitted to these cases, so new members would do worse.
- 30 random refused (20 on 1.12.2, 10 on 1.7.10 and 1.6.4): 2 too strict (`LanServerInfo`, plain data in a client package; `CommandTestForBlock`'s empty constructor).

## Traps

- Forge's binary patches need commons-io and commons-compress 1.26 in front on a hand-made class path; the Pack200 unpacker closes `System.out`.
- 1.4.7 and 1.5.2 Forge ship whole replaced classes, no binary patches: overlay the universal zip's root classes on the client jar and pass that as `--client`.
- The shim index holds widened classes: "private" has to be read from the old class.
- The numbers here came from the main class run with plain java. The `copySurvey` task was run once through `copy_survey.py` (1.6.4): same verdicts but for the two members of
  `ChestItemRenderHelper`, which batch18 renamed and implemented in between.
- An `mcc$get$` accessor for an enum's `$VALUES` makes the enum's own `values()` a phantom read (generateShimIndex): `Vanilla1122.resolveStatic` answers it for every 1.12.2 enum.

## Written by hand (2026-12-22)

All members of the list above except `AdvancementTreeNode.layout` (it writes positions into view objects the shim makes anew on every call). `ItemFireworkCharge.addExplosionInfo` was already there.
Sister versions:

- `Item.isValidArmor`: 1.5.2 got a bridge row, so a mod's override answers the armour slots too, not only its calls. 1.7.10's base lacked vanilla's pumpkin and skull. 1.12.2's base always
  said false and `getSlotForItemStack` did not know mod armour (mods' own armour slots refused everything); its `canEquip` now asks `isValidArmor` like 1.7.10's.
- `EntityEnderman.teleportTo`: both shims now go through `core/EnderTeleports` (event, landing, sound); the 1.7.10 one had no event and no sound.
- `Potion.shouldRenderInvText`: 1.7.10 has it and the inventory asks it. `CryptManager`: both shims, over the modern `Crypt`.
- `EntityMinecart.getComparatorLevel`: 1.12.2 only (its detector rail answered 0 to comparators, now the cart's signal or contents). Forge 1.7.10 has no such hook (checked in its patched class).
- `TileEntityHopper`: also the two-argument form up to 1.10.2. 1.8.9's unnamed form of `getCaptureItems` is not covered (no mod seen). 1.7.10 has its own (`func_145897_a`, `func_145898_a`).
- `FlatGeneratorInfo.getLayersFromString`: private in the old game; the 1.7.10 one is not written (no mod asks).
- PlayerList's whitelist and player data members: 1.7.10 had them. `RegionFile.isChunkSaved`: 1.12.2 had it.

Found, not changed: 1.12.2 `Block.getBlockFromName` answers air for an unknown name (the registry's default) where the game answered null, so its branch for numeric names never runs.
Every mod's config parsing goes through it: change it with a server run.

## Server checks owed

- 1.12.2: a mod armour piece goes into the armour slot by hand and in a mod's own armour slot; a mod enderman teleports with sound; a comparator behind a detector rail with a chest cart.
- 1.7.10 and 1.5.2: mod armour can still be worn; the effect panel still shows names (client).
