package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Listing the mods folder includes the jars of {@code mods/1.20.1/}, as listing it on Forge 1.20.1 included every mod. */
class ModsFolderListing1201Test {
    @TempDir
    Path game;

    private static String[] names(File[] files) {
        return Arrays.stream(files).map(f -> f.getParentFile().getName() + "/" + f.getName()).sorted().toArray(String[]::new);
    }

    @Test
    void theModsFolderListsTheLegacyJarsToo() throws Exception {
        Path mods = Files.createDirectories(game.resolve("mods"));
        Files.createFile(mods.resolve("native.jar"));
        Path legacy = Files.createDirectories(mods.resolve("1.20.1"));
        Files.createFile(legacy.resolve("lib.jar"));
        Files.createFile(legacy.resolve("readme.txt"));
        Files.createDirectories(legacy.resolve("nested"));
        Path modsDir = mods.toAbsolutePath().normalize();

        File dir = mods.toFile();
        File[] all = ForgeApiTail1201.withLegacyJars(dir, dir.listFiles(), f -> true, modsDir);
        assertArrayEquals(new String[] {"1.20.1/lib.jar", "1.20.1/readme.txt", "mods/1.20.1", "mods/native.jar"}, names(all));

        File[] jars = ForgeApiTail1201.withLegacyJars(dir, dir.listFiles(f -> f.getName().endsWith(".jar")), f -> f.getName().endsWith(".jar"), modsDir);
        assertArrayEquals(new String[] {"1.20.1/lib.jar", "mods/native.jar"}, names(jars));

        // the caller's own spelling of the folder is kept for the added entries
        File relative = new File(mods.toFile(), ".");
        File[] viaDot = ForgeApiTail1201.withLegacyJars(relative, relative.listFiles(), f -> true, modsDir);
        assertEquals(4, viaDot.length);
    }

    @Test
    void otherFoldersAndMissingPathsListAsBefore() throws Exception {
        Path mods = Files.createDirectories(game.resolve("mods"));
        Files.createDirectories(mods.resolve("1.20.1"));
        Path other = Files.createDirectories(game.resolve("config"));
        Files.createFile(other.resolve("a.toml"));
        File[] listed = other.toFile().listFiles();
        assertSame(listed, ForgeApiTail1201.withLegacyJars(other.toFile(), listed, f -> true, mods.toAbsolutePath().normalize()));
        assertSame(listed, ForgeApiTail1201.withLegacyJars(other.toFile(), listed, f -> true, null));
        assertEquals(null, ForgeApiTail1201.withLegacyJars(game.resolve("absent").toFile(), null, f -> true, mods.toAbsolutePath().normalize()));
    }
}
