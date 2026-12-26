package org.kylebeep.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.inventory.AnvilMenu;
import org.kylebeep.legacyconnector.v1_7_10.bridge.CoremodSites;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.kylebeep.legacyconnector.mixinplugin.CoremodHook;

/**
 * Coremod hook site (generic, {@code CoremodSites.ANVIL_MAX_COST}): 1.7.10 coremods replaced the 40 levels above which {@code ContainerRepair.updateRepairOutput}
 * refuses a repair. A no-op without such a hook.
 * Not a {@code @ModifyConstant}: only one of those holds per constant, and modern mods that lift the limit need theirs (#720).
 */
@CoremodHook
@Mixin(AnvilMenu.class)
public abstract class AnvilMenuCostHookMixin {
    @ModifyExpressionValue(method = "createResult", at = @At(value = "CONSTANT", args = "intValue=40"), require = 0)
    private int legacyconnector$coremodMaxCost(int cost) {
        return CoremodSites.ANVIL_MAX_COST.listed() ? CoremodSites.anvilMaxCost(cost) : cost;
    }
}
