package legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.OutputStream;
import java.net.URI;
import java.nio.file.FileSystem;
import java.nio.file.FileSystems;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** {@code Files.list} through the mods-folder bridge ({@code ForgeApiTail1201.filesList}). */
class FilesListInJar1201Test {
    /** Structurize lists the blueprint packs inside its own jar with {@code Files.list}: a path of a zip file system lists as before. */
    @Test
    void filesListInsideAJarListsItsEntries(@TempDir Path dir) throws Exception {
        Path jar = dir.resolve("packs.jar");
        try (OutputStream o = Files.newOutputStream(jar); ZipOutputStream z = new ZipOutputStream(o)) {
            z.putNextEntry(new ZipEntry("blueprints/a.blueprint"));
            z.closeEntry();
            z.putNextEntry(new ZipEntry("blueprints/b.blueprint"));
            z.closeEntry();
        }
        Path mods = dir.resolve("mods");
        Files.createDirectories(mods.resolve("1.20.1"));
        Files.createFile(mods.resolve("1.20.1").resolve("legacy.jar"));
        try (FileSystem fs = FileSystems.newFileSystem(URI.create("jar:" + jar.toUri()), Map.of())) {
            try (var s = ForgeApiTail1201.filesList(fs.getPath("/blueprints"), mods.toAbsolutePath().normalize())) {
                assertEquals(List.of("a.blueprint", "b.blueprint"), s.map(p -> p.getFileName().toString()).sorted().toList());
            }
        }
        // the mods folder itself still shows the legacy subfolder's jars
        try (var s = ForgeApiTail1201.filesList(mods, mods.toAbsolutePath().normalize())) {
            assertTrue(s.anyMatch(p -> p.getFileName().toString().equals("legacy.jar")));
        }
    }
}
