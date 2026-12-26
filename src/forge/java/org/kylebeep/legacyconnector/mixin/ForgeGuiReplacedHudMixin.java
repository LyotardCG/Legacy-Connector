package org.kylebeep.legacyconnector.mixin;

import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.client.gui.overlay.NamedGuiOverlay;
import org.kylebeep.legacyconnector.v1_12_2.client.Hud1122;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * A 1.12.2 or 1.8.9 mod's own HUD in place of the game's (see {@link Hud1122#drawLayers}): between the events around the HUD, which other mods draw in, and
 * with the overlays other mods registered. Nothing changes while no mod has put one in. Forge 1.20.1's form of {@code GuiLayerManagerReplacedHudMixin}.
 */
@Mixin(ForgeGui.class)
public abstract class ForgeGuiReplacedHudMixin {
    @WrapOperation(method = "render", at = @At(value = "INVOKE", remap = false, target = "Lcom/google/common/collect/ImmutableList;forEach(Ljava/util/function/Consumer;)V"), require = 0)
    private void legacyconnector$ownHud(ImmutableList<NamedGuiOverlay> overlays, Consumer<NamedGuiOverlay> draw, Operation<Void> original,
            @Local(argsOnly = true) GuiGraphics graphics, @Local(argsOnly = true) float partialTick) {
        Hud1122.drawLayers(graphics, partialTick, () -> original.call(overlays, draw));
    }

    @WrapOperation(method = "lambda$render$0", remap = false, at = @At(value = "INVOKE", remap = false,
            target = "Lnet/minecraftforge/client/gui/overlay/IGuiOverlay;render(Lnet/minecraftforge/client/gui/overlay/ForgeGui;Lnet/minecraft/client/gui/GuiGraphics;FII)V"), require = 0)
    private void legacyconnector$leftOut(IGuiOverlay body, ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height, Operation<Void> original,
            @Local(argsOnly = true) NamedGuiOverlay layer) {
        if (!Hud1122.leavesOut(layer.id())) original.call(body, gui, graphics, partialTick, width, height);
    }
}
