package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.loader.LegacyVersion;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassWriter;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.ClassNode;

/** 1.12.2's classes under the names of an older version, and back. */
class SourceCoremodViewTest {
    private static final String RENDER_ITEM = "net/minecraft/client/renderer/RenderItem";

    /** A class of 1.12.2 in SRG names: the glint method (a new id in 1.12) and one with a renamed class in its descriptor. */
    private static byte[] type(String name, String... methods) {
        ClassWriter w = new ClassWriter(0);
        w.visit(Opcodes.V1_6, Opcodes.ACC_PUBLIC, name, null, "java/lang/Object", null);
        for (int i = 0; i < methods.length; i += 2) {
            var mv = w.visitMethod(Opcodes.ACC_PUBLIC, methods[i], methods[i + 1], null, null);
            mv.visitCode();
            mv.visitVarInsn(Opcodes.ALOAD, 0);
            mv.visitInsn(Opcodes.ACONST_NULL);
            mv.visitMethodInsn(Opcodes.INVOKEVIRTUAL, name, methods[i], "(Lnet/minecraft/client/renderer/block/model/IBakedModel;)V", false);
            mv.visitInsn(Opcodes.RETURN);
            mv.visitMaxs(2, 8);
            mv.visitEnd();
        }
        w.visitEnd();
        return w.toByteArray();
    }

    private static ClassNode node(byte[] bytes) {
        ClassNode n = new ClassNode();
        new ClassReader(bytes).accept(n, 0);
        return n;
    }

    private static List<String> methods(byte[] bytes) {
        return node(bytes).methods.stream().map(m -> m.name + m.desc).toList();
    }

    private static final byte[] ITEM = type(RENDER_ITEM, "func_191966_a", "(Lnet/minecraft/client/renderer/block/model/IBakedModel;)V",
            "func_175038_a", "(Lnet/minecraft/client/renderer/BufferBuilder;IIIIIIII)V");

    @Test
    void aCoremodBySrgIdSeesTheOldIdAndClassNames() {
        var view = SourceCoremodView.of(LegacyVersion.V1_10_2, RENDER_ITEM, ITEM, false);
        assertEquals(List.of("func_180451_a(Lnet/minecraft/client/renderer/block/model/IBakedModel;)V", "func_175038_a(Lnet/minecraft/client/renderer/VertexBuffer;IIIIIIII)V"),
                methods(view.bytes));
        assertArrayEquals(ITEM, view.back(view.bytes));
    }

    @Test
    void eighteenHasItsOwnClassNames() {
        var view = SourceCoremodView.of(LegacyVersion.V1_8_9, RENDER_ITEM, ITEM, true);
        assertEquals("renderEffect(Lnet/minecraft/client/resources/model/IBakedModel;)V", methods(view.bytes).get(0));
        assertTrue(methods(view.bytes).get(1).endsWith("(Lnet/minecraft/client/renderer/WorldRenderer;IIIIIIII)V"), methods(view.bytes).get(1));
        assertArrayEquals(ITEM, view.back(view.bytes));
        assertEquals(List.of("net/minecraft/server/management/ServerConfigurationManager", "net/minecraft/server/management/PlayerList"),
                SourceCoremodView.of(LegacyVersion.V1_8_9, "net/minecraft/server/management/PlayerList", type("net/minecraft/server/management/PlayerList"), true).names);
    }

    @Test
    void onlyAdditionsCount() {
        assertTrue(SourceCoremodView.onlyAdds(ITEM, ITEM));
        assertFalse(SourceCoremodView.onlyAdds(ITEM, type(RENDER_ITEM, "func_191966_a", "(Lnet/minecraft/client/renderer/block/model/IBakedModel;)V")));
    }
}
