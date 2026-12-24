package org.kylepitcock.legacyconnector.mixin;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.kylepitcock.legacyconnector.v1_20_1.migrate.MenuBackgrounds1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The tile a 1.20.1 mod wrote into {@code CreateWorldScreen.LIGHT_DIRT_BACKGROUND} (a menu theme): 1.20.1 filled the whole world creation screen with it,
 * tiled at 32 and undarkened, where 1.21.1 draws its tab header strip and the menu background. Nothing written, or a world loaded: the game's own.
 */
@Mixin(CreateWorldScreen.class)
public abstract class CreateWorldBackground1201Mixin extends Screen {
    private CreateWorldBackground1201Mixin(Component title) {
        super(title);
    }

    @Inject(method = "renderMenuBackground(Lnet/minecraft/client/gui/GuiGraphics;)V", at = @At("HEAD"), cancellable = true, require = 0)
    private void legacyconnector$lightDirt(GuiGraphics graphics, CallbackInfo ci) {
        ResourceLocation tile = MenuBackgrounds1201.writtenLightDirt();
        if (tile == null || minecraft == null || minecraft.level != null) return;
        graphics.blit(tile, 0, 0, 0, 0.0F, 0.0F, width, height, 32, 32);
        ci.cancel();
    }
}
