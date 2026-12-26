package org.kylebeep.legacyconnector.mixin;

import java.util.concurrent.Executor;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.entity.PersistentEntitySectionManager;
import org.kylebeep.legacyconnector.v1_15_2.migrate.OwnLevels1152;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import com.llamalad7.mixinextras.sugar.Local;

/** A server level a 1.14 or 1.15 mod made over a running dimension has that dimension's chunks and entities ({@link OwnLevels1152.CopyExecutor}). */
@Mixin(ServerLevel.class)
public abstract class ServerLevelCopy1152Mixin {
    @Shadow @Final @Mutable private ServerChunkCache chunkSource;
    @Shadow @Final @Mutable private PersistentEntitySectionManager<Entity> entityManager;

    @Inject(method = "<init>", at = @At("RETURN"))
    private void legacyconnector$showTheRunningLevel(CallbackInfo ci, @Local(argsOnly = true) Executor executor) {
        if (!(executor instanceof OwnLevels1152.CopyExecutor copy)) return;
        chunkSource = copy.of.getChunkSource();
        entityManager = copy.of.entityManager;
    }
}
