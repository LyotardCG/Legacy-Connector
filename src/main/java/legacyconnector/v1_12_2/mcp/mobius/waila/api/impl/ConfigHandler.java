package legacyconnector.v1_12_2.mcp.mobius.waila.api.impl;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import legacyconnector.v1_12_2.mcp.mobius.waila.api.IWailaConfigHandler;
import legacyconnector.v1_12_2.mcp.mobius.waila.utils.Constants;

/**
 * Waila's config handler (mods add their tooltip options to it and read them back). The "modules" category is the registrar's option table; the
 * other categories are Waila's own settings, at the values its fresh config file had. Waila wrote every change to that file; here a change lasts
 * until the game ends, because the file has no screen any more: a mod that hides the tooltip for a moment and never gets to show it again would
 * leave it off for good.
 */
public class ConfigHandler implements IWailaConfigHandler {
    private static final ConfigHandler INSTANCE = new ConfigHandler();
    private final Map<String, String> settings = new ConcurrentHashMap<>();

    public ConfigHandler() {
        setConfig("general", Constants.CFG_WAILA_SHOW, true);
        setConfig("general", Constants.CFG_WAILA_MODE, true);
        setConfig("general", Constants.CFG_WAILA_LIQUID, false);
        setConfig("general", Constants.CFG_WAILA_METADATA, false);
        setConfig("general", Constants.CFG_WAILA_KEYBIND, true);
        setConfig("general", Constants.CFG_WAILA_NEWFILTERS, true);
        setConfig("general", Constants.CFG_WAILA_HIDEFROMLIST, true);
        setConfig("general", Constants.CFG_WAILA_HIDEFROMDEBUG, false);
        setConfig("general", Constants.CFG_WAILA_SHOWITEM, true);
        setConfig("general", Constants.CFG_WAILA_TTS, false);
    }

    private static boolean modules(String category) {
        return Constants.CATEGORY_MODULES.equals(category);
    }

    private String setting(String category, String key) {
        return settings.get(category + "." + key);
    }

    public boolean getConfig(String category, String key, boolean defaultValue) {
        if (modules(category)) return getConfig(key, defaultValue);
        String value = setting(category, key);
        // Forge's property: only "true" and "false" are values of a switch
        return "true".equalsIgnoreCase(value) || !"false".equalsIgnoreCase(value) && defaultValue;
    }

    public void setConfig(String category, String key, boolean state) {
        if (modules(category)) ModuleRegistrar.instance().mcc$setConfig(key, state);
        else settings.put(category + "." + key, String.valueOf(state));
    }

    public String getConfig(String category, String key, String defaultValue) {
        String value = setting(category, key);
        return value == null ? defaultValue : value;
    }

    public void setConfig(String category, String key, String value) {
        settings.put(category + "." + key, String.valueOf(value));
    }

    public int getConfig(String category, String key, int defaultValue) {
        String value = setting(category, key);
        try {
            return value == null ? defaultValue : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return defaultValue;
        }
    }

    public void setConfig(String category, String key, int state) {
        settings.put(category + "." + key, String.valueOf(state));
    }

    /** Whether the tooltip is drawn: Jade's is held back while this is off. */
    public boolean showTooltip() {
        return getConfig("general", Constants.CFG_WAILA_SHOW, true);
    }

    public boolean hideFromList() {
        return getConfig("general", Constants.CFG_WAILA_HIDEFROMLIST, true);
    }

    public boolean hideFromDebug() {
        return getConfig("general", Constants.CFG_WAILA_HIDEFROMDEBUG, true);
    }

    public boolean showItem() {
        return getConfig("general", Constants.CFG_WAILA_SHOWITEM, true);
    }

    public static ConfigHandler instance() {
        return INSTANCE;
    }

    public void addModule(String modName, HashMap<String, String> options) {
        if (options != null) options.forEach((key, text) -> ModuleRegistrar.instance().addConfig(modName, key, text));
    }

    public void addConfig(String modName, String key, String name) {
        ModuleRegistrar.instance().addConfig(modName, key, name);
    }

    public void addConfig(String modName, String key, String name, boolean defaultValue) {
        ModuleRegistrar.instance().addConfig(modName, key, name, defaultValue);
    }

    public void setConfig(String key, boolean state) {
        ModuleRegistrar.instance().mcc$setConfig(key, state);
    }

    @Override
    public Set<String> getModuleNames() {
        return ModuleRegistrar.instance().getModuleNames();
    }

    @Override
    public HashMap<String, String> getConfigKeys(String module) {
        return ModuleRegistrar.instance().getConfigKeys(module);
    }

    @Override
    public boolean getConfig(String key, boolean defaultValue) {
        return ModuleRegistrar.instance().getConfig(key, defaultValue);
    }

    @Override
    public boolean getConfig(String key) {
        return ModuleRegistrar.instance().getConfig(key);
    }
}
