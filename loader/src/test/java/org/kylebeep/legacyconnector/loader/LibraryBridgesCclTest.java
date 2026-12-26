package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The NEI bridge's synthesized codechicken/lib stands in only without a real legacy CodeChickenLib: the forward-stage folders count too (mc1112 pre-flight, BrandonsCore). */
class LibraryBridgesCclTest {
    @Test
    void ccl1112InItsFolderIsReal(@TempDir Path mods) throws IOException {
        assertFalse(LibraryBridges.realCodeChickenLib(mods));
        Files.createDirectories(mods.resolve("1.11.2"));
        Files.createFile(mods.resolve("1.11.2").resolve("CodeChickenLib-1.11.2-3.0.0.328-universal.jar"));
        assertTrue(LibraryBridges.realCodeChickenLib(mods));
    }

    @Test
    void ccl1112InModsIsReal(@TempDir Path mods) throws IOException {
        Files.createFile(mods.resolve("CodeChickenLib-1.11.2-3.0.0.328-universal.jar"));
        assertTrue(LibraryBridges.realCodeChickenLib(mods));
    }

    @Test
    void modernCclIsNotReal(@TempDir Path mods) throws IOException {
        Files.createFile(mods.resolve("CodeChickenLib-1.21.1-4.5.0.jar"));
        assertFalse(LibraryBridges.realCodeChickenLib(mods));
    }

    private static void jar(Path file, String... entries) throws IOException {
        try (java.util.zip.ZipOutputStream z = new java.util.zip.ZipOutputStream(Files.newOutputStream(file))) {
            for (String e : entries) {
                z.putNextEntry(new java.util.zip.ZipEntry(e));
                z.closeEntry();
            }
        }
    }

    @Test
    void renamedLegacyJarIsRecognisedByContent(@TempDir Path mods) throws IOException {
        Files.createDirectories(mods.resolve("1.11.2"));
        jar(mods.resolve("1.11.2").resolve("ccl.jar"), "codechicken/lib/CodeChickenLib.class", "mcmod.info");
        assertTrue(LibraryBridges.realCodeChickenLib(mods));
    }

    @Test
    void modernJarWithModMetadataIsNotReal(@TempDir Path mods) throws IOException {
        jar(mods.resolve("ccl.jar"), "codechicken/lib/CodeChickenLib.class", "META-INF/neoforge.mods.toml");
        assertFalse(LibraryBridges.realCodeChickenLib(mods));
    }

    private static final String[] LIBRARY = {"codechicken/lib/render/CCRenderState.class", "codechicken/lib/config/ConfigFile.class", "codechicken/lib/vec/Vector3.class"};

    /** CodeChickenCore 1.5.2 holds the library: with half of it replaced its coremod plugin failed on ConfigTag.removeTag. */
    @Test
    void codeChickenCoreWithTheLibraryInsideIsReal(@TempDir Path mods) throws IOException {
        jar(mods.resolve("core.jar"), "codechicken/core/launch/CodeChickenCorePlugin.class", LIBRARY[0], LIBRARY[1], LIBRARY[2], "mcmod.info");
        assertTrue(LibraryBridges.realCodeChickenLib(mods));
    }

    /** The older CodeChickenCore expects the library in a jar of its own; a mod's shaded copy is not the library either. */
    @Test
    void theCoreAloneOrACopyInAnotherModIsNotReal(@TempDir Path mods) throws IOException {
        jar(mods.resolve("core.jar"), "codechicken/core/launch/CodeChickenCorePlugin.class", "mcmod.info");
        jar(mods.resolve("backpack.jar"), LIBRARY[0], LIBRARY[1], LIBRARY[2], "mcmod.info");
        assertFalse(LibraryBridges.realCodeChickenLib(mods));
    }
}
