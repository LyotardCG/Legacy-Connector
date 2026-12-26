package legacyconnector.v1_7_10.net.minecraft.nbt;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** NBT files: write(File) and safeWrite write what read(File) reads, uncompressed as in 1.7.10; gzipped ones of earlier builds are still read. */
class CompressedStreamToolsTest {
    @TempDir
    Path dir;

    private static NBTTagCompound tag() {
        NBTTagCompound tag = new NBTTagCompound();
        tag.setInteger("value", 42);
        return tag;
    }

    @Test
    void aWrittenFileIsReadAgain() throws IOException {
        File file = dir.resolve("a.dat").toFile();
        assertNull(CompressedStreamTools.read(file));
        CompressedStreamTools.write(tag(), file);
        assertEquals(42, CompressedStreamTools.read(file).getInteger("value"));
    }

    @Test
    void safeWriteReplacesTheFileUncompressed() throws IOException {
        File file = dir.resolve("b.dat").toFile();
        CompressedStreamTools.write(new NBTTagCompound(), file);
        CompressedStreamTools.safeWrite(tag(), file);
        assertEquals(10, Files.readAllBytes(file.toPath())[0]); // a compound's type id, no gzip header
        assertFalse(dir.resolve("b.dat_tmp").toFile().exists());
        assertEquals(42, CompressedStreamTools.read(file).getInteger("value"));
    }

    @Test
    void aGzippedFileIsStillRead() throws IOException {
        File file = dir.resolve("c.dat").toFile();
        try (var out = new FileOutputStream(file)) {
            CompressedStreamTools.writeCompressed(tag(), out);
        }
        assertEquals(42, CompressedStreamTools.read(file).getInteger("value"));
    }
}
