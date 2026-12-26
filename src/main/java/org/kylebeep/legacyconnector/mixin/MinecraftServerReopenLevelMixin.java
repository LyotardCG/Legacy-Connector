package org.kylebeep.legacyconnector.mixin;

import java.util.List;
import java.util.Map;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import org.kylebeep.legacyconnector.core.LevelUnloads;
import org.kylebeep.legacyconnector.v1_12_2.dimension.Dimensions1122;
import org.kylebeep.legacyconnector.v1_7_10.dimension.LegacyDimensions;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * A level a legacy mod had unloaded is made again when it is asked for ({@link LevelUnloads}). That can happen while somebody walks through
 * the server's levels, so that walk goes over a copy as long as a level is closed.
 */
@Mixin(MinecraftServer.class)
public abstract class MinecraftServerReopenLevelMixin {
    @Shadow @Final private Map<ResourceKey<Level>, ServerLevel> levels;

    @Inject(method = "getLevel", at = @At("RETURN"), cancellable = true)
    private void legacyconnector$reopen(ResourceKey<Level> key, CallbackInfoReturnable<ServerLevel> cir) {
        if (cir.getReturnValue() != null || !LevelUnloads.anyClosed()) return;
        MinecraftServer server = (MinecraftServer) (Object) this;
        ServerLevel level = LevelUnloads.reopen(server, key);
        // an old key of a legacy mod's dimension (MinecraftServerLevelAliasMixin)
        if (level == null) level = LevelUnloads.reopen(server, LegacyDimensions.alias(key));
        if (level == null) level = LevelUnloads.reopen(server, Dimensions1122.alias(key));
        if (level != null) cir.setReturnValue(level);
    }

    @Inject(method = "getAllLevels", at = @At("RETURN"), cancellable = true)
    private void legacyconnector$copy(CallbackInfoReturnable<Iterable<ServerLevel>> cir) {
        if (LevelUnloads.anyClosed()) cir.setReturnValue(List.copyOf(levels.values()));
    }
}
