# Entities

Back to [Home](Home.md); see also [Rendering](Rendering.md).

Each legacy entity class a mod registers (`EntityRegistry.registerModEntity` / `registerGlobalEntityID`) becomes a
modern entity type. As in FML, `registerModEntity` leaves `EntityList`'s name tables alone for a class they already name (a vanilla
class or one registered before), so `getStringFromID` and `stringToIDMapping` stay consistent (spawner lists sorted by entity id). Its instances are run by a host: a vanilla entity (`PathfinderMob` for living ones, an `Enemy`
monster for `IMob`s, a `Projectile` for arrows, throwables, fireballs and every other `IProjectile`, so modern code that looks
for projectiles, such as a shield, finds them; `LegacyProjectileHost` is generated from `LegacyEntityHost` by
`tools/dev/gen_projectile_host.py`, checked by `./gradlew check`) that constructs the legacy object and forwards ticking, AI, damage, death and drops, sounds,
interaction, saving and spawn data to it. The legacy base classes (`Entity`, `EntityLivingBase`, `EntityLiving`,
`EntityCreature`, `EntityMob`, `EntityAgeable`, `EntityAnimal`, `EntityTameable`) are real implementations on top of
the host, so `super` calls compose as on 1.7.10: the legacy AI scheduler (`EntityAITasks`) runs the mod's tasks, the
vanilla AI tasks are backed by the equivalent modern goals, navigation and move/look/jump helpers drive the host's
own, tasks a mod adds to a modern mob's view (`tasks.addTask` on a vanilla creeper in a join event or a coremod hook) run as goals
of that mob (`LegacyTaskGoal`: mutex bits become move/look/jump flags, target tasks the target flag), `DataWatcher` values are synced to clients, legacy attributes map to modern ones (a mod's own reach attribute, any name ending in `reachDistance`, moves the player's 1.21 block interaction range by its difference from 1.7.10's 5 blocks: `ModifiableAttributeInstance`), Forge's
`EntityConstructing` event and `IExtendedEntityProperties` work (also for players), and `addSpawn` entries become
biome modifiers.

An exact vanilla class a mod constructs itself (`new EntityGhast(world)`, `new EntitySnowball(...)`, `new EntityArrow(world, player, 2.0F)`) is
not a legacy entity: it is a view of the real modern entity (`VanillaEntities`, 1.12.2 `VanillaEntities1122`), which the game runs, renders and
saves as vanilla does. Plain arrows that mods' bows, mobs and dispensers shoot are therefore vanilla arrows, under every modern rule (shields,
impact events, other mods' hit checks); the shim forwards their damage and crit flag, the shooter and pickup rule are set when the arrow
spawns, and the knockback strength (which a modern arrow takes only from the bow's enchantments) is applied on hit (`VanillaArrows1710`).
A vanilla or modern mod's arrow handed to 1.7.10 code is an `EntityArrow` there. A mod's own arrow subclass keeps 1.7.10's flight.
A mod's own plain arrow is a vanilla arrow too (`ModArrows1710`): a projectile class of a mod (`IProjectile`, not an `EntityArrow`)
whose registered name, without the prefix all of that mod's entity names share, is just "arrow" (QuiverBow's `projectilechevsky_Arrow`)
spawns as a vanilla arrow, with the shooter (`shootingEntity`), the damage it deals at its launch speed (`damage`), `knockbackStrength`,
fire (`fireDuration` or burning) and pickup (`canBePickedUp`, none when the mod says nothing) taken from the fields 1.7.10's arrow named so.
Its own impact code no longer runs (QuiverBow's arrows broke glass panes); differently named arrows (sabot, explosive) stay the mod's.

On the client, renderers registered with `RenderingRegistry.registerEntityRenderingHandler` draw the entities: the
legacy `Render`/`RenderLiving` code runs inside a render context that maps its OpenGL matrix and state calls onto
the modern pose stack and buffers, legacy models (`ModelBase`, `ModelBiped`, `ModelQuadruped`, ...) emit real
geometry, and `Tessellator`/immediate-mode (`glBegin`) geometry is assembled into quads with the matching modern
render type (textured, translucent or additive). Biped renderers draw worn armour (vanilla layers or a mod's
`getArmorTexture`) as render passes and the held item through the modern item renderer. A player's cloak position (1.7.10 named it only by SRG name: `field_71094_bP`... and their last-tick copies), camera bob (`cameraYaw`) and walked distance (`distanceWalkedModified`), which mods' capes swing by (Fisk's Superheroes), are the modern player's `xCloak`..., `bob` and `walkDist`, as on the 1.12.2 shim.

## Owner of an entity

A legacy entity type is named after the mod whose lifecycle registers it. A registration with no mod running (from a static initializer, another
thread or a late callback) takes the mod the entity class comes from (`LegacyHosts.ownerOf`: same module, or same class loader), so the type
is `<that mod>:<name>` and not `legacyconnector:<name>`. An entity of a class no mod registered is hosted by a shared fallback type
(`legacyconnector:legacy_entity`, `legacy_mob`, `legacy_monster`); Jade's mod line names the legacy mod of its class
(`LegacyConnectorJadePlugin`, a tooltip callback over `CORE_MOD_NAME`), its name is the legacy name or class, and it is never a crosshair target
unless its own class declares `canBeCollidedWith`.

An entity's display name is the mod's translation of its legacy key (`entity.<name>.name`). Without one, the registered name or class is made
readable (`NameMappings.readableName`, both versions): a lower-case prefix glued in front of a CamelCase name and a leading `Entity` are dropped,
CamelCase and `_`/`-` are split, each word is capitalised (`projectilechevsky_ProxyThorn` -> Proxy Thorn, `EntityFireBat` -> Fire Bat).
