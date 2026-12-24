package org.kylepitcock.legacyconnector.mixin;

import java.util.Collection;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.16's {@code World.addBlockEntity(TileEntity)} put back ({@code E} row of {@code forward/1.20.1/mixin-targets.tsv}), asked where 1.16 asked it: for
 * every block entity that enters the level, both a placed one ({@code Chunk.addAndRegisterBlockEntity} of a loaded chunk) and each one of a chunk that
 * loads ({@code addAllPendingBlockEntities}), on both sides. 1.17 moved that bookkeeping into the chunk, which hands each such block entity to
 * {@code Level.addFreshBlockEntities} (NeoForge's {@code onLoad} queue: {@code LevelChunk.addAndRegisterBlockEntity},
 * {@code registerAllBlockEntitiesAfterLevelLoad}, and the client's chunk data, whose block entities are created through the former). The chunk has done
 * the work by then, so the put-back body only answers true (1.16 answered {@code blockEntityList.add}). A 1.16 mod's injection into it
 * (instancing renderers queue the block entity there) runs where it ran; a 1.16 mod's own call of it is redirected to the chunk
 * ({@code Level1165.addBlockEntity}). Applied before mods' mixins (priority), so their injections have their target.
 */
@Mixin(value = Level.class, priority = 100)
public abstract class LevelAddBlockEntity1165Mixin {
    public boolean addBlockEntity(BlockEntity blockEntity) {
        return true;
    }

    @Inject(method = "addFreshBlockEntities", at = @At("TAIL"))
    private void legacyconnector$addBlockEntity(Collection<BlockEntity> blockEntities, CallbackInfo ci) {
        for (BlockEntity be : blockEntities) addBlockEntity(be);
    }
}
