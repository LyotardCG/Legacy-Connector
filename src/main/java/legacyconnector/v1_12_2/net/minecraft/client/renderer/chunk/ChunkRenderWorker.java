package legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.RegionRenderCacheBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * 1.12.2 ChunkRenderWorker: takes chunk tasks from the {@link ChunkRenderDispatcher} and builds them. The game's own sections are built by the
 * modern section dispatcher; a worker here serves the tasks legacy code queues, or hands to {@link #processTask} itself.
 */
public class ChunkRenderWorker implements Runnable {
    private static final Logger LOGGER = LoggerFactory.getLogger("LegacyConnector/ChunkRender");
    private final ChunkRenderDispatcher chunkRenderDispatcher;
    /** The buffers this worker draws into; null: it borrows some from the dispatcher for each task. */
    private final RegionRenderCacheBuilder regionRenderCacheBuilder;
    private volatile boolean shouldRun = true;

    public ChunkRenderWorker(ChunkRenderDispatcher dispatcher) {
        this(dispatcher, null);
    }

    public ChunkRenderWorker(ChunkRenderDispatcher dispatcher, RegionRenderCacheBuilder builder) {
        this.chunkRenderDispatcher = dispatcher;
        this.regionRenderCacheBuilder = builder;
    }

    @Override
    public void run() {
        while (shouldRun) {
            try {
                processTask(chunkRenderDispatcher.getNextChunkUpdate());
            } catch (InterruptedException e) {
                LOGGER.debug("Stopping chunk worker due to interrupt");
                return;
            } catch (Throwable t) {
                // 1.12.2 ends the game with a crash report here; one failed task of a mod is logged instead
                LOGGER.error("Batching chunks", t);
            }
        }
    }

    protected void processTask(ChunkCompileTaskGenerator generator) throws InterruptedException {
        generator.getLock().lock();
        try {
            if (generator.getStatus() != ChunkCompileTaskGenerator.Status.PENDING) {
                if (!generator.isFinished()) LOGGER.warn("Chunk render task was {} when I expected it to be pending; ignoring task", generator.getStatus());
                return;
            }
            if (generator.getRenderChunk() == null) {
                generator.finish();
                return;
            }
            generator.setStatus(ChunkCompileTaskGenerator.Status.COMPILING);
        } finally {
            generator.getLock().unlock();
        }
        if (generator.getRenderChunk().mcc$compilesItself()) {
            mcc$build(generator);
            return;
        }
        // the modern section fills its own buffers and uploads them itself: the task's buffers stay unused
        if (generator.getType() == ChunkCompileTaskGenerator.Type.REBUILD_CHUNK) chunkRenderDispatcher.updateChunkNow(generator.getRenderChunk());
        else chunkRenderDispatcher.mcc$resort(generator.getRenderChunk());
        generator.setStatus(ChunkCompileTaskGenerator.Status.DONE);
    }

    /** 1.12's build of a chunk legacy code compiles itself: into the task's buffers, each layer uploaded, then the chunk shows the result. */
    private void mcc$build(ChunkCompileTaskGenerator generator) throws InterruptedException {
        var viewer = legacyconnector.v1_12_2.net.minecraft.client.Minecraft.getMinecraft().getRenderViewEntity();
        if (viewer == null) {
            generator.finish();
            return;
        }
        RegionRenderCacheBuilder builder = regionRenderCacheBuilder != null ? regionRenderCacheBuilder : chunkRenderDispatcher.allocateRenderBuilder();
        generator.setRegionRenderCacheBuilder(builder);
        RenderChunk chunk = generator.getRenderChunk();
        float x = (float) legacyconnector.v1_12_2.net.minecraft.entity.Entity.mcc$get$posX(viewer),
                y = (float) legacyconnector.v1_12_2.net.minecraft.entity.Entity.mcc$get$posY(viewer) + viewer.getEyeHeight(),
                z = (float) legacyconnector.v1_12_2.net.minecraft.entity.Entity.mcc$get$posZ(viewer);
        boolean rebuild = generator.getType() == ChunkCompileTaskGenerator.Type.REBUILD_CHUNK;
        try {
            if (rebuild) chunk.rebuildChunk(x, y, z, generator);
            else chunk.resortTransparency(x, y, z, generator);
        } catch (RuntimeException | Error e) {
            // the buffers serve the next task too, and a layer that was begun would refuse it
            for (var layer : legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer.values()) mcc$end(builder.getWorldRendererByLayer(layer));
            mcc$free(builder);
            generator.finish();
            throw e;
        }
        if (!mcc$advance(generator, ChunkCompileTaskGenerator.Status.COMPILING, ChunkCompileTaskGenerator.Status.UPLOADING)) {
            mcc$free(builder);
            return;
        }
        CompiledChunk compiled = generator.getCompiledChunk();
        java.util.List<com.google.common.util.concurrent.ListenableFuture<Object>> uploads = new java.util.ArrayList<>();
        for (var layer : legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer.values()) {
            boolean upload = rebuild ? compiled.isLayerStarted(layer) : layer == legacyconnector.v1_12_2.net.minecraft.util.BlockRenderLayer.TRANSLUCENT;
            if (upload) uploads.add(chunkRenderDispatcher.uploadChunk(layer, builder.getWorldRendererByLayer(layer), chunk, compiled, generator.getDistanceSq()));
        }
        var all = com.google.common.util.concurrent.Futures.allAsList(uploads);
        generator.addFinishRunnable(() -> all.cancel(false));
        com.google.common.util.concurrent.Futures.addCallback(all, new com.google.common.util.concurrent.FutureCallback<java.util.List<Object>>() {
            @Override
            public void onSuccess(java.util.List<Object> done) {
                mcc$free(builder);
                if (mcc$advance(generator, ChunkCompileTaskGenerator.Status.UPLOADING, ChunkCompileTaskGenerator.Status.DONE)) chunk.setCompiledChunk(compiled);
            }

            @Override
            public void onFailure(Throwable t) {
                mcc$free(builder);
                // 1.12.2 ends the game with a crash report here; one failed upload of a mod is logged instead
                if (!(t instanceof java.util.concurrent.CancellationException) && !(t instanceof InterruptedException)) LOGGER.error("Rendering chunk", t);
            }
        }, Runnable::run);
    }

    static void mcc$end(legacyconnector.v1_12_2.net.minecraft.client.renderer.BufferBuilder buffer) {
        if (buffer.isDrawing) buffer.mcc$abort();
    }

    private void mcc$free(RegionRenderCacheBuilder builder) {
        if (regionRenderCacheBuilder == null) chunkRenderDispatcher.freeRenderBuilder(builder);
    }

    private static boolean mcc$advance(ChunkCompileTaskGenerator generator, ChunkCompileTaskGenerator.Status from, ChunkCompileTaskGenerator.Status to) {
        generator.getLock().lock();
        try {
            if (generator.getStatus() != from) {
                if (!generator.isFinished()) LOGGER.warn("Chunk render task was {} when I expected it to be {}; aborting task", generator.getStatus(), from);
                return false;
            }
            generator.setStatus(to);
            return true;
        } finally {
            generator.getLock().unlock();
        }
    }

    public void notifyToStop() {
        shouldRun = false;
    }
}
