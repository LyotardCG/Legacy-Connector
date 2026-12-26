package org.kylebeep.legacyconnector.loader;

import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Every archive of the mods folders that is not loaded has a reason for the log ({@link LeftOutJars}). */
class LeftOutJarsTest {
    @TempDir
    Path dir;

    @Test
    void anArchiveThatIsLeftOutHasAReason() throws IOException {
        Path nativePack = jar("n.jar", "META-INF/mods.toml", "META-INF/neoforge.mods.toml", "data/m/recipe/x.json");
        assertNull(LeftOutJars.reason(nativePack, false), "the game loads it from mods/");
        assertTrue(LeftOutJars.reason(nativePack, true).contains("move it there"));
        Path fabric = jar("f.jar", "fabric.mod.json", "a/B.class");
        assertTrue(LeftOutJars.reason(fabric, true).contains("Fabric"));
        String reason = LeftOutJars.reason(fabric, true);
        assertTrue(!reason.contains(dir.toString()) && !reason.contains(dir.getFileName().toString()), "no folder of the player's in the log");
        assertTrue(LeftOutJars.reason(jar("s.zip", "assets/m/x.png"), false).contains("not a mod"));
        assertTrue(LeftOutJars.reason(jar("u.jar", "a/B.class"), false).contains("has code"));
        assertTrue(LeftOutJars.reason(jar("t.jar", "META-INF/mods.toml"), true).contains("Forge mod"));
    }

    private Path jar(String name, String... files) throws IOException {
        Path p = dir.resolve(name);
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(p))) {
            for (String f : files) z.putNextEntry(new ZipEntry(f));
        }
        return p;
    }
}
