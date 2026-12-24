package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.function.Consumer;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.world.level.chunk.LevelChunk;
import org.kylepitcock.legacyconnector.v1_16_5.migrate.LevelChunks1165;
import org.spongepowered.asm.mixin.Mixin;

/**
 * The block entities of the chunk packet being read ({@link LevelChunks1165#packetBlockEntities}): a 1.16 mod that replaces the chunk itself from
 * inside this call (its own client chunk cache) reads the same packet, and 1.21.1 hands its block entities only to this call's consumer. Wrapped
 * around the whole method, so the consumer is cleared also when another mixin returns early.
 */
@Mixin(ClientChunkCache.class)
public abstract class ClientChunkCachePacketBlockEntitiesMixin {
    @WrapMethod(method = "replaceWithPacketData")
    private LevelChunk legacyconnector$packetBlockEntities(int x, int z, FriendlyByteBuf buffer, CompoundTag tag,
            Consumer<ClientboundLevelChunkPacketData.BlockEntityTagOutput> consumer, Operation<LevelChunk> original) {
        Object previous = LevelChunks1165.enterPacket(x, z, consumer);
        try {
            return original.call(x, z, buffer, tag, consumer);
        } finally {
            LevelChunks1165.leavePacket(previous);
        }
    }
}
