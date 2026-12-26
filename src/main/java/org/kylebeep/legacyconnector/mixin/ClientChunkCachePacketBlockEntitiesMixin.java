package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.function.Consumer;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.protocol.game.ClientboundLevelChunkPacketData;
import net.minecraft.world.level.chunk.LevelChunk;
import org.kylebeep.legacyconnector.core.BlockEntityJoins;
import org.kylebeep.legacyconnector.v1_16_5.migrate.LevelChunks1165;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/**
 * The block entities of the chunk packet being read ({@link LevelChunks1165#packetBlockEntities}): a 1.16 mod that replaces the chunk itself from
 * inside this call (its own client chunk cache) reads the same packet, and 1.21.1 hands its block entities only to this call's consumer. Wrapped
 * around the whole method, so the consumer is cleared also when another mixin returns early.
 * <p>Block entities that are told at once that they joined ({@link BlockEntityJoins}) are told after the packet: 1.16 put the chunk into the level before
 * it made the block entities, 1.21.1 after, and in {@code onLoad} they look themselves up there. The next packet and the next frame come later.</p>
 */
@Mixin(ClientChunkCache.class)
public abstract class ClientChunkCachePacketBlockEntitiesMixin {
    @Shadow
    @Final
    ClientLevel level;

    @WrapMethod(method = "replaceWithPacketData")
    private LevelChunk legacyconnector$packetBlockEntities(int x, int z, FriendlyByteBuf buffer, CompoundTag tag,
            Consumer<ClientboundLevelChunkPacketData.BlockEntityTagOutput> consumer, Operation<LevelChunk> original) {
        Object previous = LevelChunks1165.enterPacket(x, z, consumer);
        try {
            LevelChunk[] chunk = new LevelChunk[1];
            BlockEntityJoins.around(level, false, () -> chunk[0] = original.call(x, z, buffer, tag, consumer));
            return chunk[0];
        } finally {
            LevelChunks1165.leavePacket(previous);
        }
    }
}
