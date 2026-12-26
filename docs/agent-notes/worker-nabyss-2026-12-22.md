# Worker nabyss, 2026-12-22 (#720: AbyssalCraft 2.0.0-BETA-7 with AbyssalCraft Integration 1.11.3)

Causes, read from the jars (javap and an offline comparison of what Integration references with what AbyssalCraft has); not run on a server.

- `acintegration` preInit: `ACIntegration.preInit` creates `com.shinoow.abyssalcraft.lib.item.ItemMetadata`, a class of AbyssalCraft 1.x that 2.0.0-BETA-7
  does not have. Integration 1.11.3 (the newest) lacks 9 classes and 45 members of that AbyssalCraft; its version range
  (`abyssalcraft@[1.9.19,]`) lets it in all the same. Forge 1.12.2 would hit the same missing class. No modern mod and no NeoForge version is involved.
- `abyssalcraft` init: its last init handler (`IntegrationHandler`) runs the plugins other mods marked `@ACPlugin`. With Thaumcraft installed, Integration's
  `ACTC.init` creates `ACTCEvents`, whose constructor names `EntityOmotholWarden` (gone in 2.0.0). AbyssalCraft was blamed and lost its postInit and
  loadComplete (knowledge conditions, liquid coralium's block list, mob spawns). AbyssalCraft alone loads (#133, #635).
- Keys: the dimensions and their data are registered in preInit, before either failure, and the key's code does not depend on init. In 2.0.0 a right click
  only picks the destination (action bar text). A portal needs the Silver Key on a Portal Anchor, or the Ritual of Open Doors. Not a layer defect as far as read.
- ThaumcraftFix's two "unresolved" constructors are `<init>()V`, which the layer itself adds to event classes (as Forge did). Thaumcraft's classes get theirs
  when Thaumcraft's own jar is translated; the link check looked at the untranslated class. False warning, nothing threw.

Fixes: `core/ModApiMismatch` (used by `LegacyLifecycle`, `LegacyModException`); `ForgeEventConstructors` + `Hierarchy.addMixinMethod` (from 5a5af8f524).
0.6.2 has neither.

Regression since 0.5.8 (lycanitesmobs 2.0.8.10, "Unsupported file scheme: union"): own commit "Resource URLs of a class-only translation are jar: URLs
again". Offline scan of 3629 local jars: 83 have a class that gets a resource URL and compares its scheme or protocol with jar/file (1.12.2 audit set 39 of
1425, 1.7.10 32 of 825); 94 counting users of FileSystems and JarURLConnection. Candidates, not confirmed failures.

Fixed later in d78b48a5c4 (see `worker-n189-2026-12-21n.md`); was open: on 1.12.2 an item whose onItemUse answers FAIL still got its onItemRightClick; modern Minecraft stops at FAIL, and
`ItemCallbacks1122.result` passes FAIL on. AbyssalCraft 2.0.0's keys answer PASS, so they are not affected.

First run of `abyssalcraft-keys` (batch 17): dimensions and portal fine, every destination "none". The script was wrong, not the layer: it looked at the
stack it had put into the hand, but a click that changes the tag leaves a new stack in the hand (`LiveStacks1122.flush`, `ItemCallbacks1122.rightClick`).
The portal itself shows the tag arrived: with none the destination is 0, the overworld, and the key answers with an error there. That portal led to
the Nether (-1): the script clicked 8 times, and from 0 the silver key goes -1, 1, 50, 51, 52, 53, 0, -1 (read from the bytecode, default config). A
key used on an anchor before any choice opens no portal in the overworld. The script now reads the hand and prints the portal's destination.

## Server checks owed

The two downloaded jars are in this worktree's gitignored `test-mods-nabyss/jars` (CurseForge files 3425537 and 5750564 if it is gone).

```checks
check: abyssalcraft-with-old-integration
jar: 1.12.2 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-issues/133/AbyssalCraft-1.12.2-2.0.0-BETA-7.jar
jar: 1.12.2 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-a755782dce273876b/test-mods-nabyss/jars/AbyssalCraft_Integration-1.12.2-1.11.3.jar
jar: 1.12.2 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-audit/1.12.2/Thaumcraft-1.12.2-6.1.BETA26.jar
jar: 1.12.2 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-audit/1.12.2/ThaumcraftFix-1.12.2-1.1.11.jar
jar: 1.12.2 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-a755782dce273876b/test-mods-nabyss/jars/lycanitesmobs-1.12.2-2.0.8.10.jar
expect-log: abyssalcraft: its init stopped in the code of acintegration
expect-log: acintegration was made for another version of abyssalcraft
reject-log: Legacy mod abyssalcraft .* failed during
reject-log: ResearchEvent.(Knowledge|Research)\.<init>
control-log: Loading \d+ legacy mod
alone: yes

check: lycanites-resource-urls
jar: 1.12.2 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-a755782dce273876b/test-mods-nabyss/jars/lycanitesmobs-1.12.2-2.0.8.10.jar
expect: mods_failed == 0
reject-log: Unsupported file scheme
control-log: Loading \d+ legacy mod

check: abyssalcraft-keys
command: mkdir -p run-subtest/mods/1.12.2 && cp C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-issues/133/AbyssalCraft-1.12.2-2.0.0-BETA-7.jar run-subtest/mods/1.12.2/ && LIBS=lib bash tools/dev/run-server-script.sh abyssalcraft-keys 300 100 --fresh; rm -f run-subtest/mods/1.12.2/AbyssalCraft-1.12.2-2.0.0-BETA-7.jar; grep -a KEYS: run-subtest/logs/latest.log
expect-log: right click abyssalcraft:gatewaykey: destinations (.* )?50
expect-log: right click abyssalcraft:gatewaykeydl: destinations (.* )?51
expect-log: right click abyssalcraft:gatewaykeyjzh: destinations (.* )?52
expect-log: levels .*abyssalcraft:abyssal_wasteland
expect-log: silver key on a portal anchor: destination 50
expect-log: portal entity above the anchor: 1 abyssalcraft:portal to 50
control-log: right click minecraft:stick: destinations none none none none none
```

The first check starts with one mod failed on purpose (acintegration, preInit), which the runner counts as a failure: read its log lines.
