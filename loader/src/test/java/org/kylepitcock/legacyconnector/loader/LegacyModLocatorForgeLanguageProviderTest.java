package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Forge-era language providers (FMLModType LANGPROVIDER, alone or nested) are kept away from NeoForge 1.21.1, which stops the launch on them. */
class LegacyModLocatorForgeLanguageProviderTest {
    @TempDir
    Path dir;

    private static byte[] zip(String... nameThenContent) throws Exception {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream o = new ZipOutputStream(bytes)) {
            for (int i = 0; i < nameThenContent.length; i += 2) {
                o.putNextEntry(new ZipEntry(nameThenContent[i]));
                o.write(nameThenContent[i + 1].getBytes(StandardCharsets.ISO_8859_1));
                o.closeEntry();
            }
        }
        return bytes.toByteArray();
    }

    private static String manifest(String type) {
        return "Manifest-Version: 1.0\r\nFMLModType: " + type + "\r\n\r\n";
    }

    private static String nested(String type) throws Exception {
        return new String(zip("META-INF/MANIFEST.MF", manifest(type)), StandardCharsets.ISO_8859_1);
    }

    private Path write(String name, byte[] data) throws Exception {
        Path p = dir.resolve(name);
        Files.write(p, data);
        return p;
    }

    @Test
    void languageProviderJarIsTaken() throws Exception {
        Path p = write("provider.jar", zip("META-INF/MANIFEST.MF", manifest("LANGPROVIDER"),
                "META-INF/services/net.minecraftforge.forgespi.language.IModLanguageProvider", "a.Provider\n"));
        assertTrue(LegacyModLocator.forgeLanguageProvider(p));
    }

    @Test
    void libraryNestingALanguageProviderIsTaken() throws Exception {
        Path p = write("all.jar", zip("META-INF/MANIFEST.MF", manifest("LIBRARY"),
                "META-INF/jarjar/lang.jar", nested("LANGPROVIDER"), "META-INF/jarjar/lib.jar", nested("GAMELIBRARY")));
        assertTrue(LegacyModLocator.forgeLanguageProvider(p));
    }

    @Test
    void plainLibraryIsLeftAlone() throws Exception {
        Path p = write("lib.jar", zip("META-INF/MANIFEST.MF", manifest("LIBRARY"), "META-INF/jarjar/lib.jar", nested("GAMELIBRARY")));
        assertFalse(LegacyModLocator.forgeLanguageProvider(p));
    }

    @Test
    void nativeNeoForgeJarIsLeftAlone() throws Exception {
        Path p = write("native.jar", zip("META-INF/neoforge.mods.toml", "modLoader=\"javafml\"\n", "META-INF/jarjar/lang.jar", nested("LANGPROVIDER")));
        assertFalse(LegacyModLocator.forgeLanguageProvider(p));
    }
}
