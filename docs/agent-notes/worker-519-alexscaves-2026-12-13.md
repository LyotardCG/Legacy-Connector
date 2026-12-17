# Worker notes #519 Alex's Caves 2.0.2 + Citadel, 2026-12-13

Retest by the reporter (nightly 0.5.7-nightly.421): "impossible to enter the world", crash `NoSuchMethodError ... EventPosePlayerHand.getResult()` in
`ClientEvents.onPoseHand`. Attachments in `test-mods-issues/519/retest-2026-12-13/` (main checkout, untrusted).

- The reporter had BOTH `citadel-2.6.3-1.20.1.jar` and native `citadel-2.7.1-1.21.1.jar` installed. The log also has 300+ `NoSuchMethodError:
  BlockItemWithSupplier.<init>(DeferredHolder, Item$Properties)` at registration (items fell back to stand-ins).
- Cause 1: `StandIns.declaredModIds`/`dependencyIds` compared the table header `[[mods]] #mandatory` (the template mods.toml, which Citadel 2.7.1 ships as is)
  to `[[mods]]` and found no mod id. `LibraryBridges.installedModernIds()` was therefore empty, so `SideBySidePlanner` and the native-library logic
  saw no native Citadel: the 1.20.1 Citadel became a "fallback library" (`Mc1201Tables.fallbackRoots`), which switches the `lib-calls.tsv` rows off for the
  callers (they link "their own API"), while the old modern-clash relocation moved that copy away. Net: Alex's Caves called the native classes with 1.20.1
  descriptors (BlockItemWithSupplier, EventPosePlayerHand.getResult). Fix: `StandIns.tableHeader` strips comments (test `StandInsTest`).
- Cause 2 (found by the repro after fix 1): with the id seen, the planner ran Citadel side by side (`libraries.tsv` flag `sideBySide`). Both copies mix into
  `LivingEntity` and define the same synched-data ids: the server crashed on creating a player (`Duplicate id value for 20!`,
  `citadel_registerData_l1201` -> `MiscCompat.define`). Citadel has mixins and entity data, so a second copy is not possible. Fix: Citadel is bridged
  to the native build (flag removed); the `lib-calls.tsv` rows then apply (BlockItemWithSupplier, EventPosePlayerHand/EventGetOutlineColor TriState).
  The legacy 1.20.1 Citadel jar is then not loaded at all (native build serves it). Tests that used Citadel as the sideBySide example now use the include switch.
- The reporter's theory (Alex's Caves needs Citadel for 1.20.1) is wrong for this layer: native 2.7.1 alone works (earlier worker runs, 1500 ticks); the
  1.20.1 copy is not needed and is ignored while the native one is installed.
- Not tested: any client (the crash itself is client-only, `onPoseHand` runs when a hand is rendered). Offline the call is now rewritten to
  `CitadelCompat.getResult`, which reads the TriState reflectively.

## Follow-ups (same day)

- Width of the header bug: of 36 native `neoforge.mods.toml` on disk (run-perfmods, issue folders, corpus) 5 have `[[mods]] #mandatory`: Citadel 2.7.1, ModernFix 5.28.0,
  MoreCulling 1.0.11, Iris Veil Compat 0.4.0, Thaumaturge 1.1.1. Others went through: `LegacyModLocator.fmlIdRenames` (anchored regex) and `LegacyJarInspector` /
  `Forge1201DependencyResolver` (own comment stripping) were fine; `NativeLibraries1201.MOD_ID` was unanchored (matched `#modId=` in comments) and double-quote only;
  all hand-rolled readers now use `loader/ModsToml` (comments, quotes of both kinds, spacing, multi-line strings and arrays, commented-out keys; `ModsTomlTest`).
  Not changed: `LegacyJarInspector.inspectForge1201` (full parser of its own, handles the inline form), `Gap1201` (offline tool).
- Citadel users without a 1.21.1 build (Alex's Mobs 1.22.9, Ice and Fire 2.1.13-beta-5), gap1201 with native Citadel 2.7.1 as target: Citadel members missing:
  `Citadel.sendMSGToAll/sendMSGToServer(Object)` (messages became payloads), `PacketBufferUtils.readItemStack/writeItemStack(ByteBuf, ItemStack)`,
  `CustomToolMaterial.<init>(String,int,int,float,float,int)` (2.7 adds a TagKey), class `CustomArmorMaterial`, and `setResult` of `EventGetFluidRenderType` /
  `EventGetStarBrightness` (rows written now, with the getters). The first four need design (payload adapter, registry-aware stack codec, tier tag, ArmorMaterial
  holder) and are not written.
- Server runs (shared lock): Alex's Mobs + native Citadel 2.7.1: `25 blocks, 278 items, 116 entity types, 6 block entity types`, Done in 8.8 s, silent failure checks 9/0, 0 NoSuchMethodError
  (one native-side ERROR line about spawn placements of Alex's Mobs entities). Only the 1.20.1 Citadel (no native) + Alex's Caves: Citadel runs as its translated copy (`library jar(s) loaded as the fallback`),
  353 blocks, 560 items, Done, 9/0: works; the report note says the native build is preferred when installed, which is accurate, so no new message.
