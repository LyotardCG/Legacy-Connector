# Thaumcraft 6 addon API for Thaumaturge

This optional NeoForge mod lets Forge 1.12.2 add-ons written for Thaumcraft 6 (6.1.BETA26) run on Thaumaturge 1.1. It is MIT licensed like Legacy Connector and holds only its own code: the provider (`Tc6Provider`), which answers the Thaumcraft 6 API through Thaumaturge, and a few replacements under Thaumcraft 6 names (`BiomeHandler`, `SoundsTC`, `ThaumcraftCraftingManager`, `CasterManager` and two packets).

The Thaumcraft 6 classes add-ons still link against (the public API, and implementation classes such as `DustTriggerMultiblock` or mobs add-ons subclass) are not in this jar. It lists them in `META-INF/legacyconnector/legacy-classes.txt`, and Legacy Connector takes them from your own Thaumcraft 6 jar when the game starts (`LegacyApiDonors`, wiki Bridges). The replaced game entrypoint, mixins, registrations and packet channel stay out.

## Install

1. Put this jar, Thaumaturge and Legacy Connector in `mods/`.
2. Put your own Thaumcraft 6 jar (6.1.BETA26) in `mods/1.12.2/api/`. It is read for the listed classes and never loaded as a mod.
3. Put the Thaumcraft 6 add-ons in `mods/1.12.2/`.

A Thaumcraft 6 jar anywhere else in `mods` means the pack runs the real Thaumcraft 6: this provider then stays out and the add-ons run on it.

## Build

With Java 21, from the repository root. The jars below are only compiled against, never packaged.

```sh
./gradlew -p examples/thaumaturge-tc6-api build \
  -PtranslatedTc6=/path/to/.legacyconnector/cache/Thaumcraft-converted.jar \
  -PlegacyRuntime=/path/to/.legacyconnector/cache/legacyconnector-runtime.jar \
  -PthaumaturgeJar=/path/to/mods/thaumaturge.jar
```

The tests check that the jar holds no Thaumcraft 6 class and that every type the add-ons need is its own or listed and present in the translated Thaumcraft 6 jar.

## Limits

The provider queries Thaumaturge's item aspect index, aura, warp, research and seal-item APIs. The older mutable aspect lists and named aspect singletons retain their original binary contracts. The biome helper reads Thaumaturge's biome aura data map and preserves the legacy add-on's blacklist flags. Persisting those flags across modern world generation, registering native seal behavior and executing old golem tasks still need implementation. Native Thaumaturge includes cursor-based inventory scanning with its thaumometer.
