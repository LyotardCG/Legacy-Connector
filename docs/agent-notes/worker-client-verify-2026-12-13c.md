# Client verification pass 3, 2026-12-13 (worker: client)

Dev client NeoForge 21.1.258 (bumped to 21.1.268 on master during the pass), driven with `quick-shots.sh` SCENARIO=control; jars in `run-screenshots/mods`
(1.20.1 jars in `mods/1.20.1`). Helper scripts were scratch files in `run-dl/` (gitignored): `c.sh` writes ONE command file per argument (a command file holds one
command only: several lines in one file are sent as one chat message and the server kicks with "Illegal characters in chat").
Screenshots: `docs/agent-notes/shots-client-verify-2026-12-13/`.

## 1. #534 / #538 Saint's Dragons 0.9.88 (GeckoLib 4.9.6 native)

Not a single crash: the method-reference fix (#534) held, and seven more defects followed one after the other, each only visible once the previous was fixed:

1. (#538 log) `AbstractMethodError ... GameEventListener.handleGameEvent(ServerLevel, Holder, Context, Vec3)` when a spawn egg is used (server tick crash):
   1.21 passes a `Holder<GameEvent>`. Fix: bridge row in `mc-bridges.tsv` + `BridgeHelpers.gameEvent`.
2. `NoSuchFieldError GameEvent.SWIM` (reached through that bridge): 17 more `GameEvent` constants (`mc-fields.tsv`, Holder unwrap).
3. `IncompatibleClassChangeError ... GeoModel but interface was expected`: 4.8 `CoreGeoModel`/`CoreBakedGeoModel` interface calls must be virtual calls on the 4.9 classes.
4. Native JVM crash (EXCEPTION_ACCESS_VIOLATION in `GeoRenderer.createVerticesOfQuad`, a 2 GB vertex buffer wrapping its int offset): the bridge generated for an old
   `renderRecursively` override ran the library's own new-shaped method first and the mod's override after (the override calls super too), so each bone level
   rendered twice, 2^depth. Cause: `Mc1201Hierarchy.declaredIn` counted a native library class as "a mod ancestor that declares the new method" (`callSuper`).
   Fix: `declaredInLegacyJars`, libraries do not count. Unit test fails without the fix.
5. `NoSuchMethodError MolangParser.getVariable -> LazyVariable`: class row + call row to `MathParser.getVariableFor`; helper returning Object now gets a
   CHECKCAST to the caller's type (a generic rule in the call rewriter).
6. `NoSuchMethodError Keyframe.startValue()` returning `IValue`: `com/eliotlash/mclib/math/IValue` is `loading/math/MathValue` in 4.9.
7. (open) more of the same kind may follow; see the result below.

Seen: cindervane, ignivorus, raevyx, volitans, stegonaut, nulljaw (a1/a2/s1/n1/v1 shots) render with textures and animation poses after fixes 1-5; mossback (m3) is a small green
creature. Seen BROKEN until fix 6 (log below). Reporter's second error `VerifyError ... MossbackItemRenderer.getGeoModel` did NOT reproduce here (GeckoLib 4.9.6, no other mods).
The Veil `GlslReturnNode.hashCode` NPE in the #538 log is Veil's own GLSL processor failing on vanilla `rendertype_cutout` (it logs "skipping"); not the crash.

(continued below as the pass goes on)

Reached later in the pass (NeoForge 21.1.268, perf mods in the mods folder): with the Saint's Dragons jar and the perf mods
all four dragons I summoned (raevyx, volitans, nulljaw, cindervane) rendered and animated (`534-dragons-with-perfmods.png`), no exception in the log.
Not seen: winged, latcher, whettled, atroxiia, varasuchus, moop; breath/attack in survival; spawn egg use; Veil/Iris shaders.

## Perf mods on 21.1.268 (one start without NOPERF)
Sodium 0.8.15, Sodium Extra 0.9.7, Iris 1.8.14-beta.1, ImmediatelyFast, FerriteCore, ModernFix, EntityCulling, MoreCulling, C2ME, Clumps, Cloth Config,
Colorwheel + Patcher, EuphoriaPatcher (complains about the missing shader pack, harmless) all load; worlds enter and render. Iris Veil Compat skipped (needs Veil).
Compile of the merged tree needed a clean rebuild once (stale classes: "cannot find symbol" in v1_12_2 shim after the merge); nothing in the source was wrong.

## 3. #537 Brutality + Better Combat 2.4.0
SEEN BROKEN with master incl. e47fee231: first frame in a world crashes with `NoClassDefFoundError net/bettercombat/mixin/client/MinecraftClientAccessor` from
DebugRenderer (Brutality `renderColliderDebug`). The translated mixin method still begins with `checkcast MinecraftClientAccessor; new NoClassDefFoundError(...); athrow`:
`ForeignMixinRef1201` replaced the reference with the throw, the lib-calls row for `MinecraftClientAccessor.getEntityRenderDispatcher` did not apply. Not touched (another worker owns it).

## 2. #533 Terramity
SEEN WORKING: ruby armour on the player (first and third person) and sapphire, void mage, reverium paladin (glint override), nyxium knight, cosmilite (glint override)
on armour stands: both layers and the textures show (`533-terramity-t2/t4/t5.png`). The glint override did not show visibly in the screenshots at that distance (not judged).
The log has unrelated Terramity model JSON syntax errors (`nyxium_greatsword_oversized.json`) and advancement/loot parse errors.

## 4. #531 Electroblob's Wizardry Redux 0.8.11
SEEN WORKING: the mod's six creative tabs and the search tab open with no StackOverflowError (`531-creative-wands-tab.png`, `531-creative-search-tab.png`); `/cast @s ebwizardry:ignite`
works; a wand with the spell (`/ebw generator wand @s ebwizardry:fire ebwizardry:master ebwizardry:ignite`) shows the spell HUD and casts it (fire block + particles, `531-wand-ignite-cast.png`),
the wand's custom data records `Damage:5` and the cooldown; the spell book screen opens (`531-spell-book-screen.png`).
NOT TESTED: wizard tower loot (superflat dev world: `/locate` finds none), persistence after relog (only the in-memory custom data seen).
Fix: master already had the `getMaxDamage` fix; I keep a bytecode regression test.

## 5. #513 Botania 1.20.1-456
Two defects, both fixed (commits on the branch):
1. Patchouli 1.20.1 (needs 1.20.1 jar side by side) crashed the client with `IncompatibleClassChangeError GuiButtonBookEye overrides final method GuiButtonBook.renderWidget`:
   Patchouli's final `render()` override becomes the `renderWidget` hook in the migration and kept `final`. The flag is cleared.
2. `RecipeManagerAccessor.botania_getAll` (an `@Invoker("byType")`) was removed as unresolvable: now an instance invoker whose call table has a row goes to that helper
   (`RoundCompat.byType`). Unit test `invokerOfAMethodThe121ShapeLacksCallsTheTableHelper`.
SEEN WORKING afterwards: no "Error loading and compiling book", the Lexica Botania opens (landing page, categories, Basics and Mechanics with chapters; `513-lexica-landing.png`),
a pure daisy converts 8 oak logs to livingwood (5 of 8 after ~20 s, all later), mana pools (empty and creative) render with particles, a mana spreader block renders (`513-botania-*.png`).
NOT TESTED: shooting mana from the spreader into a pool; generating flowers; locked entries show Standard Galactic glyphs (Botania's own behaviour for undiscovered entries).

## 6. #486 ShinColle-kai 1.3.0
Not a defect: ships are not lying because of a lost `setupRotations`/`scale`. `ModelDestroyerShimakaze.setupAnim` calls `applyDeadPose` when `getStateFlag(2)` (no fuel) is set;
`/summon`ed ships have no fuel (also on the server). After `addGrudge(3000)` all four stand upright (`486-ships-fed-upright.png` vs `486-ship-lying-no-fuel.png`).
The "burning in daylight" is the mod's low-HP damage-state fire: summoned ships spawn at ~19% HP, `fireImmune=true`, no fire ticks; after `setHealth(max)` the flames are gone
(`486-ships-burning-low-hp.png`). The earlier VertexConsumer fix is what made the models visible at all (seen visible here).

## 7. #516 OreSpawn glint
NOT TESTED in this pass (budget went to the defect chain above). Status unchanged from `worker-client-verify-2026-12-13.md`.
