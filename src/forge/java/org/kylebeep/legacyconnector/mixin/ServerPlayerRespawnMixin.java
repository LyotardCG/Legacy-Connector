package org.kylebeep.legacyconnector.mixin;

import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;

/** The respawn point as it is stored, without the message and event of {@code setRespawnPosition}. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerRespawnMixin implements org.kylebeep.legacyconnector.core.RespawnPoint {
    @Shadow
    private ResourceKey<Level> respawnDimension;

    @Shadow
    private BlockPos respawnPosition;

    @Shadow
    private boolean respawnForced;

    @Shadow
    private float respawnAngle;

    @Override
    public void legacyconnector$respawn(ResourceKey<Level> dimension, BlockPos pos, float angle, boolean forced) {
        respawnDimension = dimension;
        respawnPosition = pos;
        respawnAngle = angle;
        respawnForced = forced;
    }
}
