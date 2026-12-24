package org.kylepitcock.legacyconnector.loader;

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
}
