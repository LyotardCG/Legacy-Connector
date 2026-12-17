# Issue #545: skeleton combat state

Branch: `issue-545-trumpet-skeleton`.

Inspected the original `trumpetskeleton-1.12-1.0.2.1.jar`, CurseForge file
2549462, downloaded from `https://mediafilez.forgecdn.net/files/2549/462/trumpetskeleton-1.12-1.0.2.1.jar`.
Local fixture: gitignored `test-mods-issues/545/`. Do not commit the jar.

Bytecode evidence:

- `EntityTrumpetSkeleton.func_70642_aH` (`playLivingSound`) calls its superclass,
  reads `AbstractSkeleton.SWINGING_ARMS` through reflection and the entity data
  manager, and calls the mod's `scare` function only when that flag is true.
- `scare` queries living entities within an expanded bounding box and applies
  velocity using legacy `addVelocity`; it runs on the server.
- `ModelTrumpetSkeleton` inherits `ModelSkeleton` attack poses and adds fixed
  right-arm offsets. It does not depend on active item-use state.
- The player trumpet uses EAT, duration 55. Its separate Tick subscriber calls
  `scare` at remaining duration 45 and cancels at 40. A never-posted Tick ledger
  entry alone does not demonstrate a missing bridge or explain skeleton AI.

Generic changes:

- Restore vanilla 1.12 skeleton melee-task start/reset callbacks that set and
  clear `SWINGING_ARMS`. The shim previously used a plain melee task.
- Make `ModelSkeleton` consult `AbstractSkeleton.isSwingingArms()` rather than
  the modern host's independent aggression flag. Native views already adapt
  this getter to modern aggression.
- Regression tests exercise melee task transitions and model arm angles using
  a fixture skeleton, without a game client.

Unverified: actual in-game knockback and client rendering; maintainer intends
to ask the reporter to retest. Retest in survival with a hostile skeleton that
has acquired a target, wait for its ambient trumpet, check nearby living
entities are pushed and arms rise while attacking, then lower after combat.
Separately test player-held trumpet use. Do not claim player Tick routing was
fixed. No change is needed to `transformHeldFull3DItemLayer` on present evidence.

Preserve the pre-existing untracked `.eclipse/` directory. No publishing,
GitHub comments, releases or merges were requested.

Validation on JDK 21:

- Final `tools/dev/gate.sh`: compile/index/check passed, `gate: ok`.
- `SkeletonCombatState1122Test`: 2 tests, 0 failures/errors, run by the gate.
- `checkLegacyMod` for the exact fixture: 19 classes, 0 unresolved, no
  synthesized members; asset check found no translation losses. The existing
  held-item transform audit warning remains (not evidence for these symptoms).
- `tools/dev/verify.sh smoke-small1122`: SKIP, all seven required fixture jars
  absent. No server behavior was tested.
- `git diff --check`: passed. No translation-cache directories were present.
- Earlier unsuccessful checks are not validation: concurrent Gradle invocations
  conflicted over outputs; an unqualified `test --tests` also selected loader
  tests with no matching class. The final serial gate above supersedes them.