package org.kylebeep.legacyconnector.fabric.v1_20_1;

import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import org.kylebeep.legacyconnector.v1_20_1.migrate.ClientCompat;

/** {@code ScreenRegistry} of Fabric API 0.92, deprecated there and gone in 1.21.1: which screen a menu opens. Its factory is vanilla's under another name. */
public final class LegacyScreenRegistry {
    private LegacyScreenRegistry() {}

    public static void register(MenuType<? extends AbstractContainerMenu> type, MenuScreens.ScreenConstructor<?, ?> factory) {
        ClientCompat.registerMenuScreen(type, factory);
    }
}
