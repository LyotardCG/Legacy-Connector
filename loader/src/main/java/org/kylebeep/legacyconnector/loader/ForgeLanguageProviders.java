package org.kylebeep.legacyconnector.loader;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/**
 * Recognises Forge-era FML language providers. A class of its own, without FML types: the offline gap report ({@code tools/Gap1201}) asks it too, and
 * {@link LegacyModLocator} cannot load there (it implements an FML interface the report's class path does not hold).
 */
public final class ForgeLanguageProviders {
    private ForgeLanguageProviders() {}

    /**
     * A jar of the Forge era that is, or nests under {@code META-INF/jarjar/}, an FML language provider ({@code FMLModType: LANGPROVIDER}: Forge's Kotlin for
     * Forge 4.x, Scala providers). NeoForge 1.21.1's FML has no such type and stops the launch on it. A jar with {@code neoforge.mods.toml} is not taken.
     */
    public static boolean isProvider(Path archive) {
        try (ZipFile zip = new ZipFile(archive.toFile())) {
            if (zip.getEntry("META-INF/neoforge.mods.toml") != null) return false;
            ArchiveBudget budget = ArchiveBudget.inMemory();
            for (var en = zip.entries(); en.hasMoreElements(); ) {
                ZipEntry e = en.nextElement();
                String n = e.getName();
                if (n.equals("META-INF/MANIFEST.MF")) {
                    try (InputStream in = zip.getInputStream(e)) {
                        if (langProviderManifest(budget.read(in))) return true;
                    }
                } else if (org.kylebeep.legacyconnector.loader.transform.NestedCopies1201.nestedJarPath(n)) {
                    try (InputStream in = zip.getInputStream(e)) {
                        if (nestedLanguageProvider(budget.read(in), 1, budget)) return true;
                    }
                }
            }
        } catch (IOException | RuntimeException e) {
            return false;
        }
        return false;
    }

    static boolean nestedLanguageProvider(byte[] data, int depth, ArchiveBudget budget) {
        if (depth > 3) return false;
        try (java.util.zip.ZipInputStream zin = new java.util.zip.ZipInputStream(new java.io.ByteArrayInputStream(data))) {
            for (ZipEntry e = zin.getNextEntry(); e != null; e = zin.getNextEntry()) {
                String n = e.getName();
                if (n.equals("META-INF/MANIFEST.MF") && langProviderManifest(budget.read(zin))) return true;
                if (org.kylebeep.legacyconnector.loader.transform.NestedCopies1201.nestedJarPath(n) && nestedLanguageProvider(budget.read(zin), depth + 1, budget)) return true;
            }
        } catch (IOException | RuntimeException e) {
            return false;
        }
        return false;
    }

    private static boolean langProviderManifest(byte[] manifest) throws IOException {
        String type = new java.util.jar.Manifest(new java.io.ByteArrayInputStream(manifest)).getMainAttributes().getValue("FMLModType");
        return type != null && type.strip().equalsIgnoreCase("LANGPROVIDER");
    }
}
