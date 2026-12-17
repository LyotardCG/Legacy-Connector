package org.kylepitcock.legacyconnector.v1_18_2.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.LevelRenderer;
import net.neoforged.bus.api.Event;
import org.joml.Matrix4f;

/**
 * Forge 1.18.2's {@code RenderLevelLastEvent} (Forge 41 replaced it with {@code RenderLevelStageEvent}): posted on the game bus at the end of the
 * level rendering, the {@code AFTER_LEVEL} stage ({@link Client1182}).
 */
public class RenderLevelLast1182 extends Event {
    private final LevelRenderer levelRenderer;
    private final PoseStack poseStack;
    private final float partialTick;
    private final Matrix4f projectionMatrix;
    private final long startNanos;

    public RenderLevelLast1182(LevelRenderer levelRenderer, PoseStack poseStack, float partialTick, Matrix4f projectionMatrix, long startNanos) {
        this.levelRenderer = levelRenderer;
        this.poseStack = poseStack;
        this.partialTick = partialTick;
        this.projectionMatrix = projectionMatrix;
        this.startNanos = startNanos;
    }

    public LevelRenderer getLevelRenderer() {
        return levelRenderer;
    }

    public PoseStack getPoseStack() {
        return poseStack;
    }

    public float getPartialTick() {
        return partialTick;
    }

    public Matrix4f getProjectionMatrix() {
        return projectionMatrix;
    }

    public long getStartNanos() {
        return startNanos;
    }
}
