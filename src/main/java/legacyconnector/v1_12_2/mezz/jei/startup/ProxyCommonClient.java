package legacyconnector.v1_12_2.mezz.jei.startup;

import java.util.ArrayList;
import java.util.List;

/** JEI 4's (1.12.2) client proxy. Mods read its plugins, starter and textures by reflection to start JEI again after their data changed. */
public class ProxyCommonClient extends ProxyCommon {
    private List<legacyconnector.v1_12_2.mezz.jei.api.IModPlugin> plugins = new ArrayList<>();
    private final JeiStarter starter = new JeiStarter();
    private legacyconnector.v1_12_2.mezz.jei.gui.textures.Textures textures = new legacyconnector.v1_12_2.mezz.jei.gui.textures.Textures();

    /** The plugins the layer made (it keeps the list; this is JEI's view of it). */
    public void mcc$plugins(List<legacyconnector.v1_12_2.mezz.jei.api.IModPlugin> plugins) {
        this.plugins = plugins;
    }

    public JeiStarter mcc$starter() {
        return starter;
    }
}
