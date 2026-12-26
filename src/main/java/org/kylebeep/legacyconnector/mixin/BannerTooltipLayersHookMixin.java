package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.item.BannerItem;
import org.kylebeep.legacyconnector.v1_12_2.bridge.CoremodSites1122;
import org.spongepowered.asm.mixin.Mixin;
import org.kylebeep.legacyconnector.mixinplugin.CoremodHook;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Coremod hook site (generic, {@code CoremodSites1122.BANNER_TOOLTIP_LAYERS}): 1.12.2 coremods that raise the banner layer limit change the 6 layers the
 * banner tooltip lists. A no-op without such a hook.
 */
@CoremodHook
@Mixin(BannerItem.class)
public abstract class BannerTooltipLayersHookMixin {
    @ModifyExpressionValue(method = "appendHoverTextFromBannerBlockEntityTag", at = @At(value = "CONSTANT", args = "intValue=6"), require = 0)
    private static int legacyconnector$coremodBannerTooltipLayers(int limit) {
        return CoremodSites1122.BANNER_TOOLTIP_LAYERS.listed() ? CoremodSites1122.bannerTooltipLayers(limit) : limit;
    }
}
