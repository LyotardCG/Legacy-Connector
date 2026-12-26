# ntc3, 1.7.10 shim completeness (batch 21), 2026-12-22

Branch `b21-ntc3`, from batch20 (6c088c33e7). Coding only: the changed classes compile with `javac`, no gate, server or client ran. The class path held compiled
classes of two other worktrees, older than batch20, so the gate has to confirm it.

Worklists (shim-gaps-1710-stubs/missing, 2026-11-03): most entries exist by now. Members of other mods' own classes in them are no gaps.

| Fix | 1.12.2 | Source versions 1.0 to 1.7.2 |
|---|---|---|
| `Explosion.doExplosionA/B`, the handle of `newExplosion` | works, but silent on a server (below) | same shim |
| `World.destroyBlockInWorldPartially` | not affected | same shim |
| `WorldServer.func_147487_a` (particles) | not affected | same shim |
| `EntityLiving.addRandomArmor`, `enchantEquipment`, `EntityZombie` spawn setup | not affected | same shim |
| `GuiTextField`: selection, clipboard, word movement, scrolling (5 unit tests pass) | not affected | same shim |
| `GuiNewChat`: lines with an id | not affected | 1.6.4's facade delegates to it |
| `Render.renderLivingLabel` | not affected | same shim |
| `TileEntityMobSpawnerRenderer`, `func_147517_a` | not affected | same shim |
| `EntityPlayerMP.sendContainerToPlayer`, `setPlayerHealthUpdated`, `sendSlotContents` | not checked | same shim |
| `LivingPackSizeEvent` | done by ncopy, a6e68c4def | same shim |
| `MinecraftServer.getOnlinePlayerProfiles` | done by ncopy, 3dc8c3af48 | same shim |
| `StartupQuery` | exists | same shim |
| NEI item list: `addItemListEntry`, `addNBTItem`, `setItemListEntries` | not checked | not checked |

1.13.2 to 1.20.1 use the modern classes: not affected. Beta has its own shim: explosions not affected, the rest not checked.

Of ncopy's list these are not needed on 1.7.10 (constant pool references of 1185 jars of the 1.7.10 family): `updateDragSplitting` and the drag remnant are private in
the game and every hit is a mod's own copy; nobody calls `ForgeEventFactory.onClientChat`; `allowSpawnMonsters` appears only in a mod's own server class;
`getDifficulty` and `setDifficultyForAllWorlds` were there.

For the 1.12.2 agent: `Explosion.doExplosionB` there plays no sound on a server, since the modern `finalizeExplosion` plays it on the client only.

Limits: a mod's zombie subclass is not rolled as baby or villager. The label is drawn as in 1.7.10, sneaking included; a mod that also gets the modern name tag
could show two. With EMI and no JEI the NEI list entries are still ignored. `StartupQuery` answers yes without asking.

Look at in a client: a mod's label and spawner, Ctrl+A/C/V/X and a long text in a mod's text box, a mod's own explosion (sound, once), armour on a mod's mobs.

Still open, few mods each: `EntityRenderer.activateNextShader`, `NetworkManager.provideLanClient`, `ForgeHooks.onPickBlock`, `FMLCommonHandler.handleExit`,
`ForgeHooksClient.onDrawBlockHighlight/orientBedCamera`, `TextureMap` helpers, `GameRegistry.addSubstitutionAlias` (empty), `API.setOverrideName`,
`API.setItemDamageVariants`.

Trap: the session scratchpad is shared by all agents. A generic file name there (`cp.txt`, `out`) belongs to somebody; use a folder of your own.

## Server checks owed

```checks
check: ntc3-1710-shim
jar: 1.7.10 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-audit/1.7.10/etfuturum-2.6.2.jar
jar: 1.7.10 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-audit/1.7.10/Farseek-1.0.8.jar
expect: mods_failed == 0
reject-log: NoClassDefFoundError.*(LivingPackSizeEvent|StartupQuery)
control-log: Loading \d+ legacy mod
```
