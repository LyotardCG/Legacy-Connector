package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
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
class ForgeLanguageProvidersTest {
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
        assertTrue(ForgeLanguageProviders.isProvider(p));
    }

    @Test
    void libraryNestingALanguageProviderIsTaken() throws Exception {
        Path p = write("all.jar", zip("META-INF/MANIFEST.MF", manifest("LIBRARY"),
                "META-INF/jarjar/lang.jar", nested("LANGPROVIDER"), "META-INF/jarjar/lib.jar", nested("GAMELIBRARY")));
        assertTrue(ForgeLanguageProviders.isProvider(p));
    }

    @Test
    void nestedJarsAreReadWithinTheArchiveBudget() throws Exception {
        byte[] jar = zip("META-INF/jarjar/big.jar", "x".repeat(100_000), "META-INF/jarjar/lang.jar", nested("LANGPROVIDER"));
        assertTrue(ForgeLanguageProviders.nestedLanguageProvider(jar, 1, new ArchiveBudget(200_000, 200_000)));
        assertFalse(ForgeLanguageProviders.nestedLanguageProvider(jar, 1, new ArchiveBudget(50_000, 200_000)));
        assertFalse(ForgeLanguageProviders.nestedLanguageProvider(jar, 1, new ArchiveBudget(200_000, 100_000)), "all levels count together");
        assertThrows(ArchiveBudget.LimitException.class, () -> Forge1201Holdbacks.nested(jar, new java.util.HashSet<>(), 1, new ArchiveBudget(50_000, 200_000)));
    }

    @Test
    void plainLibraryIsLeftAlone() throws Exception {
        Path p = write("lib.jar", zip("META-INF/MANIFEST.MF", manifest("LIBRARY"), "META-INF/jarjar/lib.jar", nested("GAMELIBRARY")));
        assertFalse(ForgeLanguageProviders.isProvider(p));
    }

    @Test
    void nativeNeoForgeJarIsLeftAlone() throws Exception {
        Path p = write("native.jar", zip("META-INF/neoforge.mods.toml", "modLoader=\"javafml\"\n", "META-INF/jarjar/lang.jar", nested("LANGPROVIDER")));
        assertFalse(ForgeLanguageProviders.isProvider(p));
    }
}
