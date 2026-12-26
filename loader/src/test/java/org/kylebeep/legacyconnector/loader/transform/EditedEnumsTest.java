package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.LdcInsnNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** A jar mod's copy of a game enum with constants of its own ({@code ca} is EnumArmorMaterial in 1.1): the constants survive the copy. */
class EditedEnumsTest {
    private static final EditedEnums.Game GAME = new EditedEnums.Game() {
        @Override
        public boolean hasClass(String name) {
            return name.equals("ca");
        }

        @Override
        public boolean hasField(String owner, String name, String desc) {
            return owner.equals("ca") && name.equals("a");
        }
    };

    /** {@code enum ca { a("CLOTH", 5, {1, 3}), RED("RED", 17, {3, 6}) }} */
    private static byte[] edited(boolean branch) {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V1_5, Opcodes.ACC_PUBLIC | Opcodes.ACC_ENUM | Opcodes.ACC_SUPER, "ca", null, "java/lang/Enum", null);
        for (String f : new String[] {"a", "RED"}) w.visitField(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC | Opcodes.ACC_FINAL | Opcodes.ACC_ENUM, f, "Lca;", null, null).visitEnd();
        MethodVisitor m = w.visitMethod(Opcodes.ACC_STATIC, "<clinit>", "()V", null, null);
        m.visitCode();
        constant(m, "a", "CLOTH", 0, 5, 1, false);
        constant(m, "RED", "RED", 1, 17, 3, branch);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static void constant(MethodVisitor m, String field, String name, int ordinal, int factor, int first, boolean branch) {
        m.visitTypeInsn(Opcodes.NEW, "ca");
        m.visitInsn(Opcodes.DUP);
        m.visitLdcInsn(name);
        m.visitIntInsn(Opcodes.BIPUSH, ordinal);
        if (branch) {
            org.objectweb.asm.Label next = new org.objectweb.asm.Label();
            m.visitJumpInsn(Opcodes.GOTO, next);
            m.visitLabel(next);
        }
        m.visitIntInsn(Opcodes.BIPUSH, factor);
        m.visitInsn(Opcodes.ICONST_1);
        m.visitIntInsn(Opcodes.NEWARRAY, Opcodes.T_INT);
        m.visitInsn(Opcodes.DUP);
        m.visitInsn(Opcodes.ICONST_0);
        m.visitIntInsn(Opcodes.BIPUSH, first);
        m.visitInsn(Opcodes.IASTORE);
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, "ca", "<init>", "(Ljava/lang/String;II[I)V", false);
        m.visitFieldInsn(Opcodes.PUTSTATIC, "ca", field, "Lca;");
    }

    private static byte[] reader() {
        ClassWriter w = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        w.visit(Opcodes.V1_5, Opcodes.ACC_PUBLIC | Opcodes.ACC_SUPER, "mod_Test", null, "java/lang/Object", null);
        MethodVisitor m = w.visitMethod(Opcodes.ACC_STATIC, "read", "()V", null, null);
        m.visitCode();
        for (String f : new String[] {"a", "RED"}) {
            m.visitFieldInsn(Opcodes.GETSTATIC, "ca", f, "Lca;");
            m.visitInsn(Opcodes.POP);
        }
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static Map<String, byte[]> jar(boolean branch) {
        Map<String, byte[]> classes = new LinkedHashMap<>();
        classes.put("ca", edited(branch));
        classes.put("mod_Test", reader());
        return classes;
    }

    private static List<String> reads(byte[] bytes) {
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        List<String> out = new ArrayList<>();
        for (var m : node.methods) for (var i : m.instructions) if (i instanceof FieldInsnNode f && f.getOpcode() == Opcodes.GETSTATIC) out.add(f.owner + "." + f.name + " " + f.desc);
        return out;
    }

    @Test
    void readsOfAnAddedConstantGoToTheGeneratedClass() {
        Map<String, byte[]> classes = jar(false);
        List<String> notes = EditedEnums.apply(classes, GAME);
        assertEquals(1, notes.size(), notes.toString());
        assertTrue(notes.get(0).contains("RED") && !notes.get(0).contains("CLOTH"), notes.toString());
        assertEquals(List.of("ca.a Lca;", "EditedEnum_ca.RED Lca;"), reads(classes.get("mod_Test")));
        assertTrue(classes.containsKey("ca"), "the caller drops the copy");
    }

    @Test
    void theGeneratedClassGivesTheConstructorsArguments() throws Exception {
        Map<String, byte[]> classes = jar(false);
        EditedEnums.apply(classes, GAME);
        byte[] bytes = classes.get("EditedEnum_ca");
        assertNotNull(bytes);
        ClassNode node = new ClassNode();
        new ClassReader(bytes).accept(node, 0);
        assertEquals(1, node.fields.size());
        List<Object> texts = new ArrayList<>();
        List<String> calls = new ArrayList<>();
        for (var m : node.methods) {
            if (!m.name.equals("<clinit>")) continue;
            for (var i : m.instructions) {
                if (i instanceof LdcInsnNode l) texts.add(String.valueOf(l.cst));
                if (i instanceof MethodInsnNode c) calls.add(c.name + c.desc);
            }
        }
        assertEquals(List.of("Lca;", "RED"), texts);
        assertEquals(List.of("arguments0(I[I)[Ljava/lang/Object;", "add(Ljava/lang/Class;Ljava/lang/String;[Ljava/lang/Object;)Ljava/lang/Object;"), calls);
        // the packing method runs and boxes the numbers
        ClassNode packer = new ClassNode();
        packer.visit(Opcodes.V1_5, Opcodes.ACC_PUBLIC, "Packer", null, "java/lang/Object", null);
        for (var m : node.methods) {
            if (!m.name.equals("arguments0")) continue;
            m.access = Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC;
            packer.methods.add(m);
        }
        ClassWriter w = new ClassWriter(0);
        packer.accept(w);
        Class<?> c = new ClassLoader(getClass().getClassLoader()) {
            Class<?> define(byte[] b) {
                return defineClass("Packer", b, 0, b.length);
            }
        }.define(w.toByteArray());
        Object[] packed = (Object[]) c.getMethod("arguments0", int.class, int[].class).invoke(null, 17, new int[] {3, 6});
        assertEquals(17, packed[0]);
        assertEquals(6, ((int[]) packed[1])[1]);
    }

    @Test
    void anUneditedCopyAndCodeWithBranchesStayAsTheyWere() {
        Map<String, byte[]> classes = jar(true);
        List<String> notes = EditedEnums.apply(classes, GAME);
        assertEquals(1, notes.size());
        assertTrue(notes.get(0).contains("ca.RED"), notes.toString());
        assertEquals(List.of("ca.a Lca;", "ca.RED Lca;"), reads(classes.get("mod_Test")));
        assertFalse(classes.containsKey("EditedEnum_ca"));
    }
}
