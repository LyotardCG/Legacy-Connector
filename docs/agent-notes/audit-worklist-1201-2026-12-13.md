# 1.20.1 translation audit: measurement and fix packages (2026-12-13)

Tool: `transform/Audit1201` (docs/wiki/Diagnostics.md, "The 1.20.1 lane"). Run: `GAP1201_TRANSLATED_DIR=<dir> python tools/compat/probe.py <jars> --mc 1.20.1 --no-native --no-history --dry-run --json out.json`
(`gap1201` writes `<jar>.audit.json` next to each translated jar; the probe puts it in the records and `audit_report.py` ranks it into `docs/data/audit-worklist-1.20.1.tsv`).
Nothing here was run in a game client: every row is a lead from bytecode and tables.

## Measured

- 380-jar corpus (`test-mods-1201-corpus`): 342 audited (36 are library/skipped jars the layer replaces), about 25 min for one run (3 GB heap).
- Jars with at least one finding: override-removed-method 129, mixin-dropped 80, soft-link 112, event-never-posted 34, facade-stub 34, soft-link-hot 5, mixin-neutralised 6, reflection-unresolved 2.
- Issue jars (470, 486, 513, 519, 521, 527: 8 jars, Botania r1.10 there is a 1.7.10 jar, ignore its soft links): monsterexpansion 9 removed overrides (getUseDuration, getPassengersRidingOffset,
  ParticleRenderType begin/end, ParticleOptions write*, Recipe.getId), shincolle-kai 9 removed overrides, 2 never-posted events (RenderTickEvent, MissingMappingsEvent), 4 facade stubs.
  The #527 shape (BigMob evaluator overrides) is now forwarded by `mc-bridges.tsv`; the audit reports nothing for it, and a synthetic override of `WalkNodeEvaluator.isDiagonalValid` (4 nodes, not forwarded) is reported (unit test).
- Precision, two samples of 30 random findings (all kinds): first sample 23 of 30 real leads; the false ones were overrides inside mixin classes (3), a Fabric jar the layer does not translate (1),
  deliberate no-ops (`RegisterCapabilitiesEvent.register`), bridged VertexConsumer implementers and datagen providers. All fixed or allowlisted (`audit-allowlist.tsv`), and the pathfinding rows that the
  bridges compared in other descriptors were fixed last (they are gone in the subset re-run). Second sample (after the fixes) 26 of 30 real; the remaining benign shapes are soft links of a mod's own
  mixin accessor/duck interface (now tagged `the mod's own class`) and likely-forwarded ParticleOptions members (see P4).

## Fix packages (rank by mods in the corpus)

Format: member, mods/sites, what 1.20.1 did, what 1.21.1 has, where the fix goes. "Bridge" = a row in `forward/1.20.1/mc-bridges.tsv` (owner, old name, old desc, new name, new desc, argument tokens, return, remember);
"override row" = `mc-overrides.tsv` (rename the override) .

### P1 Item hooks (most mods)
- `Item.getUseDuration(ItemStack)I`: 71 mods / 330 sites. 1.21.1 `getUseDuration(ItemStack, LivingEntity)I`. Bridge row (drop the second argument). Bows, crossbows, food: the use time is wrong today (default 0/72000).
- `Item.getDefaultAttributeModifiers(EquipmentSlot)Multimap`: 39 mods. 1.21.1 reads `DataComponents.ATTRIBUTE_MODIFIERS` from item properties; no override point. Needs a synthesised helper that, at item construction,
  calls the old override for each slot and fills the component (`Mc1201Migration` constructor step); also `SwordItem`/`ArmorItem` variants (12 + 12 mods).
- `Item.isCorrectToolForDrops(BlockState)Z` (11 mods): 1.21.1 `(ItemStack, BlockState)Z`, bridge row. `Item.getRarity(ItemStack)` (8): rarity moved to a component, helper at construction like attributes.

### P2 Entity hooks
- `LivingEntity.getMobType()` 38 mods / 300 sites: MobType is gone (the layer has `LegacyMobType` for calls). The override is never called; undead/arthropod/illager/water semantics are lost.
  Fix: bridge to `isInvertedHealAndHarm()` for UNDEAD and tag membership helper for the rest (needs a design decision).
- `Entity.getPassengersRidingOffset()D` 19 mods and `getMyRidingOffset()D` 17: 1.21.1 `getPassengerAttachmentPoint(Entity, EntityDimensions, float)Vec3` / `getVehicleAttachmentPoint(Entity)Vec3`. Bridges returning `new Vec3(0, old(), 0)`. Riders sit wrong.
- `Entity.lerpTo(DDDFFIZ)V` 19 mods: 1.21.1 `lerpTo(DDDFFI)V`; the call side already has `=pop`. Add a bridge (pass `true`), via a helper token.
- `Mob.canBeLeashed(Player)Z` 19: 1.21.1 `canBeLeashed()Z`. `Entity.ignoreExplosion()Z` 16: `(Explosion)Z`. `LivingEntity.getExperienceReward()I` 12: `(ServerLevel, Entity)I`. `Raider.applyRaidBuffs(IZ)V` 7: `(ServerLevel, int, boolean)`. `Entity.getEyeHeight(Pose, EntityDimensions)F` 12 (check against the existing eye-height bridge in `Mc1201Migration`). All plain drop/add-parameter bridge rows.

### P3 Recipes
- `Recipe.getId()` 36 mods: ids moved to `RecipeHolder`; probably benign if the call side is rewritten (verify, then allowlist). `Ingredient$Value.serialize()` (custom ingredient values, Mantle, BloodMagic): needs the codec path, together with `data-not-converted` `forge:` ingredient types.

### P4 Particles and rendering
- `ParticleOptions.writeToNetwork/writeToString` 26 mods / 130 sites: `Round5Compat` already handles the call side; check whether the codec helper calls the mod's override (then allowlist), otherwise add the override bridge.
- `ParticleRenderType.begin(BufferBuilder,TextureManager)V` / `end(Tesselator)V` 14 mods (Botania FXWisp etc.): 1.21.1 `begin(Tesselator, TextureManager)BufferBuilder`. Bridge using the existing `CompatBufferBuilder`: wrap the tesselator, call the old begin, return the builder; `end` flushes.
- `Screen.renderBackground(GuiGraphics)V` 12 mods: 1.21.1 `(GuiGraphics,int,int,float)V`. Bridge row like the AbstractWidget render pair.

### P5 Events and facades
- Never-posted facade events: `TickEvent$RenderTickEvent` 19 mods (render-phase tick: post it from a `RenderFrameEvent` pair; 1.20.1 RenderTickEvent has START/END phases), `MissingMappingsEvent` 14 (the whole facade is empty: `Mapping.remap/ignore/getKey` stubs, 14 mods; post it from the registry remap hook or accept and document), `LootingLevelEvent` 7 (`ForgeApiTail1201.lootingLevel` returns 0 too), `FillBucketEvent` 3, `MobSpawnEvent$AllowDespawn` 2, `LivingMakeBrainEvent` 1.
- Facade stubs: `AttachCapabilitiesEvent.addListener(Runnable)` 7 mods (invalidation never fires), `ForgeApi1201.eventHasResult` returns constant true (5), `SimpleChannel.isRemotePresent` constant true (5), `ConfigFileTypeHandler.reader` throws (3), `AbstractIngredient.invalidate` empty.

### P6 Mixins (`mixin-dropped`, 80 jars, 408 distinct members; nothing ranks above 3 mods)
Most frequent: `Item.isEdible()Z` (1.21.1 food is a component), `HumanoidArmorLayer.renderModel`, `ModelPart.render`/`EntityModel.renderToBuffer` (colour int), `BlockEntity.load` (renamed `loadAdditional`), `LivingEntity.getAttributeValue(Attribute)`,
`Entity.updateFluidHeightAndDoFluidPushing`. Candidates for `mixin-targets.tsv` M rows. Yarn-named targets (`net/minecraft/client/render/...`) in Forge jars are Fabric mixins of multiloader jars: harmless, allowlist by prefix.
`class ...BufferBuilderMixin` retargeted to `CompatBufferBuilder` is deliberate (Sodium): allowlist.

### P7 Soft links (112 jars, 611 symbols, long tail; at most 6 mods per symbol)
Grouped by Minecraft/NeoForge owner: `CommonHooks` (6 mods: onLivingDamage/onLivingAttack/onShieldBlock, also 2 in `soft-link-hot`), `ItemStack` (5), `Item` (5), `EventHooks` (4), `BlockState.<init>` (4),
`JukeboxBlockEntity` (4), `Explosion.getDamageSource` (4), `Cat.getVariant` (4), `ExtraCodecs$EitherCodec` (4), `VideoSettingsScreen` (4, Sodium option screen), `LocationPredicate$Builder.setBlock` (4), `ClientboundAddEntityPacket` (3).
The 5 `soft-link-hot` members: `CommonHooks.onLivingAttack`, `CommonHooks.onShieldBlock`, `RecipeCollection.isCraftable(Recipe)`, `SpawnEggItem.spawnsEntity`, `MapItem.getSavedData(Integer, Level)`, `ClientboundSetEntityDataPacket.<init>(FriendlyByteBuf)`: each throws every tick of an entity, screen or renderer.
Packages: P7a CommonHooks/EventHooks (`ForgeApi1201`/`forge-call-rewrites.tsv`), P7b packet constructors (`ClientboundAddEntityPacket`, `ClientboundSetEntityDataPacket` FriendlyByteBuf ctors: `mc-calls.tsv` to a helper using the new StreamCodec).

### P8 Reflection and data
`reflection-unresolved`: only 2 mods (`pendingTextures`/`textureLocations` fields of `TextureAtlas`/`TextureManager`, `maxStackSize` of Item: now a component). `data-not-converted`: none left in the corpus beyond the `forge:` types the translator handles.

## Left
- The first corpus run was with an earlier version of the rules (before the farthest-ancestor filing, bridge descriptor and mixin-class fixes); the numbers above are from the second run, except the pathfinding rows, which a four-jar re-run confirmed gone.
- 1.20.1 Forge hook interfaces (`IForgeItem`/`IForgeBlock`) use plain names, not SRG ids; renamed Forge hooks are not detected (needs the 1.20.1 Forge member list).
- Overrides in classes extending other mods' classes are skipped when the chain leaves Minecraft (they are found in the other jar's own audit).
