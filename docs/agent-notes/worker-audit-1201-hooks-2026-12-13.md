# Worker: 1.20.1 audit packages "item hooks" and "entity hooks" (2026-12-13)

Audit worklist packages P1/P2 (`override-removed-method`): mod classes that override a Minecraft method 1.21.1 removed or reshaped, so the game never called the mod's code.

## What was done (all table rows plus `OverrideHooks1201`; nothing keyed by mod)

Mechanism: `forward/1.20.1/mc-bridges.tsv` (the translated mod class gets the 1.21.1-shaped method that calls the old one), `mark:`/`self:` rows (the class implements an
interface of the migrate package, through which the layer calls the old method), `mc-calls.tsv` `@special` rows (`super.x()` in the override must not dispatch back into it).

| Member | 1.21.1 | How |
|---|---|---|
| `Item.getUseDuration(ItemStack)` | `(ItemStack, LivingEntity)` | bridge row, argument dropped |
| `Item.isCorrectToolForDrops(BlockState)` | `(ItemStack, BlockState)` | bridge row |
| `Item.canBeHurtBy(DamageSource)` | `(ItemStack, DamageSource)` | bridge row (extra, seen in the subset) |
| `Item.getRarity(ItemStack)` | RARITY component, no hook | `mark:LegacyRaritySource` + `ItemStackLegacyRarityMixin` (HEAD of `ItemStack.getRarity`, re-entry guard so `super.getRarity` reaches the component) |
| `Item.getDefaultAttributeModifiers(EquipmentSlot)` | component / `getDefaultAttributeModifiers(ItemStack)` | `self:` row: the class gets the stack method answered by `OverrideHooks1201.itemAttributes` (six slots, UUID to id, a modifier in all six slots is ANY); items whose prototype already has the component (sword/tool constructors) never ask it, so an `ItemAttributeModifierEvent` listener (HIGHEST) replaces the prototype's modifiers by the override's (a stack's own component wins). UUID base attack damage/speed map to `Item.BASE_ATTACK_*_ID` (`HolderCompat.modifierId`, and back in `modifierUuid`) so tooltips show the green "+x" |
| `LivingEntity.getMobType()` | tags | bridge to `isInvertedHealAndHarm()` (UNDEAD), `mark:` interface so `getMobType()` calls on Minecraft types see the override, `@special` row for `super` |
| `Entity.getPassengersRidingOffset()`, `getMyRidingOffset()` | `getPassengerAttachmentPoint(Entity, EntityDimensions, float)`, `getVehicleAttachmentPoint(Entity)` | bridges returning `(0, offset, 0)` / `(0, -offset, 0)`; `mark:` interfaces for the call side; `@special` rows |
| `Entity.lerpTo(DDDFFIZ)` | `(DDDFFI)` | bridge, `teleport` passed as true (as the call side does) |
| `Mob.canBeLeashed(Player)` | `canBeLeashed()` | `self:` row, nearest player within 16 blocks, Minecraft's own answer when the override reads a player and nobody is near; `@special` row for `super` |
| `Entity.ignoreExplosion()` | `(Explosion)` | bridge row |
| `LivingEntity.getExperienceReward()` | `getBaseExperienceReward()` | bridge row |
| `Raider.applyRaidBuffs(int, boolean)` | `(ServerLevel, int, boolean)` | bridge row |
| `Entity.getEyeHeight(Pose, EntityDimensions)` of a plain entity | dimensions | bridge row to `getDimensions(Pose)` (the living-entity row existed); name `getStandingEyeHeight` too |

Super calls: the existing marker machinery (`SuperCalls`, `forwardMarkedSuper`) covers every row that has a bridge method and a call-side helper (`getUseDuration`, `getExperienceReward`,
`ignoreExplosion`...). Rows with `mark:`/`self:` and no bridge method use `@special` helper rows that do not dispatch (`MiscCompat.superMobType`,
`superMyRidingOffset`, `EntityCompat.superPassengersRidingOffset`, `OverrideHooks1201.superCanBeLeashed`).

## Not done

- `getMobType` as entity type TAGS: smite, bane of arthropods, impaling and `#minecraft:undead` queries of vanilla code still see a mod undead mob as untagged
  (only potion inversion, `isInvertedHealAndHarm`, follows the override). The tag route needs the entity class of each registered type at data load
  (the factory is a lambda; `Builder.of` call sites could record the class, plus the constant the override returns): not started.
- `Item.isFireResistant()`, `Item.canBeDepleted()`: per-item components (FIRE_RESISTANT, MAX_DAMAGE) need a construction-time helper; 2 + 5 mods in the subset.
- Not run: `applyRaidBuffs`, `lerpTo` with a real passenger mob (the probe only calls them), anything on a client (tooltip colours of the base attack modifiers, rarity colours,
  seat heights, leash feel).
- `Entity.getTeam()` (Team to PlayerTeam), `Recipe.getId()`, particles: other packages.

## Verification

- Loader unit tests: `Hooks1201BridgeTest` (one test per bridged member plus the super-call rows), `Mc1201TablesAuditTest` (mark rows have no new method by design).
- Headless server runs with `tools/dev/server-scripts/hooks-1201-probe.js`: for every item/entity type of the mods in `run-subtest/mods`, the 1.21.1 route (stack.getUseDuration, `stack.getAttributeModifiers`, `stack.getRarity`,
  `ent.isInvertedHealAndHarm`, `getPassengerRidingPosition`, `getVehicleAttachmentPoint`, `canBeLeashed()`, `ignoreExplosion(null)`, `getExperienceReward(level, null)`) against the
  mod's own old-signature method called by reflection. Results in the final report.
- Audit before/after on 28 corpus + issue jars: see the final report.
