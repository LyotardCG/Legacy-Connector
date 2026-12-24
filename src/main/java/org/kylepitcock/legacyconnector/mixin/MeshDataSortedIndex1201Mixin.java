package org.kylepitcock.legacyconnector.mixin;

import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.VertexSorting;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.MixinTargetCompat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Records which meshes own an index buffer, for 1.20.1's {@code DrawState.sequentialIndex()} ({@link MixinTargetCompat#sequentialIndex}): in 1.21.1
 * a mesh gets indices of its own only when its quads are sorted. One set insertion per sorted mesh.
 */
@Mixin(MeshData.class)
public abstract class MeshDataSortedIndex1201Mixin {
    @Shadow
    public abstract MeshData.DrawState drawState();

    @Inject(method = "sortQuads", at = @At("RETURN"))
    private void legacyconnector$markSortedIndices(ByteBufferBuilder bufferBuilder, VertexSorting sorting, CallbackInfoReturnable<MeshData.SortState> cir) {
        if (cir.getReturnValue() != null) MixinTargetCompat.markSortedIndices(drawState());
    }
}
