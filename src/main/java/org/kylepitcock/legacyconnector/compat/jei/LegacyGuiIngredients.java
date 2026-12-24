package org.kylepitcock.legacyconnector.compat.jei;

import java.util.Optional;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import mezz.jei.api.gui.builder.IClickableIngredientFactory;
import mezz.jei.api.forge.ForgeTypes;
import mezz.jei.api.runtime.IClickableIngredient;
import net.minecraft.client.renderer.Rect2i;
import org.kylepitcock.legacyconnector.compat.cofh.CofhGuiTanks;

/**
 * What a legacy screen shows under the mouse besides its slots, as an ingredient JEI can look up (R and U, click): an item an NEI object handler
 * names for that spot, and the fluid of a gauge the GUI draws. Slots are JEI's own business.
 */
final class LegacyGuiIngredients {
    private LegacyGuiIngredients() {}

    /** The 1.12.2 counterpart: only the fluid gauges (there is no NEI there). */
    static Optional<IClickableIngredient<?>> under1122(IClickableIngredientFactory factory, legacyconnector.v1_12_2.net.minecraft.client.gui.inventory.GuiContainer legacy,
            int guiLeft, int guiTop, double mouseX, double mouseY) {
        if (legacy == null) return Optional.empty();
        int mx = (int) Math.floor(mouseX), my = (int) Math.floor(mouseY);
        try {
            for (var gauge : CofhGuiTanks.gauges1122(legacy)) {
                Rect2i area = new Rect2i(guiLeft + gauge.x(), guiTop + gauge.y(), gauge.width(), gauge.height());
                if (!area.contains(mx, my)) continue;
                var built = factory.createBuilder(ForgeTypes.FLUID_STACK, gauge.fluid()).buildWithArea(area);
                if (built.isPresent()) return Optional.of(built.get());
            }
        } catch (RuntimeException | LinkageError e) {
            // a gauge that fails answers nothing
        }
        return Optional.empty();
    }

    static Optional<IClickableIngredient<?>> under(IClickableIngredientFactory factory, GuiContainer legacy, int guiLeft, int guiTop, double mouseX, double mouseY) {
        if (legacy == null) return Optional.empty();
        int mx = (int) Math.floor(mouseX), my = (int) Math.floor(mouseY);
        try {
            for (var gauge : CofhGuiTanks.gauges(legacy)) {
                Rect2i area = new Rect2i(guiLeft + gauge.x(), guiTop + gauge.y(), gauge.width(), gauge.height());
                if (!area.contains(mx, my)) continue;
                var built = factory.createBuilder(ForgeTypes.FLUID_STACK, gauge.fluid()).buildWithArea(area);
                if (built.isPresent()) return Optional.of(built.get());
            }
            for (var handler : legacyconnector.v1_7_10.codechicken.nei.forge.GuiContainerManager.objectHandlers) {
                legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack = handler.getStackUnderMouse(legacy, mx - guiLeft, my - guiTop);
                if (stack == null) continue;
                var modern = legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$toModern(stack);
                if (modern.isEmpty()) continue;
                var built = factory.createBuilder(modern).buildWithArea(new Rect2i(mx - 8, my - 8, 16, 16));
                if (built.isPresent()) return Optional.of(built.get());
            }
        } catch (RuntimeException | LinkageError e) {
            // a handler that fails answers nothing
        }
        return Optional.empty();
    }
}
