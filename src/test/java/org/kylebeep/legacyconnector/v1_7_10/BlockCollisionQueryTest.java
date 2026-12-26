package org.kylebeep.legacyconnector.v1_7_10;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.InputStream;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.ClassVisitor;
import org.objectweb.asm.MethodVisitor;
import org.objectweb.asm.Opcodes;

/**
 * The entity-less block query ({@code func_147461_a}, 1.5.2's {@code getAllCollidingBoundingBoxes}) is a loop of its own in the original bytecode. Going
 * through {@code getCollidingBoundingBoxes} with a null entity hands that null to every coremod which replaces the method, and crashed the server on
 * the first item stuck in a block. Reads the classes without loading them, so no game is needed.
 */
class BlockCollisionQueryTest {
    private static final String WORLD = "legacyconnector/v1_7_10/net/minecraft/world/World";

    private static Set<String> calls(String owner, String method) throws Exception {
        Set<String> out = new HashSet<>();
        boolean[] found = {false};
        try (InputStream in = BlockCollisionQueryTest.class.getResourceAsStream("/" + owner + ".class")) {
            new ClassReader(in).accept(new ClassVisitor(Opcodes.ASM9) {
                @Override
                public MethodVisitor visitMethod(int access, String name, String desc, String signature, String[] exceptions) {
                    if (!name.equals(method)) return null;
                    found[0] = true;
                    return new MethodVisitor(Opcodes.ASM9) {
                        @Override
                        public void visitMethodInsn(int op, String on, String called, String d, boolean itf) {
                            out.add(called);
                        }
                    };
                }
            }, ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
        }
        assertTrue(found[0], owner + "." + method);
        return out;
    }

    @Test
    void theBlockQueryDoesNotGoThroughTheMethodCoremodsReplace() throws Exception {
        assertFalse(calls(WORLD, "func_147461_a").contains("getCollidingBoundingBoxes"));
        assertFalse(calls(WORLD, "mcc$blockCollisions").contains("getCollidingBoundingBoxes"));
    }

    @Test
    void theOlderNameAsksTheSameQuery() throws Exception {
        Set<String> calls = calls("legacyconnector/v1_6_4/forward/Forward152", "getAllCollidingBoundingBoxes");
        assertTrue(calls.contains("func_147461_a"), calls.toString());
        assertFalse(calls.contains("getCollidingBoundingBoxes"), calls.toString());
    }
}
