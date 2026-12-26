# ntc3, third round: popular 1.7.10 mods rated "fails" or "partial" (2026-12-22)

Branch `b21-ntc3`. Everything here is compiled with javac; five unit tests pass (`RotationAxes1710Test`, `Lwjgl2DebugCallbackRemapTest`). Nothing ran in a game or on a server.

## Ratings against the newest probe (0.6.2-nightly.54: 476 links, 21 stubs, 22 mod or shim gaps, 3 library gaps)

- **Stale:** the "corpus" fails of October are one broken pack run. The "partial" client entries of 2026-11-07 (AbyssalCraft, ChromatiCraft, GeoStrata, Erebus, More Planets,
  Vehicle Mod, MCHeli, Starminer) are old surveys; none has a newer client run to replace it.
- **Come from the probed set, not from one jar:** Mekanism, Mekanism CE, TechReborn and OpenComputers miss `TMultiPart.readDesc/writeDesc/getWriteStream` in the big set. TechReborn
  with ForgeMultipart 1.2.0.345, and Mekanism 9.1.1 with OpenComputers 1.8.10 and that ForgeMultipart, link with 0 unresolved references (offline link check). What in the big set
  causes it (a second ForgeMultipart build or another version's) was not found.
- **Another mod's version does not fit:** Alfheim, AM2 Playground, Armored Arms, CatFrameCompat, GTNH Customizer, CPM OSC, EnviroMine, IC2 Additions, InfiniStack, Mod Tweaker 2,
  OK Progressions, ServerUtilities, StatTweaker, Better Line Break. Read from the probe records, not checked jar by jar.
- **Ours:** Distant Horizons (debug callbacks, added here; its jar is too big for an offline check in 700 MB, so only the remapping is tested). Open: LoTAS (`IntegratedServer` constructor), SwanSong (`GL20.glVertexAttribPointer` with a ShortBuffer,
  `Vector3d.set(Vector4dc)`), Mystcraft 0.12.3.04 (`GuiBook` constructor, probably two builds in one set).

## Lanes

1.0 to 1.7.2 run on this shim and get every fix. The in-place lanes (1.13.2 to 1.20.1) use the modern classes: not affected. Beta was not checked.

| Fix | 1.12.2 family |
| --- | --- |
| own label, no second name tag | not affected (its shim draws all tags) |
| `shouldCheckWeakPower`, mod boats | same fixes on b21-ncopy |
| `isAABBInMaterial` with flowing liquids | `World.isMaterialInBB` counts the whole block: for b21-ncopy to compare with 1.12.2 |
| `Item.getFontRenderer`, `getWeakChanges` | already there |
| `getValidRotations` | has its own rule |
| `ForgeHooks.onPickBlock` | missing in the shim: for b21-ncopy |
| LWJGL 2 debug callbacks | KHR and GL43 there; ARB and AMD missing |
| `ARBBufferObject` | not checked |
| NEI names and variants | not checked |

## Limits

- A mod boat does not break from a long fall. An extra label drawn beside the game's own tag now hides the game's tag.
- `getWeakChanges` is asked only when a legacy tile entity block is placed or removed, like `onNeighborChange` here.
- `API.setOverrideName` changes the tooltip, not the name a recipe viewer searches.
- Left from the open list, with the audit jars that call them: `TextureMap` mipmap and anisotropy setters (2, both performance mods), `addSubstitutionAlias` (Factorization),
  `activateNextShader` (TerraFirmaCraft), `onDrawBlockHighlight` (Factorization), `completeResourceLocation` (1). No audit jar calls `provideLanClient`,
  `handleExit`, `orientBedCamera`, `updateAnimations`; `listAnimatedSprites` has one reader (a performance mod).
- The offline link check does not report a missing `org/lwjgl` class: the jar of a mod that uses `ARBBufferObject` showed 0 unresolved references before the class existed.

## Server checks owed

```checks
check: ntc3-1710-popular
jar: 1.7.10 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-audit/1.7.10/Mekanism-1.7.10-9.1.1.1031.jar
jar: 1.7.10 C:/Users/Kyleb/IdeaProjects/Legacy-Connector/test-mods-audit/1.7.10/ForgeMultipart-1.7.10-1.2.0.345-universal.jar
expect: mods_failed == 0
reject-log: (VerifyError|AbstractMethodError|NoSuchMethodError)
control-log: Loading \d+ legacy mod
```

In a client: hit and board an IC2 boat; a Thermal Expansion item's tooltip and stack count; a mod mob with its own label (one name only); a lever behind a machine that refuses weak power.
