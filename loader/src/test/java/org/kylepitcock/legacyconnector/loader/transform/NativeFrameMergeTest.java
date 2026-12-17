package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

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
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/**
 * Frames recomputed for a translated class merge a native library's Minecraft subclass with the Minecraft class itself (a menu that adds either the library's
 * Slot subclass or a plain Slot): the merge is the Minecraft class, not Object, which the JVM rejected at the next call (VerifyError).
 */
class NativeFrameMergeTest {
    private static final String LIB_SLOT = "net/example/kuma/DisabledSlot";
    private static final String SLOT = "net/minecraft/world/inventory/Slot";

    @AfterEach
    void reset() {
        NativeClasses1201.setJars(List.of());
    }

    @Test
    void nativeLibrarySubclassMergesWithItsMinecraftParent(@TempDir Path dir) throws IOException {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, LIB_SLOT, null, SLOT, null);
        cw.visitEnd();
        Path jar = dir.resolve("native-kuma.jar");
        try (OutputStream o = Files.newOutputStream(jar); ZipOutputStream z = new ZipOutputStream(o)) {
            z.putNextEntry(new ZipEntry(LIB_SLOT + ".class"));
            z.write(cw.toByteArray());
            z.closeEntry();
        }
        NativeClasses1201.setJars(List.of(jar));

        Mc1201Hierarchy h = new Mc1201Hierarchy();
        assertEquals(SLOT, h.commonSuperClass(LIB_SLOT, SLOT, () -> "java/lang/Object"));
        assertEquals(SLOT, h.commonSuperClass(SLOT, LIB_SLOT, () -> "java/lang/Object"));
    }
}
