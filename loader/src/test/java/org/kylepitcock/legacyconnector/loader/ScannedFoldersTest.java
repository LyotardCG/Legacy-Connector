package org.kylepitcock.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.List;
import java.util.TreeSet;
import org.junit.jupiter.api.Test;

/** A version whose jars are sorted into {@code mods/<version>/} is read from there: a folder missing in the scan lost its mods at the second launch. */
class ScannedFoldersTest {
    @Test
    void everyVersionFolderIsScanned() {
        Path mods = Path.of("mods");
        List<Path> scanned = LegacyModLocator.scannedFolders(mods);
        assertEquals(mods, scanned.get(0));
        var missing = new TreeSet<String>();
        for (String folder : LegacyModLocator.VERSION_FOLDERS) if (!scanned.contains(mods.resolve(folder))) missing.add(folder);
        assertTrue(missing.isEmpty(), "mods folders jars are sorted into but never read from: " + missing);
    }

    @Test
    void everyHostedVersionIsScanned() {
        Path mods = Path.of("mods");
        var missing = new TreeSet<String>();
        for (LegacyVersion v : LegacyVersion.values()) if (!LegacyModLocator.scannedFolders(mods).contains(mods.resolve(v.id()))) missing.add(v.id());
        assertTrue(missing.isEmpty(), "versions without a mods folder in the scan: " + missing);
    }
}
