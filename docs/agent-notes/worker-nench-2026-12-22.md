# Worker nench, 2026-12-22 (#717, second part: what mod enchantments do in a fight)

- Protection and after-hit callbacks of mods' own enchantments are called in every Forge lane (`EnchantmentHelperLegacyCallbacksMixin`; table in wiki Entities,
  "Mod enchantments in a fight"). The generated entries have no combat effects, so nothing counts twice; vanilla's entries are skipped.
- Difference from the old versions, on purpose: each equipment piece answers once per hit. 1.12.2 (and 1.7.10 for mobs) asked the main hand twice when a
  player attacked.
- 1.7.10: a player's `getLastActiveItems` is the four armour pieces (it also held the hand item); the helper's protection total is capped and rolled.
- 1.12.2: `EntityLivingBase` steps `frostWalk`, `checkTotemDeathProtection` and the armour's share of `damageEntity` run for players and vanilla mobs when a
  mod's mixin hooks them (`LivingSteps1122`). Known hooks come from `LegacyHookTargets`, recorded while Mixin prepares the class.

- Views of modern arrows: `shootingEntity` (1.12.2 and 1.7.10) and `EntityThrowable.thrower` (1.12.2) are the modern owner, read and written; 1.12.2's
  `setKnockbackStrength` reaches the arrow too (`LegacyArrowKnockback`, shared with 1.7.10). They were plain fields, null for every arrow the game shot.

- Enchanting table (1.12.2): `ContainerEnchantment` has vanilla's shape (`broadcastData`, local names, call order) and `GuiEnchantment` exists, so mixins on both
  apply. The game's table opens the pair only when a mod's mixin hooks the container's constructor, `broadcastData` or `updateProgressBar`
  (`EnchantingTable1122`); other packs keep the modern menu. `@At("FIELD")` points on virtual shim fields become their accessor calls.
- 1.15.2 and 1.14.4: `AbstractArrow.ownerUUID` reads and sets the modern owner.
  `setOwner(null)` and a null written to an owner field clear it, as those versions did (read in their server jars; 1.16.5 already ignored null).
  Not covered: `super.setOwner(null)` inside a mod's own override.

## Limits

- A mod's portable enchanting table (`displayGui` with `minecraft:enchanting_table`) still opens the modern menu.
- With the legacy container open, what native mods add to `EnchantmentMenu`/`EnchantmentScreen` is not seen; NeoForge's level event still fires.
- Drawings a mod adds between a container's slots and its foreground (`GuiContainer.drawScreen`) come after the foreground here.

- `EntityArrow.pickupStatus` / `canBePickedUp` of a view are still plain: read as "not allowed" on a modern arrow, and in 1.12.2 a write does not reach it.

- Mixins that need the rest of `damageEntity` (code after the armour call, absorption, health) see the armour step only.
- A mod mob with its own `applyArmorCalculations` keeps the modern result: the hook on the call is not asked for it.
- `ISpecialArmor` pieces are worked out before the armour step, with another legacy source object: a value a mod left on the source is not seen for them.
- 1.7.10 mods' mixins on vanilla classes are not applied at all (only accessors, `LegacyMixinConfigs`), so the living steps have no 1.7.10 counterpart.
- Hooked `EnchantmentHelper`/`EnchantmentProtection` getters (1.12.2 family) count since the second branch (`EnchantmentGetters1122`, wiki Entities). A hook that
  lowers fire aspect does not remove vanilla's fire; a hook on the first `setFire` of `attackTargetEntityWithCurrentItem` has no counterpart (the fire of a
  killing hit is lit before the loot instead).
- Correction to commit 0909c5aa8f, which calls 1.7.10 "not affected": 1.7.10 has the same gap for efficiency, lure and luck of the sea. Coremod hooks on looting,
  fortune, fire aspect, silk touch, melee knockback, fire protection and explosion knockback have sites; those three have none, because no 1.7.10 jar at hand
  (5,688 jars of all versions scanned) hooks them. A mod that does needs a site in `CoremodSitesWorld`.
- Bookshelf 1.7.10 changes looting with inline code (it builds and posts its own `LootingEvent`), not a static hook call, so the looting site does not see it.
- 1.12.2 family coremods: only Bookshelf 1.8.9 patches these getters, and hooks of 1.8.9 to 1.11.2 coremods into the game's code are not replayed at all
  (`SourceCoremodNotes`), so a site would never be asked.
- 1.14.4 to 1.20.1: a mod's `@Redirect` of the `getSweepingDamageRatio` call in `Player.attack` (Spartan Weaponry 1.16.5 and 1.20.1) still finds no call: 1.21.1
  reads an attribute there, and `W` rows carry redirects between instance calls only.
- `ForgeRegistry.register` is declared by the class (mods hook it to keep entries out); `EntityZombieVillager.finishConversion` ends the modern conversion.

## Server checks owed

Not run on a server, not seen in a client. The script prints OK or WRONG per value, with a control without the mod's enchantment beside each.

```checks
check: levels a mod adds to vanilla enchantments (1.12.2)
command: mkdir -p run-subtest/mods/1.12.2 && cp "C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-af4674fc6813f7475/test-mods-717/sme.jar" "C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-af4674fc6813f7475/test-mods-717/00FermiumBooter-1.7.1.jar" run-subtest/mods/1.12.2/ && LIBS=lib bash tools/dev/run-server-script.sh mod-enchantment-levels-1122 200 100 --fresh
expect-log: Advanced Looting III more than control OK
expect-log: Advanced Knockback II more than control OK
expect-log: Advanced Efficiency V more than control OK
expect-log: Advanced Lure III more than control OK
expect-log: Advanced Luck of the Sea III more than control OK
expect-log: Advanced Fire Protection IV burns shorter OK
expect-log: zombie villager cured OK
expect-log: END levels
reject-log: WRONG|: EXC
control-log: control Looting III 3 OK

check: mod enchantments in a fight (1.12.2)
command: mkdir -p run-subtest/mods/1.12.2 && cp "C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-af4674fc6813f7475/test-mods-717/sme.jar" "C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-af4674fc6813f7475/test-mods-717/00FermiumBooter-1.7.1.jar" run-subtest/mods/1.12.2/ && LIBS=lib bash tools/dev/run-server-script.sh mod-enchantment-callbacks-1122 500 100 --fresh
expect-log: Advanced Protection IV 6\.8 OK
expect-log: Supreme Bane of Arthropods slowed true OK
expect-log: Piercing Capabilities IV mob 10 OK, player 10 OK
expect-log: Rune mob alive true OK, player alive true health 10 OK, rune used up OK
expect-log: Magma Walker II \d+ lava blocks covered OK
expect-log: END callbacks
reject-log: WRONG|: EXC
control-log: control 10 OK
control-log: control mob 4 OK, player 4 OK
control-log: control 0 lava blocks covered OK

check: a mod's own enchanting table (1.12.2)
command: mkdir -p run-subtest/mods/1.12.2 && cp "C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-af4674fc6813f7475/test-mods-717/sme.jar" "C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-af4674fc6813f7475/test-mods-717/00FermiumBooter-1.7.1.jar" run-subtest/mods/1.12.2/ && LIBS=lib bash tools/dev/run-server-script.sh mod-enchanting-table-1122 200 100 --fresh
expect-log: LegacyMenu1122 slots 41 OK, takes shards OK, token shown OK, pressed true, Sharpness 3 OK
expect-log: sword handed back OK
expect-log: END table
reject-log: WRONG|: EXC

check: arrow handlers of a mod (1.12.2)
command: mkdir -p run-subtest/mods/1.12.2 && cp "C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-af4674fc6813f7475/test-mods-717/sme.jar" "C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-af4674fc6813f7475/test-mods-717/00FermiumBooter-1.7.1.jar" run-subtest/mods/1.12.2/ && LIBS=lib bash tools/dev/run-server-script.sh mod-arrow-handlers-1122 200 100 --fresh
expect-log: Advanced Power V 7 1 0 0 OK
expect-log: Advanced Flame 2 0 4000 0 OK
expect-log: Supreme Flame 2 0 8000 0 OK
expect-log: Advanced Punch II 2 0 0 5 OK
expect-log: END arrows
reject-log: WRONG|: EXC
control-log: control 2 0 0 0 OK
```
