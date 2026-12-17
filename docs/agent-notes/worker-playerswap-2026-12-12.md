# Player class swap (#336), worker notes 2026-12-12

Built: record class swaps at the coremod scan (`CoremodClassSwaps`, `coremod-swaps-<mc>.txt`), replay them for players on 1.7.10 and 1.12.2
(`core/swap`, `PlayerSwaps1710/1122`, seven `PlayerSwap*Mixin`), removed `GalacticraftPlayerHooks1122`.

Probe findings on Galacticraft: (1) the scan flagged 3,310 classes because the transformer rewrites every class through ASM: now compared by structure;
(2) no hooks were found because the stand-in `FMLDeobfuscatingRemapper.unmap` was the identity, so the transformer's name table held SRG names, and its
"deobfuscated" flag (vanilla class bytes visible) is false: now `unmap` returns the obfuscated names. Runtime recording had the same problem, so
Galacticraft's static hooks were never recorded or replayed before.

Not done / ideas
- Client slots (LocalPlayer, RemotePlayer mixins) are untested in a client.
- "No place" overrides: isServerWorld, getEyeHeight, getBedOrientationInDegrees, getLocationCape, getBrightnessForRender (1.12.2); clonePlayer, setInPortal (1.7.10).
- Other recorded Galacticraft hooks (camera, fog/sky colours, footprints renderer, armor damage) are listed in `tools/dev/agent-tasks/coremod-sites-1122.md`.
- Entities other than players are not swapped (same mechanism, no slots written).
- The transformer's own "did not complete injection" ERROR lines appear in the log during the scan (it checks per-class counts; the scan shows it only some classes). Harmless.

Server run (Galacticraft 1.12.2 alone, `tools/dev/class-swap-1122-probe.js`): the legacy view of a real ServerPlayer is GCEntityPlayerMP; Shift keeps the player
on a lander in the air and lets go on the ground (RIDE and DISMOUNT overrides dispatched); move, hurt, spectator, knockback dispatched. Moon footprints
not exercised (no Moon level in the plain server). Two defects found by the run and fixed: a client class loaded while reporting on a dedicated server
crashed the start (the dist cleaner throws a RuntimeException), and the constructor match prefixed non-shim types (GameProfile) with the shim package.
Probe over 11 other 1.12.2 coremod jars (OpenComputers, NTM, Future MC, Quark, Ice and Fire, Mekanism, ...): no class swaps, so the rule is not Galacticraft-shaped but
only Galacticraft uses it in the local library. 1.7.10 adapter: gated, not run on a server.
