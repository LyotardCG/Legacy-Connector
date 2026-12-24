package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.gui.components.WidgetTooltipHolder;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import net.minecraft.client.gui.screens.inventory.tooltip.ClientTooltipPositioner;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyTooltipPositioning;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** The tooltip of a translated 1.20.1 widget that overrides {@code createTooltipPositioner} is placed by the override ({@link LegacyTooltipPositioning}). */
@Mixin(WidgetTooltipHolder.class)
public abstract class WidgetTooltipHolderLegacyPositioner1201Mixin {
    @Inject(method = "createTooltipPositioner", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$legacyPositioner(ScreenRectangle rect, boolean hovering, boolean focused, CallbackInfoReturnable<ClientTooltipPositioner> cir) {
        LegacyTooltipPositioning legacy = LegacyTooltipPositioning.RENDERING.get();
        if (legacy == null) return;
        ClientTooltipPositioner own = legacy.createTooltipPositioner();
        if (own != null) cir.setReturnValue(own);
    }
}
