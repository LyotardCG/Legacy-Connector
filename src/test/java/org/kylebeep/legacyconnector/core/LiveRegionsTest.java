package org.kylebeep.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.*;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.InputStream;
import java.io.RandomAccessFile;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.function.Supplier;
import java.util.zip.DeflaterOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Old mods that open the region files of the running world change no byte of them, and see what the game saved since. */
class LiveRegionsTest {
    @TempDir
    Path folder;
    private Supplier<Path> before;
    private File file;

    @BeforeEach
    void aRegionAsTheGameHasItOpen() throws Exception {
        before = LiveRegions.world;
        LiveRegions.world = () -> folder;
        file = folder.resolve("region").resolve("r.0.0.mca").toFile();
        Files.createDirectories(file.toPath().getParent());
        Files.write(file.toPath(), new byte[8192]);
        save(0, 2, "first");
        assertNotEquals(0, file.length() % 4096, "the last sector is not filled up while the game has the file open");
    }

    @AfterEach
    void back() {
        LiveRegions.world = before;
    }

    /** What the game's RegionFile.write leaves: the chunk without padding, its place in the table. */
    private void save(int x, int sector, String data) throws Exception {
        var packed = new ByteArrayOutputStream();
        try (var out = new DeflaterOutputStream(packed)) {
            out.write(data.getBytes(StandardCharsets.UTF_8));
        }
        try (var out = new RandomAccessFile(file, "rw")) {
            out.seek(sector * 4096L);
            out.writeInt(packed.size() + 1);
            out.writeByte(2);
            out.write(packed.toByteArray());
            out.seek(x * 4L);
            out.writeInt(sector << 8 | 1);
        }
    }

    private static String text(InputStream in) throws Exception {
        assertNotNull(in);
        return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }

    @Test
    void a1710ModReadsAndChangesNothing() throws Exception {
        byte[] bytes = Files.readAllBytes(file.toPath());
        var region = new legacyconnector.v1_7_10.net.minecraft.world.chunk.storage.RegionFile(file);
        assertEquals("first", text(region.getChunkDataInputStream(0, 0)));
        assertFalse(region.chunkExists(1, 0));
        try (var out = region.getChunkDataOutputStream(1, 0)) {
            out.writeInt(5);
        }
        assertArrayEquals(bytes, Files.readAllBytes(file.toPath()));
        save(1, 3, "second");
        save(0, 4, "moved");
        assertTrue(region.chunkExists(1, 0));
        assertEquals("second", text(region.getChunkDataInputStream(1, 0)));
        assertEquals("moved", text(region.getChunkDataInputStream(0, 0)));
        bytes = Files.readAllBytes(file.toPath());
        region.close();
        assertArrayEquals(bytes, Files.readAllBytes(file.toPath()));
    }

    @Test
    void a1122ModReadsAndChangesNothing() throws Exception {
        byte[] bytes = Files.readAllBytes(file.toPath());
        var region = new legacyconnector.v1_12_2.net.minecraft.world.chunk.storage.RegionFile(file);
        assertEquals("first", text(region.getChunkDataInputStream(0, 0)));
        assertFalse(region.isChunkSaved(1, 0));
        try (var out = region.getChunkDataOutputStream(1, 0)) {
            out.writeInt(5);
        }
        assertArrayEquals(bytes, Files.readAllBytes(file.toPath()));
        save(1, 3, "second");
        assertEquals("second", text(region.getChunkDataInputStream(1, 0)));
        bytes = Files.readAllBytes(file.toPath());
        region.close();
        assertArrayEquals(bytes, Files.readAllBytes(file.toPath()));
    }

    @Test
    void anObjectFromBeforeTheWorldRanLetsGoOfTheFile() throws Exception {
        LiveRegions.world = () -> null;
        var old = new legacyconnector.v1_7_10.net.minecraft.world.chunk.storage.RegionFile(file);
        var newer = new legacyconnector.v1_12_2.net.minecraft.world.chunk.storage.RegionFile(file);
        LiveRegions.world = () -> folder;
        save(1, 3, "second");
        byte[] bytes = Files.readAllBytes(file.toPath());
        assertEquals("second", text(old.getChunkDataInputStream(1, 0)));
        assertEquals("second", text(newer.getChunkDataInputStream(1, 0)));
        try (var out = old.getChunkDataOutputStream(1, 0)) {
            out.writeInt(5);
        }
        old.close();
        newer.close();
        assertArrayEquals(bytes, Files.readAllBytes(file.toPath()));
    }

    @Test
    void aMissingFileOfTheWorldIsNotMade() {
        File none = folder.resolve("region").resolve("r.5.5.mca").toFile();
        assertNull(new legacyconnector.v1_7_10.net.minecraft.world.chunk.storage.RegionFile(none).getChunkDataInputStream(0, 0));
        assertNull(new legacyconnector.v1_12_2.net.minecraft.world.chunk.storage.RegionFile(none).getChunkDataInputStream(0, 0));
        assertFalse(none.exists());
        assertNull(legacyconnector.v1_7_10.net.minecraft.world.chunk.storage.RegionFileCache.getChunkInputStream(folder.resolve("DIM1").toFile(), 0, 0));
        assertFalse(Files.exists(folder.resolve("DIM1")), "nor its folder");
        legacyconnector.v1_7_10.net.minecraft.world.chunk.storage.RegionFileCache.clearRegionFileReferences();
    }

    @Test
    void aFileOfAnotherWorldKeepsItsTableAndIsFilledUpAtItsEnd() throws Exception {
        LiveRegions.world = () -> null;
        byte[] bytes = Files.readAllBytes(file.toPath());
        var region = new legacyconnector.v1_7_10.net.minecraft.world.chunk.storage.RegionFile(file);
        assertEquals("first", text(region.getChunkDataInputStream(0, 0)));
        try (var out = region.getChunkDataOutputStream(1, 0)) {
            out.write("own".getBytes(StandardCharsets.UTF_8));
        }
        assertEquals("own", text(region.getChunkDataInputStream(1, 0)));
        region.close();
        byte[] after = Files.readAllBytes(file.toPath());
        assertEquals(0, after.length % 4096);
        assertArrayEquals(Arrays.copyOfRange(bytes, 8192, bytes.length), Arrays.copyOfRange(after, 8192, bytes.length));
        assertEquals(2 << 8 | 1, java.nio.ByteBuffer.wrap(after).getInt(0), "the first chunk is still in the table");
    }

    @Test
    void theFoldersOfTheGame() {
        assertTrue(LiveRegions.gameOwns(folder.resolve("DIM-1/region/r.0.0.mca").toFile()));
        assertTrue(LiveRegions.gameOwns(folder.resolve("dimensions/a_mod/moon/region/r.0.0.mca").toFile()));
        assertFalse(LiveRegions.gameOwns(folder.resolve("a_mod/region/r.0.0.mca").toFile()), "a mod's own files");
        assertFalse(LiveRegions.gameOwns(folder.resolve("r.0.0.mca").toFile()));
    }
}
