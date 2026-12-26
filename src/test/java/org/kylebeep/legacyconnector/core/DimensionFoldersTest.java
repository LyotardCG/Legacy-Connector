package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.Stream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** The deletion of a dimension's saved chunks: all of them, or none. */
class DimensionFoldersTest {
    @TempDir
    Path world;

    private Path end() throws IOException {
        Path end = Files.createDirectories(world.resolve("DIM1"));
        for (String f : new String[] {"region/r.0.0.mca", "region/r.-1.0.mca", "entities/r.0.0.mca", "data/raids.dat"}) {
            Files.createDirectories(end.resolve(f).getParent());
            Files.write(end.resolve(f), f.getBytes());
        }
        return end;
    }

    @Test
    void aDimensionsFolderIsKnownByAnyPathToIt() throws IOException {
        Path end = end();
        assertTrue(DimensionFolders.names(end, end.toFile()));
        assertTrue(DimensionFolders.names(end, world.resolve("data/../DIM1/").toFile()));
        assertTrue(DimensionFolders.names(end, end.resolve("region").toFile()));
        assertFalse(DimensionFolders.names(end, end.resolve("data").toFile()), "a mod's own data in there");
        assertFalse(DimensionFolders.names(end, world.toFile()));
        assertFalse(DimensionFolders.names(end, world.resolve("region").toFile()));
    }

    @Test
    void theFolderGoesInOneStepAndIsSweptAfterwards() throws IOException {
        Path end = end();
        DimensionFolders.moveAside(world, end);
        assertFalse(Files.exists(end));
        end();
        DimensionFolders.moveAside(world, end); // a leftover of the first time is in the way
        DimensionFolders.sweep(world);
        try (Stream<Path> left = Files.list(world)) {
            assertEquals(0, left.count());
        }
    }

    @Test
    void aFailureLeavesEveryChunk() throws IOException {
        Path end = end();
        // the place it would go to is not there: the rename fails as it does for a file somebody holds open
        assertThrows(IOException.class, () -> DimensionFolders.moveAside(world.resolve("missing"), end));
        for (String f : new String[] {"region/r.0.0.mca", "region/r.-1.0.mca", "entities/r.0.0.mca", "data/raids.dat"}) {
            assertArrayEquals(f.getBytes(), Files.readAllBytes(end.resolve(f)));
        }
    }

    @Test
    void anyOtherFolderIsDeletedAsAlways() throws IOException {
        Path other = Files.createDirectories(world.resolve("backup/region"));
        Files.write(other.resolve("x"), new byte[1]);
        DimensionFolders.cleanDirectory(world.resolve("backup").toFile());
        assertTrue(Files.isDirectory(world.resolve("backup")));
        assertFalse(Files.exists(other));
        DimensionFolders.deleteDirectory(world.resolve("backup").toFile());
        assertFalse(Files.exists(world.resolve("backup")));
        assertFalse(DimensionFolders.deleteQuietly(null));
        assertThrows(IOException.class, () -> DimensionFolders.forceDelete(world.resolve("nothing").toFile()));
    }
}
