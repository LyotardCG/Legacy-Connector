package org.kylebeep.legacyconnector.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import org.kylebeep.legacyconnector.core.client.ContainerBackgrounds;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Tells {@link ContainerBackgrounds} that a container screen has drawn the dark background behind itself (NeoForge posts no event there). */
@Mixin(AbstractContainerScreen.class)
public abstract class ContainerScreenBackgroundEventMixin {
    @Inject(method = "renderBackground(Lnet/minecraft/client/gui/GuiGraphics;IIF)V", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
            target = "Lnet/minecraft/client/gui/screens/inventory/AbstractContainerScreen;renderTransparentBackground(Lnet/minecraft/client/gui/GuiGraphics;)V"),
            require = 0)
    private void legacyconnector$backgroundDrawn(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        ContainerBackgrounds.drawn((Screen) (Object) this, graphics);
    }
}
