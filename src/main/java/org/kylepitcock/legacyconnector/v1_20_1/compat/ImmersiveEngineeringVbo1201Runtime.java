package org.kylepitcock.legacyconnector.v1_20_1.compat;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.VertexBuffer;
import net.minecraft.client.renderer.ShaderInstance;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;

/**
 * Immersive Engineering 1.18 to 1.20.1: the flush of its vertex buffer jobs ({@code VertexBufferHolder.afterTERRendering()}) draws each job with the
 * pose its block entity renderer had ({@code VertexBuffer.drawWithShader(pose, projection, shader)}). Up to 1.20.4 the level renderer's pose stack
 * carried the camera's view rotation and the model-view matrix of {@code RenderSystem} was the identity; since 1.20.5 the pose stack starts empty and
 * the rotation is on the model-view stack, so the pose alone draws the windmill, watermill and bucket wheel unrotated, out of view. IE 1.21.1's own
 * flush multiplies each job by the stage's model-view ({@code transform.mulLocal(event.getModelViewMatrix())}); this does the same: the matrix of the
 * event Iris passes in its shadow pass (the identity there: Iris's block entity pose is the shadow view already) while
 * {@link #enter} holds it, else that of this frame's {@code AFTER_BLOCK_ENTITIES} event, which the level renderer posts right before IE's own
 * flush (IE 1.21.1 flushes in that event), else the model-view of {@code RenderSystem}. Called from the
 * rewritten flush and the overload loader compat {@code ImmersiveEngineeringIrisShadow1165} adds. Render thread only.
 */
public final class ImmersiveEngineeringVbo1201Runtime {
    private ImmersiveEngineeringVbo1201Runtime() {}

    /** The model-view of the stage event the flush runs for, or null for IE's own flush (render thread only). */
    private static Matrix4f stageModelView;
    /** The model-view of this frame's {@code AFTER_BLOCK_ENTITIES} stage, posted right before IE's own flush; null outside the level render. */
    private static Matrix4f levelModelView;

    static {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(ImmersiveEngineeringVbo1201Runtime::onStage);
    }

    private static void onStage(RenderLevelStageEvent event) {
        if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_SKY) levelModelView = null;
        else if (event.getStage() == RenderLevelStageEvent.Stage.AFTER_BLOCK_ENTITIES) levelModelView = event.getModelViewMatrix();
    }

    /** The overload Iris calls: its event's model-view holds for the flush it runs. */
    public static void enter(RenderLevelStageEvent event) {
        stageModelView = event == null ? null : event.getModelViewMatrix();
    }

    public static void leave() {
        stageModelView = null;
    }

    /** {@code VertexBuffer.drawWithShader} of a job: its pose with the stage's model-view applied after it, as IE 1.21.1 draws. */
    public static void drawWithShader(VertexBuffer buffer, Matrix4f pose, Matrix4f projection, ShaderInstance shader) {
        Matrix4f view = stageModelView != null ? stageModelView : levelModelView != null ? levelModelView : RenderSystem.getModelViewMatrix();
        buffer.drawWithShader(new Matrix4f(pose).mulLocal(view), projection, shader);
    }
}
