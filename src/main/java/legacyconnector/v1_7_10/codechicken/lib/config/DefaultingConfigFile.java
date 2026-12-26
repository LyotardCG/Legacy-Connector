package legacyconnector.v1_7_10.codechicken.lib.config;

import java.io.File;

/** A config file that is only read when it is there and never made (read from CodeChickenLib 1.7.10-1.1.3.140). */
public class DefaultingConfigFile extends ConfigFile {
    public DefaultingConfigFile(File file) {
        if (file.exists()) load(file);
    }

    @Override
    public void saveConfig() {
        if (file != null) super.saveConfig();
    }
}
