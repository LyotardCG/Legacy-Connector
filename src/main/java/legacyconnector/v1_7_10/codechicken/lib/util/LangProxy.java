package legacyconnector.v1_7_10.codechicken.lib.util;

import legacyconnector.v1_7_10.net.minecraft.util.StatCollector;

/** Translates the keys below a prefix. */
public class LangProxy {
    /** The prefix with its dot. */
    public final String namespace;

    public LangProxy(String namespace) {
        this.namespace = namespace + ".";
    }

    public String translate(String key) {
        return StatCollector.translateToLocal(namespace + key);
    }

    public String format(String key, Object... params) {
        return StatCollector.translateToLocalFormatted(namespace + key, params);
    }
}
