package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.WidgetTooltipHolder;
import net.minecraft.client.gui.navigation.ScreenRectangle;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyTooltipPositioning;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Names a translated 1.20.1 widget with its own {@code createTooltipPositioner} while its tooltip holder refreshes ({@link LegacyTooltipPositioning}). */
@Mixin(AbstractWidget.class)
public abstract class AbstractWidgetLegacyTooltip1201Mixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/components/WidgetTooltipHolder;refreshTooltipForNextRenderPass(ZZLnet/minecraft/client/gui/navigation/ScreenRectangle;)V"),
            require = 0)
    private void legacyconnector$legacyPositioner(WidgetTooltipHolder holder, boolean hovering, boolean focused, ScreenRectangle rect, Operation<Void> original) {
        if (!((Object) this instanceof LegacyTooltipPositioning legacy)) {
            original.call(holder, hovering, focused, rect);
            return;
        }
        LegacyTooltipPositioning outer = LegacyTooltipPositioning.RENDERING.get();
        LegacyTooltipPositioning.RENDERING.set(legacy);
        try {
            original.call(holder, hovering, focused, rect);
        } finally {
            if (outer == null) LegacyTooltipPositioning.RENDERING.remove();
            else LegacyTooltipPositioning.RENDERING.set(outer);
        }
    }
}
