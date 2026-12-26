package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.gui.components.events.GuiEventListener;
import org.kylebeep.legacyconnector.v1_19_2.migrate.Focus1192;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Up to 1.19.2 the keyboard moved the focus through {@code AbstractWidget.changeFocus}, which told the widget ({@code onFocusedChanged}); a click did not.
 * 1.21.1 moves it along a focus path, whose last step is the widget ({@link Focus1192#focusMoved}).
 */
@Mixin(targets = "net.minecraft.client.gui.ComponentPath$Leaf")
public abstract class FocusPathLegacy1192Mixin {
    @Shadow @Final private GuiEventListener component;

    @Inject(method = "applyFocus", at = @At("TAIL"), require = 0)
    private void legacyconnector$focusMoved(boolean focused, CallbackInfo ci) {
        Focus1192.focusMoved(component, focused);
    }
}
