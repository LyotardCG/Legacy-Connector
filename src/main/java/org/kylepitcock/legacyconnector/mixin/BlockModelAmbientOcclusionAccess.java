package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.renderer.block.model.BlockModel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.gen.Accessor;

/**
 * Writes {@code BlockModel.hasAmbientOcclusion} for a legacy model that sets the old flag (1.16-1.19.2: a boolean a mod's access transformer made
 * writable; 1.21.1: a final Boolean, null meaning "ask the parent"), for {@code ClientGaps1192.setHasAmbientOcclusionField}.
 */
@Mixin(BlockModel.class)
public interface BlockModelAmbientOcclusionAccess {
    @Mutable
    @Accessor("hasAmbientOcclusion")
    void legacyconnector$setHasAmbientOcclusion(Boolean value);
}
