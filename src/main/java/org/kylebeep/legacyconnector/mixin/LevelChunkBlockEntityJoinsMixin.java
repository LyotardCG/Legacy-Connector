package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.world.level.chunk.LevelChunk;
import org.kylebeep.legacyconnector.core.BlockEntityJoins;
import org.spongepowered.asm.mixin.Mixin;

/**
 * A chunk that was loaded or generated hands its block entities to the level: those told at once are told when all of them have their tickers
 * ({@link BlockEntityJoins}). The server runs this on its own thread after the chunk is in the level; chunks being generated never get here.
 */
@Mixin(LevelChunk.class)
public abstract class LevelChunkBlockEntityJoinsMixin {
    @WrapMethod(method = "registerAllBlockEntitiesAfterLevelLoad")
    private void legacyconnector$chunkJoins(Operation<Void> original) {
        BlockEntityJoins.around(((LevelChunk) (Object) this).getLevel(), true, original::call);
    }
}
