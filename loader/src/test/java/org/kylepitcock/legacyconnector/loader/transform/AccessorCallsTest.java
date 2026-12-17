package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.AnnotationVisitor;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.FieldInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Calls of an accessor-only mixin interface on a vanilla class become direct accesses of that class; the interface is no longer named. */
class AccessorCallsTest {
    private static final String ACCESSOR = "mod/SlotAccessor";
    private static final String SLOT = "net/minecraft/inventory/Slot";

    @Test
    void accessorCallBecomesFieldRead() {
        Map<String, byte[]> classes = new HashMap<>();
        classes.put(ACCESSOR, accessor());
        classes.put("mod/User", user(false));
        List<String> notes = AccessorCalls.rewrite(classes, new HashMap<>());
        assertEquals(1, notes.size());
        byte[] out = classes.get("mod/User");
        assertFalse(new String(out, StandardCharsets.ISO_8859_1).contains(ACCESSOR), "the interface is still named");
        ClassNode node = new ClassNode();
        new ClassReader(out).accept(node, 0);
        boolean read = false;
        for (MethodNode m : node.methods) {
            for (var insn : m.instructions) {
                if (insn instanceof FieldInsnNode f && f.getOpcode() == Opcodes.GETFIELD && f.owner.equals(SLOT) && f.name.equals("xDisplayPosition")) read = true;
            }
        }
        assertTrue(read, "no direct read of the field");
    }

    @Test
    void overloadsForInterfaceAndTargetKeepTheJarAsWritten() {
        Map<String, byte[]> classes = new HashMap<>();
        classes.put(ACCESSOR, accessor());
        byte[] user = user(true);
        classes.put("mod/User", user);
        assertTrue(AccessorCalls.rewrite(classes, new HashMap<>()).isEmpty());
        assertArrayEquals(user, classes.get("mod/User"));
    }

    private static byte[] accessor() {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT, ACCESSOR, null, "java/lang/Object", null);
        AnnotationVisitor mixin = cw.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false);
        AnnotationVisitor targets = mixin.visitArray("value");
        targets.visit(null, Type.getObjectType(SLOT));
        targets.visitEnd();
        mixin.visitEnd();
        MethodVisitor m = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "getXDisplayPosition", "()I", null, null);
        AnnotationVisitor a = m.visitAnnotation("Lorg/spongepowered/asm/mixin/gen/Accessor;", false);
        a.visit("value", "xDisplayPosition");
        a.visitEnd();
        m.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    /** {@code static int x(Object o) { return ((SlotAccessor) o).getXDisplayPosition(); }}, with overloads of {@code m} for both types if asked. */
    private static byte[] user(boolean overloads) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "mod/User", null, "java/lang/Object", null);
        MethodVisitor m = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "x", "(Ljava/lang/Object;)I", null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitTypeInsn(Opcodes.CHECKCAST, ACCESSOR);
        m.visitMethodInsn(Opcodes.INVOKEINTERFACE, ACCESSOR, "getXDisplayPosition", "()I", true);
        m.visitInsn(Opcodes.IRETURN);
        m.visitMaxs(0, 0);
        m.visitEnd();
        if (overloads) {
            for (String type : new String[] {SLOT, ACCESSOR}) {
                MethodVisitor o = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "m", "(L" + type + ";)V", null, null);
                o.visitCode();
                o.visitInsn(Opcodes.RETURN);
                o.visitMaxs(0, 0);
                o.visitEnd();
            }
        }
        cw.visitEnd();
        return cw.toByteArray();
    }
}
