package org.kylebeep.legacyconnector.loader.transform;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;
import org.objectweb.asm.Label;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;

/** Which {@code VertexBuffer.drawWithShader} calls get the camera's rotation: those whose matrix is a pose's own, whatever way it came there. */
class PoseDraw1201PassTest {
    private static final String BUFFER = PoseDraw1201Pass.BUFFER, STACK = "com/mojang/blaze3d/vertex/PoseStack", POSE = STACK + "$Pose", M4 = "Lorg/joml/Matrix4f;";
    /** draw(buffer 0, stack 1, projection 2, shader 3, own matrix 4, flag 5) */
    private static final String DESC = "(L" + BUFFER + ";L" + STACK + ";" + M4 + "Lnet/minecraft/client/renderer/ShaderInstance;" + M4 + "Z)V";

    private interface Matrix {
        void push(MethodNode m);
    }

    private static void pose(MethodNode m) {
        m.visitVarInsn(Opcodes.ALOAD, 1);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, STACK, "last", "()L" + POSE + ";", false);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, POSE, "pose", "()" + M4, false);
    }

    /** How many of the draw calls go to the helper; {@code before} runs with an empty stack. */
    private static int redirected(Matrix before, Matrix matrix) {
        ClassNode node = new ClassNode();
        node.visit(Opcodes.V17, Opcodes.ACC_PUBLIC, "mod/Draws", null, "java/lang/Object", null);
        MethodNode m = new MethodNode(Opcodes.ACC_STATIC, "draw", DESC, null, null);
        before.push(m);
        m.visitVarInsn(Opcodes.ALOAD, 0);
        matrix.push(m);
        m.visitVarInsn(Opcodes.ALOAD, 2);
        m.visitVarInsn(Opcodes.ALOAD, 3);
        m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, BUFFER, "drawWithShader", PoseDraw1201Pass.DRAW_DESC, false);
        m.visitInsn(Opcodes.RETURN);
        m.visitMaxs(6, 8);
        node.methods.add(m);
        int n = PoseDraw1201Pass.apply(node), helpers = 0, plain = 0;
        for (AbstractInsnNode in : m.instructions) {
            if (PoseDraw1201Pass.isDraw(in)) plain++;
            if (in instanceof MethodInsnNode c && c.owner.equals(PoseDraw1201Pass.HELPER)) helpers++;
        }
        assertEquals(n, helpers);
        assertEquals(1, helpers + plain);
        return n;
    }

    @Test
    void aPosesOwnMatrixGetsTheRotation() {
        assertEquals(1, redirected(m -> { }, PoseDraw1201PassTest::pose));
        assertEquals(1, redirected(m -> {
            pose(m);
            m.visitVarInsn(Opcodes.ASTORE, 6);
        }, m -> m.visitVarInsn(Opcodes.ALOAD, 6)));
    }

    @Test
    void aMatrixTheModMadeStays() {
        assertEquals(0, redirected(PoseDraw1201PassTest::pose1, m -> m.visitVarInsn(Opcodes.ALOAD, 4)), "a parameter");
        assertEquals(0, redirected(m -> { }, m -> {
            m.visitMethodInsn(Opcodes.INVOKESTATIC, "com/mojang/blaze3d/systems/RenderSystem", "getModelViewMatrix", "()" + M4, false);
            pose(m);
            m.visitMethodInsn(Opcodes.INVOKEVIRTUAL, "org/joml/Matrix4f", "mul", "(Lorg/joml/Matrix4fc;)" + M4, false);
        }), "RenderSystem's times the pose");
    }

    /** One of two ways gives another matrix: the call is left alone. */
    @Test
    void bothWaysMustGiveThePose() {
        for (boolean other : new boolean[] {false, true}) {
            assertEquals(other ? 0 : 1, redirected(m -> {
                Label otherwise = new Label(), end = new Label();
                m.visitVarInsn(Opcodes.ILOAD, 5);
                m.visitJumpInsn(Opcodes.IFEQ, otherwise);
                pose(m);
                m.visitVarInsn(Opcodes.ASTORE, 6);
                m.visitJumpInsn(Opcodes.GOTO, end);
                m.visitLabel(otherwise);
                if (other) m.visitVarInsn(Opcodes.ALOAD, 4);
                else pose(m);
                m.visitVarInsn(Opcodes.ASTORE, 6);
                m.visitLabel(end);
            }, m -> m.visitVarInsn(Opcodes.ALOAD, 6)));
        }
    }

    private static void pose1(MethodNode m) {
        pose(m);
        m.visitInsn(Opcodes.POP);
    }
}
