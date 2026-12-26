package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Consumer;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.status.ChunkStatus;
import org.kylebeep.legacyconnector.compat.SodiumSecondView;
import org.kylebeep.legacyconnector.core.BlockEntityJoins;
import org.kylebeep.legacyconnector.v1_16_5.migrate.LevelChunks1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A chunk packet read by a mod's own client chunk cache: a subclass that overrides {@code replaceWithPacketData} without the game's method (one that
 * keeps chunks beyond the server's distance). What is hooked inside the game's method never runs for it. The chunk renderers of 1.16 to 1.19 took their
 * notice from the packet handler, after the cache's call, whichever cache answered; today's one takes it inside the game's method, so with such a cache
 * it heard of no chunk and drew no terrain at all. It is told here, after the call, as then. The two things the layer does around the game's method
 * ({@link ClientChunkCachePacketBlockEntitiesMixin}) are done around the mod's as well. The game's own cache is left as it is; a subclass that does
 * call the game's method is told twice, which changes nothing (the notice sets a flag, the holds nest).
 * <p>
 * Such a cache may unload a chunk it holds before it reads it again (the game's own cache does not). Today's renderer drops the chunk's sections and its
 * neighbours' at that until the light packet is worked off, some frames later when many came at once; the old one heard of no unload and kept drawing
 * them. The light it knew before the call is told again with the blocks, so the unload is taken back before a frame sees it.
 */
@Mixin(ClientPacketListener.class)
public abstract class ClientPacketListenerModChunkCacheMixin {
    @Shadow
    private ClientLevel level;

    @WrapOperation(method = "updateLevelChunk", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/multiplayer/ClientChunkCache;replaceWithPacketData(IILnet/minecraft/network/FriendlyByteBuf;Lnet/minecraft/nbt/CompoundTag;Ljava/util/function/Consumer;)Lnet/minecraft/world/level/chunk/LevelChunk;"))
    private LevelChunk legacyconnector$modChunkCache(ClientChunkCache cache, int x, int z, FriendlyByteBuf buffer, CompoundTag tag,
            Consumer<ClientboundLevelChunkPacketData.BlockEntityTagOutput> consumer, Operation<LevelChunk> original) {
        if (cache.getClass() == ClientChunkCache.class) return original.call(cache, x, z, buffer, tag, consumer);
        Object previous = LevelChunks1165.enterPacket(x, z, consumer);
        LevelChunk[] chunk = new LevelChunk[1];
        boolean lit = cache.getChunk(x, z, ChunkStatus.FULL, false) != null && SodiumSecondView.hasLight(level, x, z);
        try {
            BlockEntityJoins.around(level, false, () -> chunk[0] = original.call(cache, x, z, buffer, tag, consumer));
        } finally {
            LevelChunks1165.leavePacket(previous);
        }
        // null: the cache did not take the chunk
        if (chunk[0] != null) SodiumSecondView.chunkTaken(level, x, z, lit);
        return chunk[0];
    }
}
