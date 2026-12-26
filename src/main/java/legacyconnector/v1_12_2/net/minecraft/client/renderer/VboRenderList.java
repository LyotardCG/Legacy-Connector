package legacyconnector.v1_12_2.net.minecraft.client.renderer;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk.RenderChunk;
import legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer;

/**
 * 1.12.2 VboRenderList: the chunk container that draws each queued chunk's vertex buffer. The 1.21 game owns the buffers of its sections and draws
 * them in its own pass, so of those a layer here draws nothing; chunks a mod compiles itself ({@link RenderChunk#mcc$compilesItself}) are drawn. The
 * queue is emptied after the layer, as 1.12 emptied it.
 */
public class VboRenderList extends ChunkRenderContainer {
    @Override
    public void renderChunkLayer(BlockRenderLayer layer) {
        if (!this.initialized) return;
        boolean drew = false;
        for (RenderChunk chunk : this.renderChunks) {
            if (!chunk.mcc$compilesItself()) continue;
            GlStateManager.pushMatrix();
            this.preRenderChunk(chunk);
            chunk.multModelviewMatrix();
            chunk.getVertexBufferByLayer(layer.ordinal()).drawArrays(7);
            GlStateManager.popMatrix();
            drew = true;
        }
        if (drew) GlStateManager.resetColor();
        this.renderChunks.clear();
    }
}
