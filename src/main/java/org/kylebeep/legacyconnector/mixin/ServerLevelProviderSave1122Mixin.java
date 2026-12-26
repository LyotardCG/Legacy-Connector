package org.kylebeep.legacyconnector.mixin;

import net.minecraft.server.level.ServerLevel;
import org.kylebeep.legacyconnector.v1_12_2.bridge.WorldSaves1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** 1.12.2's providers are asked before the overworld's data is written ({@link WorldSaves1122}); NeoForge's save event comes after it. */
@Mixin(ServerLevel.class)
public abstract class ServerLevelProviderSave1122Mixin {
    @Inject(method = "saveLevelData", at = @At("HEAD"))
    private void legacyconnector$providers(CallbackInfo ci) {
        WorldSaves1122.beforeSave((ServerLevel) (Object) this);
    }
}
