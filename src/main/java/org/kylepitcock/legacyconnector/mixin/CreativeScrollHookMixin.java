package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import org.kylepitcock.legacyconnector.mixinplugin.CoremodHook;
import org.kylepitcock.legacyconnector.v1_7_10.bridge.CoremodSitesClientGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Coremod hook site (generic, {@code CoremodSitesClientGui.CREATIVE_SCROLL}): 1.7.10 coremods passed the creative inventory's mouse wheel turn through a
 * hook before the item list scrolled; here the vertical scroll that 1.21's {@code mouseScrolled} gets. A no-op without such a hook. Client only.
 */
@CoremodHook
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeScrollHookMixin {
    @ModifyVariable(method = "mouseScrolled", at = @At("HEAD"), argsOnly = true, ordinal = 2, require = 0)
    private double legacyconnector$coremodCreativeScroll(double scrollY) {
        return CoremodSitesClientGui.CREATIVE_SCROLL.listed() ? CoremodSitesClientGui.creativeScroll((CreativeModeInventoryScreen) (Object) this, scrollY) : scrollY;
    }
}
