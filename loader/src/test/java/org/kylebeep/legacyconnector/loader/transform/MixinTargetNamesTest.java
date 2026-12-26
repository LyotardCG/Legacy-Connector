package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

class MixinTargetNamesTest {
    private static final String MIXIN = "a/mixins/NumberAccess";
    private static final String REFMAP = "{\"mappings\":{\"" + MIXIN + "\":{\"net.minecraft.nbt.AbstractNumber\":\"net/minecraft/nbt/NBTPrimitive\","
            + "\"byteValue\":\"func_150290_f()B\"}}}";

    /** {@code @Mixin(targets = target) interface NumberAccess { @Invoker("byteValue") byte callByte(); }} */
    private static byte[] mixin(String target) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC | Opcodes.ACC_INTERFACE | Opcodes.ACC_ABSTRACT, MIXIN, null, "java/lang/Object", null);
        var a = w.visitAnnotation("Lorg/spongepowered/asm/mixin/Mixin;", false);
        var targets = a.visitArray("targets");
        targets.visit(null, target);
        targets.visitEnd();
        a.visitEnd();
        var m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_ABSTRACT, "callByte", "()B", null, null);
        var invoker = m.visitAnnotation("Lorg/spongepowered/asm/mixin/gen/Invoker;", true);
        invoker.visit("value", "byteValue");
        invoker.visitEnd();
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    /** {@code static byte of(Object o) { return ((NumberAccess) o).callByte(); }} */
    private static byte[] caller() {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_8, Opcodes.ACC_PUBLIC, "a/Caller", null, "java/lang/Object", null);
        var m = w.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "of", "(Ljava/lang/Object;)B", null, null);
        m.visitCode();
        m.visitVarInsn(Opcodes.ALOAD, 0);
        m.visitTypeInsn(Opcodes.CHECKCAST, MIXIN);
        m.visitMethodInsn(Opcodes.INVOKEINTERFACE, MIXIN, "callByte", "()B", true);
        m.visitInsn(Opcodes.IRETURN);
        m.visitMaxs(1, 1);
        m.visitEnd();
        w.visitEnd();
        return w.toByteArray();
    }

    private static ClassNode read(byte[] b) {
        ClassNode n = new ClassNode();
        new ClassReader(b).accept(n, 0);
        return n;
    }

    private static Object target(byte[] mixin) {
        return ((List<?>) read(mixin).invisibleAnnotations.get(0).values.get(1)).get(0);
    }

    @Test
    void aTargetNamedAsTextGetsTheRefmapsName() {
        Map<String, byte[]> classes = new HashMap<>(Map.of(MIXIN, mixin("net.minecraft.nbt.AbstractNumber"), "a/Caller", caller()));
        Map<String, byte[]> resources = Map.of("a-refmap.json", REFMAP.getBytes(StandardCharsets.UTF_8));
        assertEquals(1, MixinTargetNames.apply(classes, resources).size());
        assertEquals("net.minecraft.nbt.NBTPrimitive", target(classes.get(MIXIN)));

        // the mod's calls through the interface then reach the class's own method
        AccessorCalls.rewrite(classes, resources);
        MethodInsnNode call = null;
        for (MethodNode m : read(classes.get("a/Caller")).methods) {
            for (AbstractInsnNode i : m.instructions) if (i instanceof MethodInsnNode c && c.getOpcode() == Opcodes.INVOKEVIRTUAL) call = c;
        }
        assertNotNull(call);
        assertEquals("net/minecraft/nbt/NBTPrimitive.func_150290_f()B", call.owner + "." + call.name + call.desc);
    }

    @Test
    void aTargetTheRefmapDoesNotNameStays() {
        byte[] mixin = mixin("net.minecraft.nbt.NBTPrimitive");
        Map<String, byte[]> classes = new HashMap<>(Map.of(MIXIN, mixin));
        assertTrue(MixinTargetNames.apply(classes, Map.of("a-refmap.json", REFMAP.getBytes(StandardCharsets.UTF_8))).isEmpty());
        assertSame(mixin, classes.get(MIXIN));
        assertTrue(MixinTargetNames.apply(classes, Map.of()).isEmpty());
    }
}
