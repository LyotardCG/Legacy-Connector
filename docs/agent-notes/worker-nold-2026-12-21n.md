# nold: old152c and old164c findings of the 0.6.1 pre-flight

- old152c: Factorization 0.8.01 reads FML's private `RelaunchLibraryManager.deobfuscatedEnvironment` by name; the synthesized class lacked it. Not new since
  v0.6.0. Fixed for every synthesized Forge/FML class: `legacy/<ver>/forge-fields.txt` + `ForgeFields` (loader). Forge 1.4.7 has no such field.
- old164c: Growthcraft's archive holds 9 mod zips and has not been loaded since 063623fb9 (2026-12-07, limit of 4 inner archives). The suite now names the inner
  zips; unpack `Growthcraft-01-19-2014_2.zip` into a searched `test-mods-*/1.6.4` folder.
- Fields 1.4.7-1.6.4 mods read by name on hand-written shim classes, now there and live: `FMLModContainer.eventBus` (Thermal Expansion 3 hears load complete only
  through it and loads its machine recipes there), `GameRegistry.fuelHandlers` (MineTweaker, also 1.7.10's MineTweaker 3), `VillagerRegistry.newVillagerIds`,
  `ForgeHooks.toolEffectiveness`, `KeyBindingRegistry.keyHandlers` + `instance()`, `FMLCommonHandler.scheduledClientTicks`/`scheduledServerTicks`. Copies only (a
  removal changes nothing): `GameData.idMap`, `modObjectTable`. Still missing: `FluidContainerRegistry.containerFluidMap`/`emptyContainers`/`filledContainerMap`
  (only MineTweaker 1.6.4, which logs it), `FMLDeobfuscatingRemapper.classNameBiMap`, `RelaunchClassLoader.cachedClasses` (uses not inspected).
- Probe gaps: `LC.computeO` (Forge Microblocks, Tinkers' Construct 1.6.4) and `Closeables.closeQuietly` fixed. Not ours: Applied Energistics rv14 (1.6.4) calls an
  `IItemConduit.insertItem` with a boolean that the CoFH API copy in the probed set does not have. CC: Tweaked 1.4.7 was fixed by 9a307b3507 after that probe.

- Methods only the 1.6.4 facades have (NEI's `API.hideItem(int)`: OpenBlocks 1.2.5-1.2.9, Mad Science, the Mystcraft NEI plugin; `World.getBlockId`: Old Vein Miner)
  are now found by `Class.getMethod` too, for mods of 1.6.4 and older only (`ReflectionCompat.facadeMethod`). `Class.getMethods()` does not list them.

- Open: without CodeChickenLib installed, Forge Microblocks 1.6.4's saw renderer does not verify (`SwapYZ` and `CCModel.parseObjModels(ResourceLocation, int,
  Transformation)` are synthesized), nor does Tinkers' connected texture part (`MultiIconTransformation`). With the real library in the mods folder it is loaded instead.
  Older than nold's commits, from git history (not from a link run of the old tree): the shim had none of these members at 376e2e425 and the code that
  synthesizes and links them did not change for CodeChickenLib types since.

## Server checks owed

Command for both: `SEARCH_EXTRA="<this worktree>/test-mods-nold;test-mods-preflight" bash tools/dev/verify.sh old152c old164c` (`test-mods-nold/1.6.4` holds the nine
unpacked Growthcraft zips; worktree `agent-a413f87994584abaf`).

- old152c, jar `test-mods-audit/1.5.2/Factorization-0.8.01.jar`. Expected: 0 failed mods (was 3), no `miss_reflection` for `deobfuscatedEnvironment`, more than
  9 blocks and 310 items (the baseline's 15 and 402 may come from another Factorization build). Control: the other mods' content, unchanged from the pre-flight run.
- old164c. Expected: 142 blocks, 522 items, 51 entity types, the same 2 failed mods (alchemymod, MinorAlchemy). Entities alive should return to about 21; if it
  stays near 14, Growthcraft does not explain that number. Control: without the nine zips 112 / 469 / 50, as in the pre-flight run.
- 1.6.4 Thermal Expansion 3.0.0.7 (+ CoFHCore 2.0.0.5, jars in `test-mods-audit/1.6.4`), server. Expected: a pulverizer or furnace of the mod processes iron ore; the
  recipe managers are not empty after loading (they are filled in `loadComplete`). Before: they stayed empty (read from the bytecode, not seen in a run).

```checks
check: nold-factorization
suite: old152c
search: C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-a413f87994584abaf/test-mods-nold
search: test-mods-preflight
expect: mods_failed == 0
expect: ledger_miss_reflection == 0
expect: content_blocks > 9
expect: content_items > 310
allow: content_blocks
allow: content_items

check: nold-growthcraft
suite: old164c
search: C:/Users/Kyleb/IdeaProjects/Legacy-Connector/.claude/worktrees/agent-a413f87994584abaf/test-mods-nold
search: test-mods-preflight
expect: content_blocks == 142
expect: content_items == 522
expect: content_entities == 51
expect: mods_failed == 2
expect: entities_alive >= 20

check: nold-thermal164-recipes
command: export JAVA_HOME="C:/Program Files/Eclipse Adoptium/jdk-21.0.8.9-hotspot"; A=C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-audit/1.6.4; D=run-owed-te164; rm -rf $D && mkdir -p $D/mods/1.6.4 && echo eula=true > $D/eula.txt && printf "server-port=25597\nlevel-seed=1710\nonline-mode=false\nmax-tick-time=-1\n" > $D/server.properties && cp "$A/CoFHCore-2.0.0.5.jar" "$A/ThermalExpansion-3.0.0.7.jar" "$A/CodeChickenCore-1.6.4-0.9.0.9-universal.jar" "$A/CodeChickenLib-universal-1.6.4-1.0.0.62.jar" "$A/ForgeMultipart-universal-1.6.4-1.0.0.250.jar" $D/mods/1.6.4/ || exit 1; mkdir -p build/devtools; ./gradlew runServerSubTest -q -PsubTestDir=$D -PselfTests=false "-PserverTickScript=$(pwd -W 2>/dev/null || pwd)/tools/dev/server-scripts/thermal164-machine-recipes.js" -PserverTickScriptFrom=20 -PautostopTicks=100 > build/devtools/te164-gradle.log 2>&1; grep "TE164:" $D/logs/latest.log
control-log: TE164: control: thermalexpansion\.util\.crafting\.PulverizerManager is loaded
expect-log: TE164: Furnace recipes [1-9]
expect-log: TE164: Pulverizer recipes [1-9]
expect-log: TE164: Sawmill recipes [1-9]
expect-log: TE164: Smelter recipes [1-9]
expect-log: TE164: Crucible recipes [1-9]
expect-log: TE164: iron ore in the pulverizer: true
reject-log: TE164: .*FAILED
```
