package legacyconnector.v1_12_2.net.minecraft.client.renderer;

import legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer;

/**
 * 1.12.2 RenderList: the chunk container of a renderer without vertex buffer objects, which called each queued chunk's display list. The 1.21 game has
 * no such lists ({@code ListedRenderChunk.getDisplayList} answers none), so nothing is drawn; the queue is emptied after the layer, as 1.12 emptied it.
 */
public class RenderList extends ChunkRenderContainer {
    @Override
    public void renderChunkLayer(BlockRenderLayer layer) {
        if (!initialized) return;
        GlStateManager.resetColor();
        renderChunks.clear();
    }
}
