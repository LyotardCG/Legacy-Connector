package org.kylebeep.legacyconnector.v1_7_10.client;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import legacyconnector.v1_7_10.cpw.mods.fml.client.registry.ISimpleBlockRenderingHandler;
import legacyconnector.v1_7_10.cpw.mods.fml.client.registry.RenderingRegistry;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.RenderBlocks;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;
import org.junit.jupiter.api.Test;

/** A mod's block handler that an entity, a screen or a world overlay draws with waits for the chunk thread that is capturing (#310). */
class HandlerAloneTest {
    private final CountDownLatch drawn = new CountDownLatch(1);

    private final ISimpleBlockRenderingHandler handler = new ISimpleBlockRenderingHandler() {
        @Override
        public void renderInventoryBlock(Block block, int metadata, int modelId, RenderBlocks renderer) {
            drawn.countDown();
        }

        @Override
        public boolean renderWorldBlock(IBlockAccess world, int x, int y, int z, Block block, int modelId, RenderBlocks renderer) {
            drawn.countDown();
            return true;
        }

        @Override
        public boolean shouldRender3DInInventory(int modelId) {
            return true;
        }

        @Override
        public int getRenderId() {
            return 0;
        }
    };

    private void waitsForCapture(Runnable draw) throws InterruptedException {
        Thread other = new Thread(draw, "render thread of the test");
        RenderContext.holdCaptureLock();
        try {
            other.start();
            assertFalse(drawn.await(300, TimeUnit.MILLISECONDS), "the handler ran beside a chunk thread");
        } finally {
            RenderContext.releaseCaptureLock();
        }
        assertTrue(drawn.await(10, TimeUnit.SECONDS), "the handler never ran");
        other.join(10_000);
    }

    @Test
    void aBlockInTheWorldWaits() throws InterruptedException {
        waitsForCapture(() -> RenderingRegistry.mcc$renderWorld(handler, null, null, 0, 0, 0, null, 0));
    }

    @Test
    void theItemFormWaits() throws InterruptedException {
        waitsForCapture(() -> RenderingRegistry.mcc$renderInventory(handler, null, null, 0, 0));
    }

    /** The chunk thread itself draws a block of another handler inside its capture. */
    @Test
    void theCapturingThreadGoesOn() {
        RenderContext.holdCaptureLock();
        try {
            assertTrue(RenderingRegistry.mcc$renderWorld(handler, null, null, 0, 0, 0, null, 0));
        } finally {
            RenderContext.releaseCaptureLock();
        }
    }
}
