package org.kylebeep.legacyconnector.core;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.Level;

/** A server player's stored respawn point, written directly ({@code mixin/ServerPlayerRespawnMixin}). */
public interface RespawnPoint {
    void legacyconnector$respawn(ResourceKey<Level> dimension, BlockPos pos, float angle, boolean forced);
}
