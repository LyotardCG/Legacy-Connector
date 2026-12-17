package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** A nested copy of a library whose native build is installed does not count as the mod's own classes (FML loads the native build instead). */
class NestedReplacedByNative1201Test {
    @AfterEach
    void reset() {
        NativeClasses1201.setJars(List.of());
    }

    private static Path nativeJar(Path dir, String... classes) throws IOException {
        Path jar = dir.resolve("native.jar");
        try (OutputStream o = Files.newOutputStream(jar); ZipOutputStream z = new ZipOutputStream(o)) {
            for (String c : classes) {
                z.putNextEntry(new ZipEntry(c + ".class"));
                z.write(new byte[] {(byte) 0xCA, (byte) 0xFE});
                z.closeEntry();
            }
        }
        return jar;
    }

    @Test
    void aLibraryWithItsNativeBuildInstalledIsReplaced(@TempDir Path dir) throws IOException {
        NativeClasses1201.setJars(List.of(nativeJar(dir, "lib/api/registry/DeferredRegister", "lib/api/registry/Registrar", "lib/api/event/Event",
                "lib/api/networking/Net")));
        // the nested 1.20.1 copy: the same library, with a class the native build dropped
        assertTrue(Forge1201Transformer.replacedByNative(List.of("lib/api/registry/DeferredRegister", "lib/api/registry/Registrar", "lib/api/event/Event",
                "lib/api/old/Removed")));
        // another nested library that is not installed
        assertFalse(Forge1201Transformer.replacedByNative(List.of("other/lib/core/A", "other/lib/core/B")));
        assertFalse(Forge1201Transformer.replacedByNative(List.of()));
    }

    @Test
    void withoutNativeJarsNothingIsReplaced() {
        assertFalse(Forge1201Transformer.replacedByNative(List.of("lib/api/registry/DeferredRegister")));
    }
}
