package org.kylebeep.legacyconnector.loader.transform;

import java.util.HashSet;
import java.util.Set;
import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.VarInsnNode;
import org.objectweb.asm.tree.analysis.Analyzer;
import org.objectweb.asm.tree.analysis.AnalyzerException;
import org.objectweb.asm.tree.analysis.Frame;
import org.objectweb.asm.tree.analysis.SourceInterpreter;
import org.objectweb.asm.tree.analysis.SourceValue;

/**
 * {@code vertexBuffer.drawWithShader(pose.last().pose(), projection, shader)}: up to 1.20.4 the pose of the level was the whole model view this call takes; 1.21.1
 * keeps the camera's rotation in RenderSystem's model view from the entities to the weather, and the call does not ask for it. Such calls go to
 * {@code LevelPose1201.drawWithShader}, which multiplies it in there. Only calls whose matrix is a pose's own on every path (given directly or through a local
 * variable that holds nothing else): a matrix the mod made itself, RenderSystem's or a parameter may have the rotation already. Names are the host's.
 */
final class PoseDraw1201Pass {
    static final String BUFFER = "com/mojang/blaze3d/vertex/VertexBuffer";
    static final String DRAW_DESC = "(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/client/renderer/ShaderInstance;)V";
    static final String HELPER = "org/kylebeep/legacyconnector/v1_20_1/migrate/LevelPose1201";
    static final String HELPER_DESC = "(L" + BUFFER + ";Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/client/renderer/ShaderInstance;)V";

    private PoseDraw1201Pass() {}

    static boolean isDraw(AbstractInsnNode in) {
        return in instanceof MethodInsnNode c && c.getOpcode() == Opcodes.INVOKEVIRTUAL && c.owner.equals(BUFFER) && c.name.equals("drawWithShader")
                && c.desc.equals(DRAW_DESC);
    }

    private static boolean isPose(AbstractInsnNode in) {
        return in instanceof MethodInsnNode c && c.owner.equals("com/mojang/blaze3d/vertex/PoseStack$Pose") && c.name.equals("pose")
                && c.desc.equals("()Lorg/joml/Matrix4f;");
    }

    static int apply(ClassNode node) {
        int n = 0;
        for (MethodNode m : node.methods) {
            if (m.instructions == null) continue;
            boolean draws = false, poses = false;
            for (AbstractInsnNode in : m.instructions) {
                draws |= isDraw(in);
                poses |= isPose(in);
            }
            if (!draws || !poses) continue;
            Frame<SourceValue>[] frames;
            try {
                frames = new Analyzer<>(new SourceInterpreter()).analyze(node.name, m);
            } catch (AnalyzerException | RuntimeException e) {
                continue;
            }
            AbstractInsnNode[] all = m.instructions.toArray();
            for (int i = 0; i < all.length; i++) {
                Frame<SourceValue> f = frames[i];
                if (f == null || !isDraw(all[i])) continue;
                if (!fromPose(f.getStack(f.getStackSize() - 3), m, frames, new HashSet<>())) continue;
                m.instructions.set(all[i], new MethodInsnNode(Opcodes.INVOKESTATIC, HELPER, "drawWithShader", HELPER_DESC, false));
                n++;
            }
        }
        return n;
    }

    private static boolean fromPose(SourceValue v, MethodNode m, Frame<SourceValue>[] frames, Set<AbstractInsnNode> seen) {
        if (v == null || v.insns.isEmpty()) return false;
        for (AbstractInsnNode src : v.insns) {
            if (isPose(src) || !seen.add(src)) continue;
            if (!(src instanceof VarInsnNode var)) return false;
            // a replaced instruction before this one keeps the indexes: set() swaps one for one
            Frame<SourceValue> f = frames[m.instructions.indexOf(src)];
            if (f == null) return false;
            SourceValue from = var.getOpcode() == Opcodes.ALOAD ? f.getLocal(var.var) : var.getOpcode() == Opcodes.ASTORE ? f.getStack(f.getStackSize() - 1) : null;
            if (!fromPose(from, m, frames, seen)) return false;
        }
        return true;
    }
}
