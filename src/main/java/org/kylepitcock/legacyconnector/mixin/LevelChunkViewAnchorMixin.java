package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.world.level.chunk.LevelChunk;
import org.kylepitcock.legacyconnector.core.ChunkViewAnchor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/** See {@link ChunkViewAnchor}. */
@Mixin(LevelChunk.class)
public abstract class LevelChunkViewAnchorMixin implements ChunkViewAnchor {
    @Unique
    private Object legacyconnector$view;

    @Override
    public Object mcc$anchoredView() {
        return legacyconnector$view;
    }

    @Override
    public void mcc$anchorView(Object view) {
        legacyconnector$view = view;
    }
}
