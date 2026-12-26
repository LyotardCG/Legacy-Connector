package org.kylebeep.legacyconnector.loader.tools;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;

/** The gap survey reads a class several jars of the set ship as the checked jar's own copy, whatever the order of the jars. */
class Gap1201OwnCopyTest {
    private static Path jar(Path dir, String name, String cls, String... methods) throws IOException {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V17, Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, cls, null, "java/lang/Object", null);
        for (String m : methods) w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, m, "()V", null, null).visitEnd();
        w.visitEnd();
        Path p = dir.resolve(name);
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(p))) {
            z.putNextEntry(new ZipEntry(cls + ".class"));
            z.write(w.toByteArray());
            z.closeEntry();
        }
        return p;
    }

    @Test
    void aJarLinksAgainstItsOwnCopyOfASharedClass(@TempDir Path dir) throws IOException {
        Path old = jar(dir, "a-old.jar", "lib/json/Json", "read", "legacy");
        Path current = jar(dir, "b-new.jar", "lib/json/Json", "read", "write");
        Path none = jar(dir, "c-none.jar", "modc/ModC", "init");
        for (List<Path> set : List.of(List.of(old, current, none), List.of(none, current, old))) {
            assertTrue(Gap1201.linksInSet(set, current, "lib/json/Json", "write()V"));
            assertFalse(Gap1201.linksInSet(set, current, "lib/json/Json", "legacy()V"), "the older copy is not the jar's own");
            assertTrue(Gap1201.linksInSet(set, old, "lib/json/Json", "legacy()V"));
            assertTrue(Gap1201.linksInSet(set, none, "lib/json/Json", "read()V"), "a jar without a copy links against the set's");
        }
    }
}
