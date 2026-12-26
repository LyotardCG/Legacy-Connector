package legacyconnector.v1_12_2.latefixture.table;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.sugar.Cancellable;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.client.gui.GuiEnchantment;
import legacyconnector.v1_12_2.net.minecraft.inventory.ContainerEnchantment;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** What a 1.12.2 mod does to the enchanting table's screen (#717), with the level's field points as the loader rewrites them. */
@Mixin(GuiEnchantment.class)
public abstract class TableGuiMixin {
    private static final String MC = "Llegacyconnector/v1_12_2/net/minecraft/";
    private static final String LEVEL = "mcc$get$experienceLevel(" + MC + "entity/player/EntityPlayer;)I";
    @Shadow
    @Final
    private ContainerEnchantment container;

    @ModifyExpressionValue(method = "drawGuiContainerBackgroundLayer", at = @At(value = "INVOKE", target = LEVEL))
    private int gui$level(int level) {
        return container == null ? 0 : level;
    }

    @ModifyVariable(method = "drawGuiContainerBackgroundLayer", at = @At(value = "LOAD", ordinal = 0), name = "k1")
    private int gui$button(int cost, @Local(argsOnly = true, ordinal = 0) int mouseX, @Local(argsOnly = true, ordinal = 1) int mouseY,
            @Local(name = "l") int button, @Local(name = "i") int i, @Local(name = "j") int j, @Local(name = "i1") int i1, @Local(name = "j1") int j1) {
        return cost + (mouseX + mouseY + button + i + j + i1 + j1 == 0 ? 1 : 0);
    }

    @WrapWithCondition(method = "drawGuiContainerBackgroundLayer", at = @At(value = "INVOKE",
            target = MC + "client/gui/GuiEnchantment;drawTexturedModalRect(IIIIII)V", ordinal = 1))
    private boolean gui$emptyBox(GuiEnchantment self, int x, int y, int u, int v, int width, int height) {
        return v == 185;
    }

    @ModifyVariable(method = "drawScreen", at = @At(value = "LOAD", ordinal = 0), name = "i")
    private int gui$lapis(int lapis) {
        return lapis;
    }

    @ModifyExpressionValue(method = "drawScreen", at = @At(value = "INVOKE", target = LEVEL))
    private int gui$tooltip(int level, @Local(name = "j") int button, @Local(name = "list") List<String> list, @Cancellable CallbackInfo ci) {
        if (button > 2) ci.cancel();
        list.add("cost");
        return level;
    }
}
