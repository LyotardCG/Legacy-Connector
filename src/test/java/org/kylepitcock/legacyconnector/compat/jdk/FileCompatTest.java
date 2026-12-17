package org.kylepitcock.legacyconnector.compat.jdk;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FileCompatTest {

    @Test
    void realAndCanonicalPathsMatchTheJdk(@TempDir Path dir) throws Exception {
        Path sub = Files.createDirectories(dir.resolve("a").resolve("b"));
        Path dotted = sub.resolve("..").resolve("b");
        assertEquals(dotted.toRealPath(), FileCompat.toRealPath(dotted));
        assertEquals(dotted.toRealPath(), FileCompat.toRealPath(dotted)); // remembered
        File f = dotted.toFile();
        assertEquals(f.getCanonicalPath(), FileCompat.getCanonicalPath(f));
        assertEquals(f.getCanonicalFile(), FileCompat.getCanonicalFile(f));
    }

    @Test
    void aMissingPathStillThrows(@TempDir Path dir) {
        Path missing = dir.resolve("nothing-here");
        assertThrows(NoSuchFileException.class, () -> FileCompat.toRealPath(missing));
        assertThrows(NoSuchFileException.class, () -> FileCompat.toRealPath(missing));
    }
}
