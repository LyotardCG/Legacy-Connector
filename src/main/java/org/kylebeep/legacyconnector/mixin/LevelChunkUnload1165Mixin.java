package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Collection;
import java.util.function.Consumer;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.chunk.LevelChunk;
import org.kylebeep.legacyconnector.v1_16_5.migrate.BlockEntity1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A chunk's unload ran no {@code setRemoved} of its block entities before 1.17 ({@link BlockEntity1165#leaveWithChunk}). A client's chunk that is
 * overwritten by a newly sent one clears its block entities through the same method, but there 1.16 did remove them ({@code replaceWithPacketData} called
 * {@code level.removeBlockEntity}), so that case stays as it is.
 */
@Mixin(LevelChunk.class)
public abstract class LevelChunkUnload1165Mixin {
    @Unique
    private boolean legacyconnector$overwritten;

    @WrapOperation(method = "replaceWithPacketData", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/chunk/LevelChunk;clearAllBlockEntities()V"))
    private void legacyconnector$overwrite1165(LevelChunk chunk, Operation<Void> original) {
        legacyconnector$overwritten = true;
        try {
            original.call(chunk);
        } finally {
            legacyconnector$overwritten = false;
        }
    }

    /** The second walk over the block entities: {@code forEach(BlockEntity::setRemoved)}. */
    @WrapOperation(method = "clearAllBlockEntities", require = 0,
            at = @At(value = "INVOKE", target = "Ljava/util/Collection;forEach(Ljava/util/function/Consumer;)V", ordinal = 1))
    private void legacyconnector$unload1165(Collection<BlockEntity> blockEntities, Consumer<BlockEntity> setRemoved, Operation<Void> original) {
        Consumer<BlockEntity> each = legacyconnector$overwritten ? setRemoved : be -> BlockEntity1165.leaveWithChunk(be, setRemoved);
        original.call(blockEntities, each);
    }
}
