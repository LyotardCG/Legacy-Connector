package org.kylepitcock.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.PageButton;
import net.minecraft.resources.ResourceLocation;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.LegacyShaderTexture1201;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 1.20.1's page button bound the book texture and drew its arrow from it (23 x 13 at u 0 or 23 when highlighted, v 192 forward or 205 back); a mod's
 * injector after the bind (moved by an {@code S} row to just before 1.21.1's {@code blitSprite} in {@code renderWidget}) could bind another book look.
 * 1.21.1 draws a sprite of the GUI atlas instead: when legacy code bound a texture since {@code renderWidget} began
 * ({@link LegacyShaderTexture1201}), the arrow is drawn from that texture at the 1.20.1 place; otherwise the sprite is drawn.
 */
@Mixin(PageButton.class)
public abstract class PageButtonTextureLegacy1201Mixin {
    @Shadow
    @Final
    private boolean isForward;

    @Unique
    private int legacyconnector$texMark;

    @Inject(method = "renderWidget", at = @At("HEAD"))
    private void legacyconnector$markTexture(GuiGraphics graphics, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        this.legacyconnector$texMark = LegacyShaderTexture1201.mark();
    }

    @WrapOperation(method = "renderWidget", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/gui/GuiGraphics;blitSprite(Lnet/minecraft/resources/ResourceLocation;IIII)V"))
    private void legacyconnector$legacyTexture(GuiGraphics graphics, ResourceLocation sprite, int x, int y, int width, int height,
            Operation<Void> original) {
        ResourceLocation bound = LegacyShaderTexture1201.since(this.legacyconnector$texMark);
        if (bound == null) {
            original.call(graphics, sprite, x, y, width, height);
            return;
        }
        int u = ((PageButton) (Object) this).isHoveredOrFocused() ? 23 : 0;
        int v = this.isForward ? 192 : 205;
        graphics.blit(bound, x, y, u, v, 23, 13);
    }
}
