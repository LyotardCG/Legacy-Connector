package org.kylebeep.legacyconnector.compat.nei;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import legacyconnector.v1_7_10.codechicken.lib.gui.GuiDraw;
import legacyconnector.v1_7_10.codechicken.nei.recipe.TemplateRecipeHandler.RecipeTransferRectHandler;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;

/** The hosting screen's side of NEI's transfer areas (the arrow of a machine GUI that opens its recipes). A failing one is logged once and left alone. */
public final class TransferAreas {
    private static final RecipeTransferRectHandler HANDLER = new RecipeTransferRectHandler();
    private static final java.util.Set<Class<?>> FAILED = java.util.concurrent.ConcurrentHashMap.newKeySet();

    private TransferAreas() {
    }

    /** Whether a handler put areas on the GUI. */
    public static boolean has(GuiContainer gui) {
        return gui != null && !FAILED.contains(gui.getClass()) && HANDLER.canHandle(gui);
    }

    /** True when the click opened recipes or uses: neither the buttons nor the slots see it then. */
    public static boolean click(GuiContainer gui, int x, int y, int button) {
        return has(gui) && guarded(gui, false, () -> GuiDraw.mcc$withMousePosition(new Point(x, y), () -> HANDLER.mouseClicked(gui, x, y, button)));
    }

    public static boolean key(GuiContainer gui, int legacyKey) {
        return legacyKey != 0 && has(gui) && guarded(gui, false, () -> HANDLER.lastKeyTyped(gui, (char) 0, legacyKey));
    }

    public static List<String> tooltip(GuiContainer gui, int x, int y) {
        if (!has(gui)) return List.of();
        return guarded(gui, List.of(), () -> GuiDraw.mcc$withMousePosition(new Point(x, y), () -> HANDLER.handleTooltip(gui, x, y, new ArrayList<>())));
    }

    private static <T> T guarded(GuiContainer gui, T otherwise, Supplier<T> call) {
        try {
            return call.get();
        } catch (RuntimeException | LinkageError e) {
            if (FAILED.add(gui.getClass())) {
                org.slf4j.LoggerFactory.getLogger("LegacyConnector/NEI").warn("The recipe areas of {} failed", gui.getClass().getName(), e);
            }
            return otherwise;
        }
    }
}
