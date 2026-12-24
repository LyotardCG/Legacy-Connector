package org.kylepitcock.legacyconnector.mixin;

import java.util.List;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.AccessibilityOptionsScreen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.Component;
import org.kylepitcock.legacyconnector.v1_16_5.client.ScreenFields1165;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Options a 1.16.5 mod added by writing {@code AccessibilityOptionsScreen.OPTIONS} back ({@link ScreenFields1165#setAccessibilityOptions}) are listed
 * after the screen's own, as 1.16's screen listed the array. Nothing is added while no legacy mod wrote it.
 */
@Mixin(AccessibilityOptionsScreen.class)
public abstract class AccessibilityOptions1165Mixin extends OptionsSubScreen {
    private AccessibilityOptions1165Mixin(Screen lastScreen, Options options, Component title) {
        super(lastScreen, options, title);
    }

    @Inject(method = "addOptions", at = @At("TAIL"), require = 0)
    private void legacyconnector$legacyOptions(CallbackInfo ci) {
        List<AbstractWidget> widgets = ScreenFields1165.accessibilityExtraWidgets(this.options);
        if (!widgets.isEmpty()) this.list.addSmall(widgets);
    }
}
