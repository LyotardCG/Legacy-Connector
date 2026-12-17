# Worker notes: audit package P1, entity hooks (2026-12-13)

1.7.10 hosts (`LegacyEntityHost`, `LegacyProjectileHost`, `LegacyMobHost`) now forward, only when a MOD class overrides the legacy method
(`LegacyHosts.overrides`, cached): `canTriggerWalking` -> `getMovementEmission` (NONE), `updateFallState` -> `checkFallDamage` (the shim base hands back
through `LegacyHost.mcc$superFallState`), `isOnLadder` -> `onClimbable` (mob host; shim base answers `mcc$superOnClimbable`), `getCollisionBorderSize` ->
`getPickRadius`, `canAttackWithItem`/`hitByEntity` -> `skipAttackInteraction`, `getBoundingBox` non-null -> `canBeCollidedWith` (solid),
`getCollisionBox(other)` -> `canCollideWith`, `pushOutOfBlocks` -> `moveTowardsClosestSpace`, `isMovementBlocked` -> `isImmobile`,
`getMaxSpawnedInChunk` -> `getMaxSpawnClusterSize`. `EntityLivingBase.isSwingInProgress/swingProgress/swingProgressInt/prevSwingProgress` map onto the modern swing fields.
Breeding of mod animals: `EntityAIMate`/`EntityAIFollowParent` were empty stubs; now real (createChild, canMateWith), `EntityAnimal.interact` feeds, hearts through entity events 18/7/6
(`LegacyMobHost.handleEntityEvent` forwards events to the legacy object on the client). `EntityTameable.playTameEffect` plays hearts/smoke.
Fish hooks without an angler on the server are removed before the mod's onUpdate (OreSpawn NPE each tick).
1.12.2 hosts: `canTriggerWalking`, `updateFallState`, `isOnLadder`, `playStepSound`, `getPickedResult`, `isMovementBlocked`, `getMaxSpawnedInChunk`, `onKillCommand`.

Not done: 1.12.2 `getParts`, `updateEntityWithOptionalForce`, `getIsInvulnerable`, 1.12.2 breeding AI; entity-side `getShadowSize` (the renderer's `shadowSize` field is already routed live by `LegacyEntityRenderer`; the entity method's use in 1.7.10 vanilla was not established).
Client side untested: heart/smoke particles, shadow radius.
