package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.gui.screens.inventory.AnvilScreen;
import org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.kylebeep.legacyconnector.mixinplugin.CoremodHook;

/**
 * Coremod hook site (generic, {@code CoremodSites.ANVIL_MAX_COST}): the "Too Expensive!" limit of the anvil screen ({@code GuiRepair}), which 1.7.10 coremods
 * replaced together with the container's. A no-op without such a hook.
 * Not a {@code @ModifyConstant}: only one of those holds per constant, and modern mods that lift the limit need theirs (#720).
 */
@CoremodHook
@Mixin(AnvilScreen.class)
public abstract class AnvilScreenCostHookMixin {
    @ModifyExpressionValue(method = "renderLabels", at = @At(value = "CONSTANT", args = "intValue=40"), require = 0)
    private int legacyconnector$coremodMaxCost(int cost) {
        return CoremodSites.ANVIL_MAX_COST.listed() ? CoremodSites.anvilMaxCost(cost) : cost;
    }
}
