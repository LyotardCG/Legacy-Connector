package org.kylebeep.legacyconnector.loader.transform;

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
        return accessor(ACCESSOR, SLOT, null, "getXDisplayPosition", "xDisplayPosition");
    }

    private static byte[] accessor(String name, String target, String superInterface, String method, String field) {
        ClassWriter cw = mixinInterface(name, target, superInterface);
        MethodVisitor m = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, method, "()I", null, null);
        AnnotationVisitor a = m.visitAnnotation("Lorg/spongepowered/asm/mixin/gen/Accessor;", false);
        a.visit("value", field);
        a.visitEnd();
        m.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    /** An interface mixin with one method of its own: nothing an accessor call could be replaced by. */
    private static byte[] plainMixinInterface(String name, String target) {
        ClassWriter cw = mixinInterface(name, target, null);
        MethodVisitor m = cw.visitMethod(Opcodes.ACC_PUBLIC, "own", "()V", null, null);
        m.visitCode();
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(0, 1);
        m.visitEnd();
        cw.visitEnd();
        return cw.toByteArray();
    }

    private static ClassWriter mixinInterface(String name, String target, String superInterface) {
        ClassWriter cw = new ClassWriter(0);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT, name, null, "java/lang/Object", superInterface == null ? null : new String[] {superInterface});
        AnnotationVisitor mixin = cw.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false);
        AnnotationVisitor targets = mixin.visitArray("value");
        targets.visit(null, Type.getObjectType(target));
        targets.visitEnd();
        mixin.visitEnd();
        return cw;
    }

    /** {@code static int x(Object o) { return ((owner) o).method(); }}. */
    private static byte[] caller(String owner, String method) {
        ClassWriter cw = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        cw.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "mod/User", null, "java/lang/Object", null);
        MethodVisitor m = cw.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "x", "(Ljava/lang/Object;)I", null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitTypeInsn(Opcodes.CHECKCAST, owner);
        m.visitMethodInsn(Opcodes.INVOKEINTERFACE, owner, method, "()I", true);
        m.visitInsn(Opcodes.IRETURN);
        m.visitMaxs(0, 0);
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

    /** A call of an inherited accessor names the interface it is made through; the field is the one of the declaring interface's target. */
    @Test
    void anInheritedAccessorReadsTheTargetOfTheInterfaceThatDeclaresIt() {
        String living = "net/minecraft/entity/EntityLivingBase", player = "net/minecraft/entity/player/EntityPlayer";
        Map<String, byte[]> classes = new HashMap<>();
        classes.put("mod/LivingAccessor", accessor("mod/LivingAccessor", living, null, "getUseCount", "useCount"));
        classes.put("mod/PlayerAccessor", accessor("mod/PlayerAccessor", player, "mod/LivingAccessor", "getSleep", "sleep"));
        classes.put("mod/User", caller("mod/PlayerAccessor", "getUseCount"));
        assertEquals(1, AccessorCalls.rewrite(classes, new HashMap<>()).size());
        ClassNode node = new ClassNode();
        new ClassReader(classes.get("mod/User")).accept(node, 0);
        boolean read = false;
        for (MethodNode m : node.methods) for (var insn : m.instructions) {
            if (insn instanceof FieldInsnNode f && f.getOpcode() == Opcodes.GETFIELD && f.owner.equals(living) && f.name.equals("useCount")) read = true;
            if (insn instanceof org.objectweb.asm.tree.MethodInsnNode c) assertFalse(c.name.equals("getUseCount"), "still a method call on " + c.owner);
        }
        assertTrue(read, "no direct read of the inherited field");
    }

    @Test
    void anAccessorAboveAnInterfaceLeftToMixinStaysToo() {
        Map<String, byte[]> classes = new HashMap<>();
        classes.put("mod/LivingAccessor", plainMixinInterface("mod/LivingAccessor", "net/minecraft/entity/EntityLivingBase")); // one default method: no plan
        classes.put("mod/PlayerAccessor", accessor("mod/PlayerAccessor", "net/minecraft/entity/player/EntityPlayer", "mod/LivingAccessor", "getSleep", "sleep"));
        byte[] user = caller("mod/PlayerAccessor", "getSleep");
        classes.put("mod/User", user);
        assertTrue(AccessorCalls.rewrite(classes, new HashMap<>()).isEmpty());
        assertArrayEquals(user, classes.get("mod/User"));
    }
}
