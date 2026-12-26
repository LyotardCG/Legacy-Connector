package legacyconnector.v1_12_2.latefixture.table;

import legacyconnector.v1_12_2.net.minecraft.client.gui.inventory.GuiContainer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A 1.12.2 mod that draws over a container's slots (#717). */
@Mixin(GuiContainer.class)
public abstract class TableSlotsMixin {
    @Inject(method = "drawScreen", at = @At(value = "INVOKE",
            target = "Llegacyconnector/v1_12_2/net/minecraft/client/renderer/RenderHelper;disableStandardItemLighting()V", ordinal = 1))
    private void slots$draw(int mouseX, int mouseY, float partialTicks, CallbackInfo ci) {
        System.out.println(mouseX);
    }
}
