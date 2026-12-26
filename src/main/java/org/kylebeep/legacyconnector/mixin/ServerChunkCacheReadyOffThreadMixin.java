package org.kylebeep.legacyconnector.mixin;

import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ChunkStatus;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A block, height or shape read of a server level from another thread asks the server thread for the chunk and waits for the answer, even when the chunk is
 * loaded. Legacy mods read their world from threads of their own (nothing waited in 1.7.10 or 1.12.2) and wait for those threads on the server thread:
 * Mystcraft's save waits until its chunk profiler thread has emptied its queue, so both waited for each other for good (#308). A chunk that is fully loaded
 * is handed out at once, the same chunk the server thread would answer with; any other request goes on as before.
 */
@Mixin(ServerChunkCache.class)
public abstract class ServerChunkCacheReadyOffThreadMixin {
    @Shadow
    @Final
    Thread mainThread;

    @Inject(method = "getChunk(IILnet/minecraft/world/level/chunk/ChunkStatus;Z)Lnet/minecraft/world/level/chunk/ChunkAccess;", at = @At("HEAD"),
            cancellable = true, require = 0)
    private void legacyconnector$readyWithoutWaiting(int x, int z, ChunkStatus status, boolean load, CallbackInfoReturnable<ChunkAccess> cir) {
        if (Thread.currentThread() == this.mainThread || status != ChunkStatus.FULL) return;
        var holder = ((ServerChunkCache) (Object) this).getVisibleChunkIfPresent(ChunkPos.asLong(x, z));
        if (holder != null && holder.getFutureIfPresent(ChunkStatus.FULL).getNow(net.minecraft.server.level.ChunkHolder.UNLOADED_CHUNK).left().orElse(null) instanceof LevelChunk chunk) cir.setReturnValue(chunk);
    }
}
