package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylepitcock.legacyconnector.loader.transform.NativeClasses1201;

/**
 * A native NeoForge language-provider library jar (the Scala library of Scalable Cats Force: no neoforge.mods.toml, a NeoForge IModLanguageLoader
 * service) is known to frame computation; the Forge build of the same provider (Forge's IModLanguageProvider service) next to it in the folder is not.
 */
class LanguageLibraryClassesTest {
    private static void jar(Path file, String service) throws Exception {
        try (OutputStream out = Files.newOutputStream(file); ZipOutputStream zip = new ZipOutputStream(out)) {
            zip.putNextEntry(new ZipEntry("META-INF/services/" + service));
            zip.write("some.Loader\n".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
            zip.putNextEntry(new ZipEntry("scala/Option.class"));
            zip.write(new byte[] {(byte) 0xCA, (byte) 0xFE});
            zip.closeEntry();
        }
    }

    @Test
    void onlyTheNeoForgeProviderIsIndexed(@TempDir Path mods) throws Exception {
        jar(mods.resolve("scf-neoforge.jar"), "net.neoforged.neoforgespi.language.IModLanguageLoader");
        jar(mods.resolve("scf-forge.jar"), "net.minecraftforge.forgespi.language.IModLanguageProvider");
        try {
            LibraryBridges.modernModIds(mods);
            String jars = NativeClasses1201.fingerprint();
            assertTrue(jars.contains("scf-neoforge.jar"), jars);
            assertFalse(jars.contains("scf-forge.jar"), jars);
        } finally {
            NativeClasses1201.setJars(List.of());
        }
    }
}
