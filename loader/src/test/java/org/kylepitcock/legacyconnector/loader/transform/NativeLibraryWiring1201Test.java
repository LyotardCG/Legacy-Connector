package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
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
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TypeInsnNode;

/**
 * A 1.20.1 add-on of a library whose 1.20.1 build is left out for the native 1.21.1 build is wired to that build: a class the native build moved to another
 * package of the same library is found by its name, a class it no longer has at all and a method its class no longer declares get soft-link stand-ins.
 */
class NativeLibraryWiring1201Test implements Opcodes {
    private static final String LIB = "com/example/libmod/";

    @AfterEach
    void reset() {
        NativeClasses1201.setJars(List.of());
    }

    /** A native jar with the library's 1.21.1 classes: the perk holder moved to common/items/data, two Holder classes in different packages. */
    private static Path nativeJar(Path dir) throws IOException {
        Path jar = dir.resolve("native-libmod.jar");
        try (OutputStream o = Files.newOutputStream(jar); ZipOutputStream z = new ZipOutputStream(o)) {
            for (String name : List.of(LIB + "common/items/data/ArmorPerkHolder", LIB + "api/Present", LIB + "a/Holder", LIB + "b/Holder",
                    LIB + "entity/Summon", LIB + "entity/Wolf", LIB + "entity/Vex", LIB + "api/NodeIface")) {
                ClassWriter cw = new ClassWriter(0);
                cw.visit(V17, name.endsWith("Iface") ? ACC_PUBLIC | ACC_INTERFACE | ACC_ABSTRACT : ACC_PUBLIC, name, null, name.endsWith("Wolf") || name.endsWith("Vex") ? LIB + "entity/Summon" : "java/lang/Object", null);
                MethodVisitor mv = cw.visitMethod(ACC_PUBLIC, "<init>", "()V", null, null);
                mv.visitEnd();
                mv = cw.visitMethod(ACC_PUBLIC, "kept", "()V", null, null);
                mv.visitEnd();
                cw.visitEnd();
                z.putNextEntry(new ZipEntry(name + ".class"));
                z.write(cw.toByteArray());
                z.closeEntry();
            }
        }
        return jar;
    }

    @Test
    void aMovedClassIsFoundByItsNameInTheSameLibrary(@TempDir Path dir) throws IOException {
        NativeClasses1201.setJars(List.of(nativeJar(dir)));
        assertEquals(LIB + "common/items/data/ArmorPerkHolder", NativeClasses1201.moved(LIB + "api/perk/ArmorPerkHolder"));
        assertNull(NativeClasses1201.moved(LIB + "api/Present"), "a class the native build has is not moved");
        assertNull(NativeClasses1201.moved(LIB + "old/Holder"), "two native classes of that name: no guess");
        assertNull(NativeClasses1201.moved(LIB + "api/Gone"), "a class the native build has under no name");
        assertNull(NativeClasses1201.moved("com/example/othermod/ArmorPerkHolder"), "another library's package is not searched");
    }

    private static ClassNode addon() {
        ClassNode n = new ClassNode();
        n.version = V17;
        n.access = ACC_PUBLIC;
        n.name = "addon/Thing";
        n.superName = "java/lang/Object";
        n.interfaces.add(LIB + "api/Gone");
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "run", "()V", null, null);
        m.instructions.add(new TypeInsnNode(NEW, LIB + "api/Present"));
        m.instructions.add(new InsnNode(DUP));
        m.instructions.add(new MethodInsnNode(INVOKESPECIAL, LIB + "api/Present", "<init>", "()V"));
        m.instructions.add(new InsnNode(DUP));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, LIB + "api/Present", "kept", "()V"));
        m.instructions.add(new MethodInsnNode(INVOKEVIRTUAL, LIB + "api/Present", "removed", "()V"));
        m.instructions.add(new InsnNode(RETURN));
        m.maxStack = 3;
        n.methods.add(m);
        return n;
    }

    @Test
    void whatTheNativeBuildLacksIsStoodInFor(@TempDir Path dir) throws IOException {
        NativeClasses1201.setJars(List.of(nativeJar(dir)));
        ClassNode c = addon();
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        SoftLink1201 s = new SoftLink1201(List.of(c), h);
        assertTrue(s.apply(c) > 0);
        assertTrue(c.interfaces.isEmpty(), "an interface the native build lacks is removed");
        assertTrue(s.stats.missingClasses.contains(LIB + "api/Gone"));
        assertEquals(java.util.Set.of(LIB + "api/Present.removed()V"), s.stats.missingMethods, "only the method the native class does not declare");
        boolean keptCall = false, removedCall = false;
        for (AbstractInsnNode in : c.methods.get(0).instructions) {
            if (in instanceof MethodInsnNode mi && mi.owner.equals(LIB + "api/Present")) {
                keptCall |= mi.name.equals("kept");
                removedCall |= mi.name.equals("removed");
            }
        }
        assertTrue(keptCall);
        assertFalse(removedCall);
    }

    @Test
    void withoutANativeBuildNothingIsJudged() {
        ClassNode c = addon();
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        SoftLink1201 s = new SoftLink1201(List.of(c), h);
        assertEquals(0, s.apply(c));
        assertEquals(List.of(LIB + "api/Gone"), c.interfaces);
    }

    @Test
    void twoModClassesAboveNativeOnesMergeToTheirNativeBase(@TempDir Path dir) throws IOException {
        NativeClasses1201.setJars(List.of(nativeJar(dir)));
        ClassNode a = new ClassNode(), b = new ClassNode();
        a.version = b.version = V17;
        a.name = "addon/Direwolf";
        a.superName = LIB + "entity/Wolf";
        b.name = "addon/Vhex";
        b.superName = LIB + "entity/Vex";
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(a);
        h.add(b);
        assertEquals(LIB + "entity/Summon", h.commonSuperClass(a.name, b.name, () -> "java/lang/Object"));
    }

    @Test
    void memberTypesNamingAMissingClassAreWrittenAsObject(@TempDir Path dir) throws Exception {
        NativeClasses1201.setJars(List.of(nativeJar(dir)));
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC;
        c.name = "addon/Events";
        c.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "on", "(L" + LIB + "api/Gone;L" + LIB + "api/Present;)V", null, null);
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 2;
        c.methods.add(m);
        c.fields.add(new org.objectweb.asm.tree.FieldNode(ACC_PUBLIC | ACC_STATIC, "gone", "L" + LIB + "api/Gone;", null, null));
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        SoftLink1201 s = new SoftLink1201(List.of(c), h);
        s.apply(c);
        ClassWriter w = new ClassWriter(0);
        c.accept(s.writeView(c, w));
        ClassNode out = new ClassNode();
        new org.objectweb.asm.ClassReader(w.toByteArray()).accept(out, 0);
        assertEquals("(Ljava/lang/Object;L" + LIB + "api/Present;)V", out.methods.get(0).desc, "only the missing class is retyped");
        assertEquals("Ljava/lang/Object;", out.fields.get(0).desc);
        assertTrue(s.retyped.contains("addon/Events"));
    }

    @Test
    void retypingIsSkippedWhenTwoMembersWouldCollide(@TempDir Path dir) throws Exception {
        NativeClasses1201.setJars(List.of(nativeJar(dir)));
        ClassNode c = new ClassNode();
        c.version = V17;
        c.access = ACC_PUBLIC;
        c.name = "addon/Overloads";
        c.superName = "java/lang/Object";
        for (String t : List.of("api/Gone", "api/AlsoGone")) {
            MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "on", "(L" + LIB + t + ";)V", null, null);
            m.instructions.add(new InsnNode(RETURN));
            m.maxLocals = 1;
            c.methods.add(m);
        }
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(c);
        SoftLink1201 s = new SoftLink1201(List.of(c), h);
        ClassWriter w = new ClassWriter(0);
        c.accept(s.writeView(c, w));
        ClassNode out = new ClassNode();
        new org.objectweb.asm.ClassReader(w.toByteArray()).accept(out, 0);
        assertEquals("(L" + LIB + "api/Gone;)V", out.methods.get(0).desc);
        assertTrue(s.retyped.isEmpty());
    }

    @Test
    void aClassAddedToTheJarLaterIsNeverWrittenAsObject(@TempDir Path dir) throws Exception {
        NativeClasses1201.setJars(List.of(nativeJar(dir)));
        ClassNode main = new ClassNode();
        main.version = V17;
        main.access = ACC_PUBLIC;
        main.name = LIB + "addon/Main";
        main.superName = "java/lang/Object";
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(main);
        SoftLink1201 s = new SoftLink1201(List.of(main), h);
        // the generated entry class, in a package of the native library (its first three segments), added after the soft link was made
        ClassNode entry = new ClassNode();
        entry.version = V17;
        entry.access = ACC_PUBLIC;
        entry.name = LIB + "addon/Main_LcModEntry";
        entry.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "make", "()L" + LIB + "addon/Main_LcModEntry;", null, null);
        m.instructions.add(new InsnNode(ACONST_NULL));
        m.instructions.add(new InsnNode(ARETURN));
        m.maxStack = 1;
        entry.methods.add(m);
        s.track(List.of(main, entry));
        s.apply(entry);
        ClassWriter w = new ClassWriter(0);
        entry.accept(s.writeView(entry, w));
        ClassNode out = new ClassNode();
        new org.objectweb.asm.ClassReader(w.toByteArray()).accept(out, 0);
        assertEquals(LIB + "addon/Main_LcModEntry", out.name);
        assertEquals("()L" + LIB + "addon/Main_LcModEntry;", out.methods.get(0).desc);
    }

    @Test
    void aModClassExtendingANativeInterfaceCountsAsMissing(@TempDir Path dir) throws Exception {
        NativeClasses1201.setJars(List.of(nativeJar(dir)));
        ClassNode node = new ClassNode();
        node.version = V17;
        node.access = ACC_PUBLIC;
        node.name = "addon/CraftingNode";
        node.superName = LIB + "api/NodeIface"; // a class in 1.20.1, an interface in the native build
        ClassNode events = new ClassNode();
        events.version = V17;
        events.access = ACC_PUBLIC;
        events.name = "addon/Events";
        events.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "on", "(Laddon/CraftingNode;)V", null, null);
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 1;
        events.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(node);
        h.add(events);
        SoftLink1201 s = new SoftLink1201(List.of(node, events), h);
        s.apply(events);
        ClassWriter w = new ClassWriter(0);
        events.accept(s.writeView(events, w));
        ClassNode out = new ClassNode();
        new org.objectweb.asm.ClassReader(w.toByteArray()).accept(out, 0);
        assertEquals("(Ljava/lang/Object;)V", out.methods.get(0).desc, "the class that cannot load is not named where reflection would load it");
        ClassWriter w2 = new ClassWriter(0);
        node.accept(s.writeView(node, w2));
        ClassNode self = new ClassNode();
        new org.objectweb.asm.ClassReader(w2.toByteArray()).accept(self, 0);
        assertEquals("addon/CraftingNode", self.name, "the class itself keeps its name");
    }

    @Test
    void theOldUseSaysClassOrInterface() {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(V17, ACC_PUBLIC, "addon/Node", null, LIB + "api/NetworkNode", new String[] {LIB + "api/IGrid"});
        MethodVisitor mv = cw.visitMethod(ACC_PUBLIC | ACC_STATIC, "run", "()V", null, null);
        mv.visitTypeInsn(NEW, LIB + "api/Made");
        mv.visitMethodInsn(INVOKEINTERFACE, LIB + "api/INetwork", "tick", "()V", true);
        mv.visitMethodInsn(INVOKEVIRTUAL, LIB + "api/Thing", "tick", "()V", false);
        mv.visitInsn(RETURN);
        mv.visitMaxs(1, 0);
        mv.visitEnd();
        cw.visitEnd();
        java.util.Map<String, Boolean> uses = new java.util.HashMap<>();
        Forge1201Transformer.collectUses(cw.toByteArray(), uses);
        assertEquals(Boolean.FALSE, uses.get(LIB + "api/NetworkNode"), "extends: a class");
        assertEquals(Boolean.TRUE, uses.get(LIB + "api/IGrid"), "implements: an interface");
        assertEquals(Boolean.FALSE, uses.get(LIB + "api/Made"));
        assertEquals(Boolean.TRUE, uses.get(LIB + "api/INetwork"));
        assertEquals(Boolean.FALSE, uses.get(LIB + "api/Thing"));
    }

    @Test
    void aCollidingClassKeepsItsTypesAndTheOthersAreStillRetyped(@TempDir Path dir) throws Exception {
        NativeClasses1201.setJars(List.of(nativeJar(dir)));
        ClassNode over = new ClassNode();
        over.version = V17;
        over.access = ACC_PUBLIC;
        over.name = "addon/Overloads";
        over.superName = "java/lang/Object";
        for (String t : List.of("api/Gone", "api/AlsoGone")) {
            MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "on", "(L" + LIB + t + ";)V", null, null);
            m.instructions.add(new InsnNode(RETURN));
            m.maxLocals = 1;
            over.methods.add(m);
        }
        ClassNode events = new ClassNode();
        events.version = V17;
        events.access = ACC_PUBLIC;
        events.name = "addon/Events";
        events.superName = "java/lang/Object";
        MethodNode m = new MethodNode(ACC_PUBLIC | ACC_STATIC, "handle", "(L" + LIB + "api/Gone;)V", null, null);
        m.instructions.add(new org.objectweb.asm.tree.VarInsnNode(ALOAD, 0));
        m.instructions.add(new MethodInsnNode(INVOKESTATIC, "addon/Overloads", "on", "(L" + LIB + "api/Gone;)V"));
        m.instructions.add(new InsnNode(RETURN));
        m.maxLocals = 1;
        m.maxStack = 1;
        events.methods.add(m);
        Mc1201Hierarchy h = new Mc1201Hierarchy();
        h.add(over);
        h.add(events);
        SoftLink1201 s = new SoftLink1201(List.of(over, events), h);
        ClassWriter w = new ClassWriter(0);
        events.accept(s.writeView(events, w));
        ClassNode out = new ClassNode();
        new org.objectweb.asm.ClassReader(w.toByteArray()).accept(out, 0);
        assertEquals("(Ljava/lang/Object;)V", out.methods.get(0).desc, "the subscriber class is retyped");
        MethodInsnNode call = null;
        for (AbstractInsnNode in : out.methods.get(0).instructions) if (in instanceof MethodInsnNode mi) call = mi;
        assertEquals("(L" + LIB + "api/Gone;)V", call.desc, "the call into the colliding class keeps its types");
    }
}
