package org.kylebeep.legacyconnector.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.world.item.ItemStack;
import org.kylebeep.legacyconnector.v1_16_5.migrate.ItemTooltip1165;
import org.spongepowered.asm.mixin.Mixin;

/**
 * {@code Screen.renderTooltip(pose, stack, x, y)} of 1.16.5 to 1.19.4, put back for the mixins that hook it ({@code E} row of {@code mixin-targets.tsv};
 * asked by {@link ScreenItemTooltipLegacy1165Mixin}). Applied before mods' mixins.
 */
@Mixin(value = Screen.class, priority = 100)
public abstract class ScreenItemTooltipPutBackLegacy1165Mixin implements ItemTooltip1165.Drawn {
    protected void renderTooltip(PoseStack pose, ItemStack stack, int x, int y) {
        ItemTooltip1165.body((Screen) (Object) this, pose, stack, x, y);
    }

    @Override
    public void legacyconnector$itemTooltip1165(PoseStack pose, ItemStack stack, int x, int y) {
        this.renderTooltip(pose, stack, x, y);
    }
}
