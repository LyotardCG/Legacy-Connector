package org.kylepitcock.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.LinkedHashMap;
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
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.BasicVerifier;

class ShapeGuard1201Test {
    private static final String STATE = "Lnet/minecraft/world/level/block/state/BlockState;";
    private static final String GETTER = "Lnet/minecraft/world/level/BlockGetter;";
    private static final String POS = "Lnet/minecraft/core/BlockPos;";
    private static final String SHAPE = "Lnet/minecraft/world/phys/shapes/VoxelShape;";
    private static final String OCCLUSION = "(" + STATE + GETTER + POS + ")" + SHAPE;
    private static final String WITH_CONTEXT = "(" + STATE + GETTER + POS + "Lnet/minecraft/world/phys/shapes/CollisionContext;)" + SHAPE;

    /** A block with an occlusion shape that reads a field (the mod's body), a getShape, and an unrelated method of the same descriptor. */
    private static byte[] block() {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = "mod/MimicBlock";
        n.superName = "net/minecraft/world/level/block/Block";
        n.methods.add(returnsNull("getOcclusionShape", OCCLUSION));
        n.methods.add(returnsNull("getShape", WITH_CONTEXT));
        n.methods.add(returnsNull("shapeOf", OCCLUSION));
        ClassWriter w = new ClassWriter(0);
        n.accept(w);
        return w.toByteArray();
    }

    private static MethodNode returnsNull(String name, String desc) {
        MethodNode m = new MethodNode(Opcodes.ACC_PUBLIC, name, desc, null, null);
        m.visitInsn(Opcodes.ACONST_NULL);
        m.visitInsn(Opcodes.ARETURN);
        m.visitMaxs(1, name.equals("getShape") ? 5 : 4);
        return m;
    }

    private static MethodNode method(ClassNode n, String name, String desc) {
        for (MethodNode m : n.methods) if (m.name.equals(name) && m.desc.equals(desc)) return m;
        return null;
    }

    @Test
    void shapeMethodsBecomeGuardedCallsOfTheirOwnBody() throws Exception {
        Map<String, byte[]> classes = new LinkedHashMap<>(Map.of("mod/MimicBlock.class", block()));
        List<String> changed = ShapeGuard1201.apply(classes);
        assertEquals(List.of("mod/MimicBlock"), changed);

        ClassNode out = new ClassNode();
        new ClassReader(classes.get("mod/MimicBlock.class")).accept(out, 0);
        for (String[] m : new String[][] {{"getOcclusionShape", OCCLUSION}, {"getShape", WITH_CONTEXT}}) {
            MethodNode wrapper = method(out, m[0], m[1]);
            MethodNode body = method(out, ShapeGuard1201.BODY_PREFIX + m[0], m[1]);
            assertNotNull(body, "the mod's body is kept under a private name: " + m[0]);
            assertTrue((body.access & Opcodes.ACC_PRIVATE) != 0);
            assertEquals(1, wrapper.tryCatchBlocks.size());
            assertEquals("java/lang/RuntimeException", wrapper.tryCatchBlocks.get(0).type, "only runtime exceptions: errors are never caught");
            boolean callsBody = false, callsHelper = false;
            for (AbstractInsnNode in : wrapper.instructions) {
                if (in instanceof MethodInsnNode call) {
                    callsBody |= call.name.equals(body.name) && call.owner.equals("mod/MimicBlock");
                    callsHelper |= call.owner.equals(ShapeGuard1201.HELPER) && call.desc.equals(ShapeGuard1201.HELPER_DESC);
                }
            }
            assertTrue(callsBody && callsHelper, m[0]);
            // the wrapper is valid bytecode (stack, locals, the handler's frame)
            new Analyzer<>(new BasicVerifier()).analyze(out.name, wrapper);
        }
        assertNull(method(out, ShapeGuard1201.BODY_PREFIX + "shapeOf", OCCLUSION), "a method that is not one of the block's shape methods stays as it is");
    }

    @Test
    void aClassWithoutShapeMethodsIsLeftAlone() {
        ClassNode n = new ClassNode();
        n.version = Opcodes.V17;
        n.access = Opcodes.ACC_PUBLIC;
        n.name = "mod/Plain";
        n.superName = "java/lang/Object";
        n.methods.add(returnsNull("shapeOf", OCCLUSION));
        ClassWriter w = new ClassWriter(0);
        n.accept(w);
        byte[] original = w.toByteArray();
        Map<String, byte[]> classes = new LinkedHashMap<>(Map.of("mod/Plain.class", original));
        assertTrue(ShapeGuard1201.apply(classes).isEmpty());
        assertSame(original, classes.get("mod/Plain.class"));
    }
}
