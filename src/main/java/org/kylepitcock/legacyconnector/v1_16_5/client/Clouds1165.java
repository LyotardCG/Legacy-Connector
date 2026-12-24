package org.kylepitcock.legacyconnector.v1_16_5.client;

import com.mojang.blaze3d.vertex.MeshData;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.world.phys.Vec3;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.CompatBufferBuilder;

/**
 * 1.16's {@code WorldRenderer.drawClouds(BufferBuilder, x, y, z, cloudColor)} ({@code func_204600_a}): it began the builder in
 * {@code POSITION_TEX_COLOR_NORMAL} quads and wrote the cloud geometry; the caller ended the builder and uploaded it to its cloud vertex buffer. A
 * dimension's own cloud renderer (a mod's {@code DimensionRenderInfo} with its own clouds) opened it with an access transformer and called it the same
 * way. 1.21.1's {@code LevelRenderer.buildClouds(Tesselator, x, y, z, cloudColor)} writes the same geometry in the same format on the tesselator and
 * answers the mesh: the builder holds that mesh, so the mod's {@code finishDrawing} and {@code VertexBuffer.upload} take it as they took 1.16's.
 */
public final class Clouds1165 {
    private Clouds1165() {}

    public static void buildClouds(LevelRenderer renderer, CompatBufferBuilder builder, double x, double y, double z, Vec3 cloudColor) {
        MeshData mesh = renderer.buildClouds(CompatBufferBuilder.tesselatorOf(builder), x, y, z, cloudColor);
        builder.hold(mesh);
    }
}
