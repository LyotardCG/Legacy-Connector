package org.kylepitcock.legacyconnector.client;

import net.minecraftforge.fml.ModContainer;
import net.minecraftforge.client.gui.IConfigScreenFactory;

/**
 * Client entry point for Legacy Connector's own settings: the Config button of the mod list, and the legacy HUD layout (its editor opens from
 * a button on the Options screen and from the config screen).
 */
public final class LegacyConnectorClient {
    private LegacyConnectorClient() {}

    public static void register(ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, (IConfigScreenFactory) (c, parent) -> new LegacyConnectorConfigScreen(parent));
        org.kylepitcock.legacyconnector.client.hud.HudLayout.register();
    }
}
