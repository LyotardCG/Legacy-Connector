package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class NativeSuccessorApis1122Test {
    private static LegacyJar jar(Path path, String id) throws IOException {
        Files.writeString(path, "x");
        LegacyJar jar = new LegacyJar(path);
        jar.version = LegacyVersion.V1_12_2;
        LegacyModDecl mod = new LegacyModDecl();
        mod.legacyId = id;
        jar.mods.add(mod);
        return jar;
    }

    private static Path mods(Path root, String config) throws IOException {
        Path mods = Files.createDirectories(root.resolve("mods"));
        if (config != null) {
            Files.createDirectories(root.resolve("config"));
            Files.writeString(root.resolve("config/legacyconnector.properties"), config);
        }
        return mods;
    }

    @AfterEach
    void forget() {
        LegacyApiLibraries1122.clearInPlace();
    }

    @Test
    void onByDefault_theJarServesAsTheApiLibraryWhereItIs(@TempDir Path root) throws IOException {
        Path mods = mods(root, null);
        LegacyJar forest = jar(mods.resolve("twilightforest-1.12.2.jar"), "twilightforest");
        List<LegacyJar> legacy = new ArrayList<>(List.of(forest));

        NativeSuccessorApis1122.apply(mods, legacy, Set.of("twilightforest"), List.of());

        assertTrue(NativeSuccessorApis1122.enabled());
        assertTrue(legacy.isEmpty());
        assertEquals("x", Files.readString(mods.resolve("twilightforest-1.12.2.jar")));
        assertFalse(Files.exists(mods.resolve("1.12.2")));
        assertTrue(LegacyApiLibraries1122.holdsInPlace("twilightforest"));
    }

    @Test
    void switchedOff_theOriginalJarRunsAndNoFileIsTouched(@TempDir Path root) throws IOException {
        Path mods = mods(root, "experimental.nativeApiLibraries = false\n");
        LegacyJar forest = jar(mods.resolve("twilightforest-1.12.2.jar"), "twilightforest");
        List<LegacyJar> legacy = new ArrayList<>(List.of(forest));

        NativeSuccessorApis1122.apply(mods, legacy, Set.of("twilightforest"), List.of());

        assertFalse(NativeSuccessorApis1122.enabled());
        assertEquals(List.of(forest), legacy);
        assertEquals("x", Files.readString(mods.resolve("twilightforest-1.12.2.jar")));
        assertFalse(Files.exists(mods.resolve("1.12.2")));
        assertFalse(LegacyApiLibraries1122.holdsInPlace("twilightforest"));
    }

    @Test
    void switchedOnExplicitly_theJarServesAsTheApiLibraryWhereItIs(@TempDir Path root) throws IOException {
        Path mods = mods(root, "experimental.nativeApiLibraries = true\n");
        LegacyJar forest = jar(mods.resolve("twilightforest-1.12.2.jar"), "twilightforest");
        LegacyJar addon = jar(mods.resolve("addon.jar"), "addon");
        List<LegacyJar> legacy = new ArrayList<>(List.of(forest, addon));

        NativeSuccessorApis1122.apply(mods, legacy, Set.of("twilightforest"), List.of());

        assertTrue(NativeSuccessorApis1122.enabled());
        assertEquals(List.of(addon), legacy);
        assertEquals("x", Files.readString(mods.resolve("twilightforest-1.12.2.jar")));
        assertFalse(Files.exists(mods.resolve("1.12.2")));
        assertTrue(LegacyApiLibraries1122.holdsInPlace("twilightforest"));
    }

    @Test
    void excludedIdsKeepRunning(@TempDir Path root) throws IOException {
        Path mods = mods(root, "experimental.nativeApiLibraries = true\nmods.nativeApi.exclude = twilightforest\n");
        LegacyJar forest = jar(mods.resolve("twilightforest-1.12.2.jar"), "twilightforest");
        List<LegacyJar> legacy = new ArrayList<>(List.of(forest));

        NativeSuccessorApis1122.apply(mods, legacy, Set.of("twilightforest"), List.of());

        assertEquals(List.of(forest), legacy);
        assertFalse(LegacyApiLibraries1122.holdsInPlace("twilightforest"));
    }

    private static LegacyJar zip(Path path, String id, java.util.Map<String, String> entries) throws IOException {
        LegacyJar jar = jar(path, id);
        try (var out = new java.util.zip.ZipOutputStream(Files.newOutputStream(path))) {
            for (var e : entries.entrySet()) {
                out.putNextEntry(new java.util.zip.ZipEntry(e.getKey()));
                out.write(e.getValue().getBytes(java.nio.charset.StandardCharsets.UTF_8));
                out.closeEntry();
            }
        }
        return jar;
    }

    /** The pack asked for the original script library beside its native build ({@code bridges.crafttweaker1122.enabled = false}). */
    @Test
    void aLibraryWhoseBridgeIsSwitchedOffRunsBesideTheNativeBuild(@TempDir Path root) throws IOException {
        Path mods = mods(root, "bridges.crafttweaker1122.enabled = false\n");
        var classes = java.util.Map.of("c/C.class", "Lnet/minecraftforge/event/RegistryEvent$Register;", "assets/crafttweaker/lang/en_us.lang", "a=b");
        LegacyJar library = zip(mods.resolve("scripts.jar"), "crafttweaker", classes);
        LegacyJar other = zip(mods.resolve("other.jar"), "other", classes);
        List<LegacyJar> legacy = new ArrayList<>(List.of(library, other));

        NativeSuccessorApis1122.apply(mods, legacy, Set.of("crafttweaker", "other"), List.of());

        assertEquals(List.of(library), legacy);
        assertFalse(LegacyApiLibraries1122.holdsInPlace("scripts.jar"));

        LegacyApiLibraries1122.clearInPlace();
        legacy = new ArrayList<>(List.of(library));
        NativeSuccessorApis1122.apply(mods(Files.createDirectories(root.resolve("default")), null), legacy, Set.of("crafttweaker"), List.of());
        assertTrue(legacy.isEmpty(), "with the bridge on the jar is only the API library");
    }

    @Test
    void aSwitchedOffBridgeDoesNotRunContentTwice(@TempDir Path root) throws IOException {
        Path mods = mods(root, "bridges.crafttweaker1122.enabled = false\n");
        LegacyJar withModels = zip(mods.resolve("scripts.jar"), "crafttweaker", java.util.Map.of("c/C.class", "x", "assets/c/models/item/book.json", "{}"));
        List<LegacyJar> legacy = new ArrayList<>(List.of(withModels));

        NativeSuccessorApis1122.apply(mods, legacy, Set.of("crafttweaker"), List.of());

        assertTrue(legacy.isEmpty());
    }

    /** A block model library (its blockstate loader is set up by its own preInit) next to its 1.21.1 build. */
    @Test
    void aLibraryWithoutContentRunsBesideTheNativeBuild(@TempDir Path root) throws IOException {
        Path mods = mods(root, null);
        LegacyJar library = zip(mods.resolve("library.jar"), "library", java.util.Map.of("l/Library.class", "net/minecraftforge/client/model/ModelLoaderRegistry"));
        LegacyJar registering = zip(mods.resolve("events.jar"), "events", java.util.Map.of("a/A.class", "Lnet/minecraftforge/event/RegistryEvent$Register;"));
        LegacyJar old = zip(mods.resolve("gameregistry.jar"), "gameregistry", java.util.Map.of("b/B.class", "net/minecraftforge/fml/common/registry/GameRegistry"));
        LegacyJar models = zip(mods.resolve("models.jar"), "models", java.util.Map.of("c/C.class", "x", "assets/c/models/item/book.json", "{}"));
        LegacyJar map = zip(mods.resolve("map.jar"), "map", java.util.Map.of("m/Map.class", "x"));
        LegacyJar addon = jar(mods.resolve("addon.jar"), "addon");
        addon.mods.getFirst().dependencies = "required-after:forge;required-after:Library@[1.0,);required-after:events;required-after:gameregistry;required-after:models;after:map";
        List<LegacyJar> legacy = new ArrayList<>(List.of(library, registering, old, models, map, addon));

        NativeSuccessorApis1122.apply(mods, legacy, Set.of("library", "events", "gameregistry", "models", "map"), List.of());

        assertEquals(List.of(library, addon), legacy, "a mod nobody requires (map) does not run twice");
        assertFalse(LegacyApiLibraries1122.holdsInPlace("library.jar"));
        assertTrue(LegacyApiLibraries1122.holdsInPlace("events.jar"));
    }
}
