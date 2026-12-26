package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.multiplayer.ClientLevel;
import org.kylebeep.legacyconnector.mixinplugin.CoremodHook;
import org.kylebeep.legacyconnector.v1_12_2.bridge.CoremodSites1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Coremod hook sites (generic, {@code CoremodSites1122.SKY_BRIGHTNESS_SCALE}, {@code SKY_BRIGHTNESS_FLOOR}): 1.12.2 coremods replace the constants of
 * {@code f * 0.8 + 0.2}, the result of Forge's {@code World.getSunBrightnessBody}; 1.21's {@code ClientLevel.getSkyDarken} ends the same way. The first
 * 0.2 of the method (in {@code cos * 2 + 0.2}) stays. A no-op without such a hook. Client only.
 */
@CoremodHook
@Mixin(ClientLevel.class)
public abstract class ClientLevelSkyDarkenHookMixin {
    @ModifyExpressionValue(method = "getSkyDarken", at = @At(value = "CONSTANT", args = "floatValue=0.8"), require = 0)
    private float legacyconnector$coremodSkyScale(float value) {
        return CoremodSites1122.SKY_BRIGHTNESS_SCALE.listed() ? CoremodSites1122.skyBrightnessConstant(CoremodSites1122.SKY_BRIGHTNESS_SCALE, value) : value;
    }

    @ModifyExpressionValue(method = "getSkyDarken", at = @At(value = "CONSTANT", args = "floatValue=0.2", ordinal = 1), require = 0)
    private float legacyconnector$coremodSkyFloor(float value) {
        return CoremodSites1122.SKY_BRIGHTNESS_FLOOR.listed() ? CoremodSites1122.skyBrightnessConstant(CoremodSites1122.SKY_BRIGHTNESS_FLOOR, value) : value;
    }
}
