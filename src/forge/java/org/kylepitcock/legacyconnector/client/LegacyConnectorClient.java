package org.kylepitcock.legacyconnector.client;

import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.fml.ModLoadingContext;

/**
 * Client entry point for Legacy Connector's own settings: the Config button of the mod list, and the legacy HUD layout (its editor opens from
 * a button on the Options screen and from the config screen). Forge 1.20.1: ConfigScreenFactory instead of IConfigScreenFactory.
 */
public final class LegacyConnectorClient {
    private LegacyConnectorClient() {}

    public static void register() {
        ModLoadingContext.get().registerExtensionPoint(ConfigScreenHandler.ConfigScreenFactory.class,
                () -> new ConfigScreenHandler.ConfigScreenFactory((mc, parent) -> new LegacyConnectorConfigScreen(parent)));
        org.kylepitcock.legacyconnector.client.hud.HudLayout.register();
    }
}
