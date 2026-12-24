package org.kylepitcock.legacyconnector.loader.transform.compat;

import org.objectweb.asm.Opcodes;
import org.objectweb.asm.tree.AbstractInsnNode;
import org.objectweb.asm.tree.ClassNode;
import org.objectweb.asm.tree.InsnNode;
import org.objectweb.asm.tree.LabelNode;
import org.objectweb.asm.tree.MethodInsnNode;
import org.objectweb.asm.tree.MethodNode;
import org.objectweb.asm.tree.TryCatchBlockNode;
import org.objectweb.asm.tree.VarInsnNode;

/**
 * Immersive Engineering 1.16.5 under an Iris shader pack. IE batches the windmill, watermill and bucket wheel into its own vertex buffers while block
 * entities render ({@code VertexBufferHolder.render} queues a job with the pose of that moment) and draws the queue from its own WorldRenderer mixin
 * after the main pass's block entities ({@code afterTERRendering()}). Iris renders block entities a second time in its shadow pass and then drains IE's
 * queue by calling the modern IE's {@code static afterTERRendering(RenderLevelStageEvent)} (Iris {@code MixinShadowRenderer}, looked up by name with
 * {@code MethodHandles.findStatic}); the 1.16.5 method takes no argument, so Iris logs "Failed to load IE compatibility?" and the shadow-pass jobs stay
 * queued until the main pass draws them with the shadow camera's pose (the parts are drawn as large streaks across the view, not where they stand).
 *
 * <p>The holder gets the overload Iris looks for, calling IE's own flush; IE's main-pass flush is unchanged. A class without the no-argument method,
 * or that already has the event overload, is left as it is. IE 1.18.2, 1.19.2 and 1.20.1 (10.2.0) have the same no-argument flush, so the pass runs
 * for every source on the in-place pipeline. IE 1.21.1's own overload flushes only at {@code AFTER_BLOCK_ENTITIES}, the one stage Iris passes, so the
 * bridge does not test the stage.
 *
 * <p>From IE 1.18 the flush draws each job with {@code VertexBuffer.drawWithShader(pose, projection, shader)}, the pose of its block entity renderer.
 * Up to 1.20.4 that pose carried the camera's view rotation; since 1.20.5 the rotation is on {@code RenderSystem}'s model-view stack and the level
 * renderer's pose stack starts empty, so the windmill drew unrotated, out of view (no sails even without a pack). IE 1.21.1 multiplies each job by the
 * stage event's model-view; the flush's draw calls go to the runtime's {@code ImmersiveEngineeringVbo1201Runtime.drawWithShader}, which does the same, and the
 * bridge hands it Iris's event ({@code enter}/{@code leave}) for the flush it runs. A blanket rule for every hosted {@code drawWithShader} would not
 * be right: the layer already hands some hosted code a pose with the rotation in it (sky and cloud effects, level renderer mixins).
 */
public final class ImmersiveEngineeringIrisShadow1165 implements Opcodes {
    static final String HOLDER = "blusunrize/immersiveengineering/client/utils/VertexBufferHolder";
    static final String FLUSH = "afterTERRendering";
    static final String EVENT_DESC = "(Lnet/neoforged/neoforge/client/event/RenderLevelStageEvent;)V";
    static final String VERTEX_BUFFER = "com/mojang/blaze3d/vertex/VertexBuffer";
    static final String DRAW = "drawWithShader";
    static final String DRAW_DESC = "(Lorg/joml/Matrix4f;Lorg/joml/Matrix4f;Lnet/minecraft/client/renderer/ShaderInstance;)V";
    static final String RUNTIME = "org/kylepitcock/legacyconnector/v1_20_1/compat/ImmersiveEngineeringVbo1201Runtime";

    private ImmersiveEngineeringIrisShadow1165() {}

    public static int apply(ClassNode node) {
        if (!HOLDER.equals(node.name)) return 0;
        MethodNode plain = null;
        for (MethodNode m : node.methods) {
            if (!FLUSH.equals(m.name)) continue;
            if (EVENT_DESC.equals(m.desc)) return 0;
            if ("()V".equals(m.desc) && (m.access & ACC_STATIC) != 0) plain = m;
        }
        if (plain == null) return 0;
        int draws = 0;
        for (AbstractInsnNode insn : plain.instructions.toArray()) {
            if (insn instanceof MethodInsnNode call && call.getOpcode() == INVOKEVIRTUAL && VERTEX_BUFFER.equals(call.owner) && DRAW.equals(call.name)
                    && DRAW_DESC.equals(call.desc)) {
                plain.instructions.set(call, new MethodInsnNode(INVOKESTATIC, RUNTIME, DRAW, "(L" + VERTEX_BUFFER + ";" + DRAW_DESC.substring(1), false));
                draws++;
            }
        }
        MethodNode bridge = new MethodNode(ACC_PUBLIC | ACC_STATIC, FLUSH, EVENT_DESC, null, null);
        if (draws == 0) {
            bridge.instructions.add(new MethodInsnNode(INVOKESTATIC, HOLDER, FLUSH, "()V", false));
            bridge.instructions.add(new InsnNode(RETURN));
            bridge.maxStack = 0;
        } else {
            // enter(event); try { afterTERRendering(); } finally { leave(); }
            LabelNode start = new LabelNode(), end = new LabelNode(), handler = new LabelNode();
            bridge.instructions.add(new VarInsnNode(ALOAD, 0));
            bridge.instructions.add(new MethodInsnNode(INVOKESTATIC, RUNTIME, "enter", EVENT_DESC, false));
            bridge.instructions.add(start);
            bridge.instructions.add(new MethodInsnNode(INVOKESTATIC, HOLDER, FLUSH, "()V", false));
            bridge.instructions.add(end);
            bridge.instructions.add(new MethodInsnNode(INVOKESTATIC, RUNTIME, "leave", "()V", false));
            bridge.instructions.add(new InsnNode(RETURN));
            bridge.instructions.add(handler);
            bridge.instructions.add(new MethodInsnNode(INVOKESTATIC, RUNTIME, "leave", "()V", false));
            bridge.instructions.add(new InsnNode(ATHROW));
            bridge.tryCatchBlocks.add(new TryCatchBlockNode(start, end, handler, null));
            bridge.maxStack = 1;
        }
        bridge.maxLocals = 1;
        node.methods.add(bridge);
        return 1 + draws;
    }
}
