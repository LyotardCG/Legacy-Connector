package legacyconnector.v1_12_2.net.minecraftforge.fml.relauncher.libraries;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Forge's library folders and the list of mod files it looked through. */
class LibrariesTest {
    @TempDir
    Path folder;

    @Test
    void artifactsNameTheirFiles() {
        var plain = new Artifact(null, "a.b:lib:1.2:all@zip", null);
        assertEquals("lib-1.2-all.zip", plain.getFilename());
        assertEquals(Path.of("a", "b", "lib", "1.2", "lib-1.2-all.zip").toString(), plain.getPath());
        assertFalse(plain.isSnapshot());
        assertTrue(plain.matchesID(new Artifact(null, "a.b:lib:9:all", null)));
        assertFalse(plain.matchesID(new Artifact(null, "a.b:lib:1.2", null)));
        assertTrue(plain.compareTo(new Artifact(null, "a.b:lib:1.10:all", null)) < 0);
        var built = new Artifact(null, "a.b:lib:1-SNAPSHOT", "20180101.010101");
        assertEquals("lib-1-SNAPSHOT-20180101.010101.jar", built.getFilename());
        assertTrue(built.compareVersion(new Artifact(null, "a.b:lib:1-SNAPSHOT", "20180102.010101")) < 0);
    }

    @Test
    void repositoriesFindWhatIsThere() throws Exception {
        Repository repo = Repository.create(folder.toFile(), "test repository");
        assertSame(repo, Repository.get("test repository"));
        var lib = new Artifact(repo, "a.b:lib:1.2", null);
        assertNull(repo.resolve(lib));
        Files.createDirectories(folder.resolve("a/b/lib/1.2"));
        Files.writeString(folder.resolve("a/b/lib/1.2/lib-1.2.jar"), "");
        assertSame(lib, repo.resolve(lib));

        Path builds = Files.createDirectories(folder.resolve("a/b/lib/2-SNAPSHOT"));
        var list = new SnapshotJson();
        list.add(new SnapshotJson.Entry("20180101.010101", null));
        list.add(new SnapshotJson.Entry("20180103.010101", null));
        assertEquals("20180103.010101", list.getLatest());
        list.write(builds.resolve(SnapshotJson.META_JSON_FILE).toFile());
        Files.writeString(builds.resolve("lib-2-SNAPSHOT-20180101.010101.jar"), "");
        Artifact found = repo.resolve(new Artifact(repo, "a.b:lib:2-SNAPSHOT", null));
        assertNotNull(found);
        assertEquals("20180101.010101", found.getTimestamp()); // the newer build's file is missing
    }

    @Test
    void modFilesOfTheGameFolder() throws Exception {
        Path mods = Files.createDirectories(folder.resolve("mods/1.12.2"));
        Files.writeString(mods.resolve("B.jar"), "");
        Files.writeString(folder.resolve("mods/c.zip"), "");
        Files.writeString(folder.resolve("mods/a.jar"), "");
        Files.writeString(folder.resolve("mods/readme.txt"), "");
        assertEquals(List.of("a.jar", "B.jar", "c.zip"), LibraryManager.modFiles(folder.toFile(), "mods/c.zip,mods/missing.jar").stream().map(java.io.File::getName).toList());
        assertTrue(LibraryManager.flattenLists(folder.toFile()).isEmpty());
        assertEquals("ModSide", LibraryManager.MODSIDE.toString());
    }
}
