package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.ProtoChunk;
import org.kylepitcock.legacyconnector.v1_12_2.bridge.ChunkCapabilities1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The 1.12.2 capabilities a chunk got while it was generated follow it into the level chunk (1.21.1 copies the attachment itself). */
@Mixin(LevelChunk.class)
public abstract class LevelChunkCapabilities1122Mixin {
    @Inject(method = "<init>(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/chunk/ProtoChunk;Lnet/minecraft/world/level/chunk/LevelChunk$PostLoadProcessor;)V",
            at = @At("TAIL"))
    private void legacyconnector$promoteCapabilities(ServerLevel level, ProtoChunk proto, LevelChunk.PostLoadProcessor processor, CallbackInfo ci) {
        ChunkCapabilities1122.promote(proto, (LevelChunk) (Object) this);
    }
}
