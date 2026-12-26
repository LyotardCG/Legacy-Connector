package org.kylebeep.legacyconnector.mixin;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ai.village.poi.PoiManager;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.ProtoChunk;
import net.minecraft.world.level.chunk.storage.ChunkSerializer;
import net.minecraft.world.level.chunk.storage.RegionStorageInfo;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A saved chunk with copies of the game's blocks whose mod has them switched off now: rewritten before it is read (compat/backport). */
@Mixin(ChunkSerializer.class)
public abstract class ChunkSerializerBackportsMixin {
    @Inject(method = "read", at = @At("HEAD"))
    private static void legacyconnector$backports(ServerLevel level, PoiManager poi, RegionStorageInfo info, ChunkPos pos, CompoundTag tag, CallbackInfoReturnable<ProtoChunk> cir) {
        org.kylebeep.legacyconnector.compat.backport.BackportWorlds.chunk(tag, level.registryAccess());
    }
}
