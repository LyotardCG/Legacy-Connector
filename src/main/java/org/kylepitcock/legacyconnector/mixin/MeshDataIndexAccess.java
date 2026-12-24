package org.kylepitcock.legacyconnector.mixin;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Sets a mesh's own index buffer, which 1.21.1 sets only in {@code sortQuads}: a legacy draw that brings its own index list (1.17-1.18's
 * {@code BufferUploader._end} of a buffer with sorted translucent quads, {@code Render1182.end}) draws with it, not with sequential indices.
 */
@Mixin(MeshData.class)
public interface MeshDataIndexAccess {
    @Accessor("indexBuffer")
    void legacyconnector$setIndexBuffer(ByteBufferBuilder.Result indexBuffer);
}
