package org.kylebeep.legacyconnector.v1_8_9.bridge;

import java.util.List;
import java.util.concurrent.BlockingQueue;
import legacyconnector.v1_12_2.net.minecraft.client.particle.Particle;
import legacyconnector.v1_12_2.net.minecraft.client.particle.ParticleManager;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.RenderGlobal;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk.ChunkCompileTaskGenerator;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.chunk.RenderChunk;

/** Client members whose 1.8 type or behaviour 1.12.2 changed under the same name; the rows are in forward/1.8.9/member-manual.tsv. */
@SuppressWarnings("unused")
public final class ClientGaps189 {
    private ClientGaps189() {
    }

    /** A plain queue in 1.8, a priority queue in 1.12.2. */
    public static BlockingQueue<ChunkCompileTaskGenerator> chunkQueue(ChunkRenderDispatcher dispatcher) {
        return dispatcher.mcc$queue();
    }

    public static void setChunkQueue(ChunkRenderDispatcher dispatcher, BlockingQueue<ChunkCompileTaskGenerator> queue) {
        dispatcher.mcc$setQueue(queue);
    }

    /** A list in 1.8, a queue in 1.12.2. */
    public static List<legacyconnector.v1_12_2.net.minecraft.client.particle.ParticleEmitter> particleEmitters(ParticleManager manager) {
        return manager.mcc$emitters();
    }

    /**
     * 1.8's flag takes the value; 1.12.2 has {@code clearNeedsUpdate} for no, and its parameter says whether the update is urgent. Not covered: a mod's
     * RenderChunk with a {@code setNeedsUpdate} of its own is given 1.12.2's meaning, and its {@code super.setNeedsUpdate(false)} marks the chunk (no known
     * mod does either).
     */
    public static void setNeedsUpdate(RenderChunk chunk, boolean value) {
        if (value) chunk.setNeedsUpdate(false);
        else chunk.clearNeedsUpdate();
    }

    /** 1.8 spawned particles within 16 blocks of the viewer, 1.12.2 within 32. */
    public static Particle spawnParticle(RenderGlobal renderer, int id, boolean ignoreRange, double x, double y, double z, double xSpeed, double ySpeed,
            double zSpeed, int... parameters) {
        return renderer.mcc$spawnWithin(256.0D, id, ignoreRange, false, x, y, z, xSpeed, ySpeed, zSpeed, parameters);
    }
}
