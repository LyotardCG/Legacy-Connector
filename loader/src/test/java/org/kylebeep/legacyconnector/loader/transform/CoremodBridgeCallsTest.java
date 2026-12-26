package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;

/** A shim class served to a coremod loses its calls into the running game, and still verifies when it makes an object of the runtime's. */
class CoremodBridgeCallsTest {
    private static final String SHIM = "legacyconnector/v1_7_10/", BRIDGE = "org/kylebeep/legacyconnector/v1_7_10/bridge/Reads", BLOCK = "L" + SHIM + "net/minecraft/block/Block;";

    @Test
    void constructorCallsStayAndTheClassVerifies() throws Exception {
        ClassNode node = new ClassNode();
        node.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "served/World", null, "java/lang/Object", null);
        var m = node.visitMethod(Opcodes.ACC_PUBLIC | Opcodes.ACC_STATIC, "read", "()I", null, null);
        m.visitCode();
        m.visitTypeInsn(Opcodes.NEW, BRIDGE);
        m.visitInsn(Opcodes.DUP);
        m.visitInsn(Opcodes.ACONST_NULL);
        m.visitMethodInsn(Opcodes.INVOKESPECIAL, BRIDGE, "<init>", "(" + BLOCK + ")V", false);
        m.visitMethodInsn(Opcodes.INVOKESTATIC, "java/util/Objects", "hashCode", "(Ljava/lang/Object;)I", false);
        m.visitInsn(Opcodes.POP);
        m.visitInsn(Opcodes.ACONST_NULL);
        m.visitMethodInsn(Opcodes.INVOKESTATIC, BRIDGE, "idOf", "(" + BLOCK + ")I", false);
        m.visitInsn(Opcodes.IRETURN);
        m.visitMaxs(3, 0);
        m.visitEnd();

        LegacyCoreModTransformers.ShimLoader.neutralizeBridgeCalls(node, List.of(SHIM));

        List<String> bridge = new ArrayList<>();
        for (var insn : node.methods.get(0).instructions) if (insn instanceof MethodInsnNode call && call.owner.equals(BRIDGE)) bridge.add(call.name);
        assertEquals(List.of("<init>"), bridge);
        ClassWriter out = new ClassWriter(ClassWriter.COMPUTE_MAXS);
        node.accept(out);
        byte[] bytes = out.toByteArray();
        var loader = new ClassLoader(getClass().getClassLoader()) {
            Class<?> served() {
                return defineClass("served.World", bytes, 0, bytes.length);
            }
        };
        Class.forName(loader.served().getName(), true, loader); // links: a VerifyError when the object was left uninitialised
    }
}
