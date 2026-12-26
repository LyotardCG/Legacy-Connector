# Worker nench, batch 21: vanilla enchantments, sweep damage, block names, the coremod mixin check

Branch `b21-nench` (from `batch20`). Coding only: nothing here was run on a server or seen in a client.

| Point | Cause | State per lane |
|---|---|---|
| Vanilla enchantments of 1.12.2 | `VanillaEnchantment1122` had no slots, so every level asked of an entity (`getMaxEnchantmentLevel`, looting, knockback, fire aspect, efficiency, sweeping...) was 0. Silk touch lacked its exclusions with looting and luck of the sea and wrongly fitted shears; protections did not answer `calcModifierDamage` | 1.12.2 fixed, 1.8.9 to 1.11.2 covered by the same shim; 1.7.10 has no slots (not affected); 1.14.4 to 1.20.1 read the game's own entry (not affected, by reading) |
| Vanilla enchantments of 1.7.10 | Highest levels were right (no "level 1" defect). Nine cost windows ended at the lowest cost + 50 instead of 51 + 10 * level; looting and luck of the sea did not refuse silk touch; silk touch did not fit shears | 1.7.10 fixed, 1.7.2 and 1.6.4 to 1.2.5 share the shim |
| Spartan Weaponry sweep, 1.12.2 | The mod does its whole attack in `onLeftClickEntity`. Every member its sweep reads answers from the modern player; no defect found there by reading. Its knockback and fire aspect levels were 0 (first row). The owed check below decides whether the sweep itself works | 1.12.2: enchantment part fixed, sweep not reproduced |
| Sweep hooks of 1.16.5 to 1.20.1 | A `@Redirect` of `EnchantmentHelper.getSweepingDamageRatio` in `Player.attack` had no call to redirect: 1.21.1 reads an attribute (the second `getAttributeValue`) | fixed through a `W` row; new flags `oldStatic`, `ordinal=N` and a primitive `ret=` |
| Damage source hooks of 1.16.5 to 1.19.2 | A redirect or wrap of the static `DamageSource.playerAttack` / `mobAttack` found nothing: 1.19.4 made them calls on `DamageSources` | fixed through two `W` rows (`oldStatic`); 1.20.1 already has the new call |
| `Block.getBlockFromName` | 1.12.2 asked the registry view, which answers air for an unknown name | 1.12.2 fixed (null; numbers as text read); 1.7.10 answered null already, numbers as text added; 1.14.4 and later have no such method; Beta not checked |
| "coremod mixin handlers missing: ChestBlockEntity legacyconnector$coremodStackLimit" | False alarm: #683 made the hook a plain `getMaxStackSize`, the check still looked for the old name. The mixin applies | fixed; `CoremodMixinCheck1122Test` compares every listed name with the mixins |

The tables in `VanillaEnchantment1122Test` and `VanillaEnchantmentsTest` were read from the 1.12.2 and 1.7.10 client jars by running their own classes.

Spartan Weaponry 2.2.2 for 1.16.5 was translated and woven into the game's classes offline: all six of its hooks bind, the sweep hook on the sweep's own
attribute read. No 1.17 to 1.20.1 jar was tried; they use the same rows.

A mod that relied on air for an unknown block name on 1.12.2 now gets null, as in the original game.

## Server checks owed

```checks
check: a weapon mod's own sweep (1.12.2)
command: mkdir -p run-subtest/mods/1.12.2 && cp "C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-audit/1.12.2/SpartanWeaponry-1.12.2-1.6.1.jar" run-subtest/mods/1.12.2/ && LIBS=lib bash tools/dev/run-server-script.sh mod-sweep-1122 400 100 --fresh
expect-log: standing: target [\d.]+ OK, beside [\d.]+ OK
expect-log: fire aspect: target [\d.]+ OK, beside [\d.]+ OK, burning true OK
expect-log: END sweep
reject-log: WRONG|: EXC
control-log: control sprinting: target [\d.]+ OK, beside 0\.0 OK
```
