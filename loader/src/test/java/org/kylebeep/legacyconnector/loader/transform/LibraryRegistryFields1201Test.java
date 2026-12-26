package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** A mod's read of a native library's registry constant takes the type the installed jar declares, with the holder put back behind it. */
class LibraryRegistryFields1201Test implements Opcodes {
    private static final String REG = "Lnet/neoforged/neoforge/registries/", HOLDER = REG + "DeferredHolder;";
    @TempDir
    Path dir;

    private static byte[] cls(String name, String superName, String... fields) {
        ClassWriter w = new ClassWriter(0);
        w.visit(V21, ACC_PUBLIC, name, null, superName, null);
        for (String f : fields) w.visitField(ACC_PUBLIC | ACC_STATIC | ACC_FINAL, f.substring(0, f.indexOf(':')), f.substring(f.indexOf(':') + 1), null, null).visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    @BeforeEach
    void library() throws IOException {
        Path jar = dir.resolve("lib.jar");
        try (ZipOutputStream z = new ZipOutputStream(Files.newOutputStream(jar))) {
            z.putNextEntry(new ZipEntry("lib/Base.class"));
            z.write(cls("lib/Base", "java/lang/Object", "INHERITED:Lnet/minecraft/core/Holder;"));
            z.putNextEntry(new ZipEntry("lib/Reg.class"));
            z.write(cls("lib/Reg", "lib/Base", "SAME:" + HOLDER, "ITEM:" + REG + "DeferredItem;", "SPELL:Ljava/util/function/Supplier;", "NUMBER:I"));
            z.closeEntry();
        }
        NativeClasses1201.setJars(List.of(jar));
    }

    @AfterEach
    void reset() {
        NativeClasses1201.setJars(List.of());
    }

    private static boolean read(MethodNode m, FieldInsnNode f, Mc1201Hierarchy h) {
        m.instructions.add(f);
        return LibraryRegistryFields1201.apply(m, f, h);
    }

    private static FieldInsnNode field(String name) {
        return new FieldInsnNode(GETSTATIC, "lib/Reg", name, HOLDER);
    }

    private static MethodNode method() {
        return new MethodNode(ACC_STATIC, "m", "()V", null, null);
    }

    @Test
    void aSupplierIsReadAsOneAndTurnedBackIntoTheHolder() {
        MethodNode m = method();
        FieldInsnNode f = field("SPELL");
        assertTrue(read(m, f, new Mc1201Hierarchy()));
        assertEquals("Ljava/util/function/Supplier;", f.desc);
        MethodInsnNode c = (MethodInsnNode) f.getNext();
        assertEquals("fromSupplier(Ljava/util/function/Supplier;)" + HOLDER, c.name + c.desc);
    }

    @Test
    void anInheritedHolderIsFoundInTheSuperClass() {
        MethodNode m = method();
        FieldInsnNode f = field("INHERITED");
        assertTrue(read(m, f, new Mc1201Hierarchy()));
        assertEquals("fromHolder", ((MethodInsnNode) f.getNext()).name);
    }

    @Test
    void aSubclassOfTheHolderNeedsNoConversion() {
        MethodNode m = method();
        FieldInsnNode f = field("ITEM");
        assertTrue(read(m, f, new Mc1201Hierarchy()));
        assertEquals(REG + "DeferredItem;", f.desc);
        assertNull(f.getNext());
    }

    @Test
    void whatTheLibraryKeptDroppedOrRetypedOtherwiseIsLeftAlone() {
        for (String name : List.of("SAME", "GONE", "NUMBER")) {
            FieldInsnNode f = field(name);
            assertFalse(read(method(), f, new Mc1201Hierarchy()), name);
            assertEquals(HOLDER, f.desc);
        }
    }

    @Test
    void aClassOfTheModItselfIsNoLibrary() {
        ClassNode own = new ClassNode();
        own.name = "lib/Reg";
        own.superName = "java/lang/Object";
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(own);
        assertFalse(read(method(), field("SPELL"), h));
    }
}
