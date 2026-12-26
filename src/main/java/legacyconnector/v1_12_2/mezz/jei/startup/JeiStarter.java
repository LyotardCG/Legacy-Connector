package legacyconnector.v1_12_2.mezz.jei.startup;

import java.util.List;

/**
 * JEI 4's (1.12.2) start: plugins registered, recipes and ingredients collected, the runtime handed out. The modern JEI does all of that for
 * every plugin at once, so starting again is a restart of the modern JEI, which asks the same plugin objects again.
 */
public class JeiStarter {
    private boolean started;

    public void start(List<legacyconnector.v1_12_2.mezz.jei.api.IModPlugin> plugins, legacyconnector.v1_12_2.mezz.jei.gui.textures.Textures textures) {
        legacyconnector.v1_12_2.mezz.jei.util.ErrorUtil.checkNotNull(plugins, "plugins");
        legacyconnector.v1_12_2.mezz.jei.util.ErrorUtil.checkNotNull(textures, "textures");
        org.kylebeep.legacyconnector.compat.jei.Jei1122Overlay.restart();
    }

    public boolean hasStarted() {
        return started;
    }

    public void mcc$started() {
        started = true;
    }
}
