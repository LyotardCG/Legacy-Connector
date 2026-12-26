package legacyconnector.v1_7_10.codechicken.nei;

import java.util.HashMap;
import java.util.Map;
import legacyconnector.v1_7_10.codechicken.lib.config.ConfigFile;
import legacyconnector.v1_7_10.codechicken.lib.config.ConfigTag;
import legacyconnector.v1_7_10.codechicken.lib.config.ConfigTagParent;
import legacyconnector.v1_7_10.codechicken.nei.config.ConfigSet;
import legacyconnector.v1_7_10.codechicken.nei.config.OptionList;

/** NEI's client settings: the key bindings mods registered (the layer's JEI bridge owns the overlay, so NEI itself reports hidden). */
public class NEIClientConfig {
    /** NEI's logger (GTNH's NEI keeps one here; its addons log through it). */
    public static final org.apache.logging.log4j.Logger logger = org.apache.logging.log4j.LogManager.getLogger("NotEnoughItems");

    public static final Map<String, Integer> keyBindings = new HashMap<>();

    static {
        // NEI's own defaults (LWJGL 2 key codes R and U): recipe handlers compare the key a recipe page gets with these to open the
        // recipes or uses of what is under the mouse (Thermal Expansion's tanks)
        keyBindings.put("gui.recipe", 19);
        keyBindings.put("gui.usage", 22);
        keyBindings.put("gui.search", 33); // F
    }

    public static int getKeyBinding(String name) {
        return keyBindings.getOrDefault(name, 0);
    }

    public static void addKeyBinding(String name, int defaultKey) {
        keyBindings.putIfAbsent(name, defaultKey);
    }

    /** NEI's settings: {@code config/NEI/client.cfg} and {@code saves/NEI/client.dat} of the game folder. Mods keep settings of their own in it. */
    public static ConfigSet global = openGlobal();
    /**
     * NEI's settings of the open world, which override the global ones. Nothing here has settings by world (the recipe viewers keep none and there
     * is no options screen to make one), so this is the global set and never null, where NEI's was null outside a world.
     */
    public static ConfigSet world = global;

    static {
        // NEI's defaults of the settings the classes here read
        global.config.getTag("inventory.searchmode").getIntValue(1);
        global.config.getTag("inventory.layoutstyle").getIntValue(0);
        OptionList.setOptionList(new OptionList("nei.options") {
            @Override
            public ConfigSet globalConfigSet() {
                return global;
            }

            @Override
            public ConfigSet worldConfigSet() {
                return world;
            }

            @Override
            public OptionList configBase() {
                return this;
            }
        });
    }

    private static ConfigSet openGlobal() {
        java.nio.file.Path game = null;
        try {
            game = net.minecraftforge.fml.loading.FMLPaths.GAMEDIR.get();
        } catch (RuntimeException | LinkageError e) {
            // no game folder (a test)
        }
        if (game != null) {
            try {
                return new ConfigSet(game.resolve("saves/NEI/client.dat").toFile(), new ConfigFile(game.resolve("config/NEI/client.cfg").toFile()));
            } catch (RuntimeException e) {
                logger.error("Could not open NEI's settings, they are not kept", e);
            }
        }
        return new ConfigSet(null, new ConfigTagParent() {
            @Override
            public void saveConfig() {
            }

            @Override
            public String getNameQualifier() {
                return "";
            }
        });
    }

    /** The page mods add their options to ({@code API.addOption}). */
    public static OptionList getOptionList() {
        return OptionList.getOptionList("nei.options");
    }

    /** The tag of a setting, made when there is none. */
    public static ConfigTag getSetting(String name) {
        synchronized (global) {
            return global.config.getTag(name);
        }
    }

    /** The value of a setting, null when it has none (NEI threw for the settings nobody had given a default). */
    private static String value(String name) {
        synchronized (global) {
            ConfigTag tag = global.config.getTag(name, false);
            return tag == null ? null : tag.value;
        }
    }

    public static int getLayoutStyle() {
        return getIntSetting("inventory.layoutstyle");
    }

    /** How many items NEI's panel handed out by a click, 0 for a whole stack. For this session: the viewers have an amount of their own. */
    private static volatile int itemQuantity;
    private static volatile String searchExpression = "";

    public static int getItemQuantity() {
        return itemQuantity;
    }

    static void mcc$itemQuantity(int quantity) {
        itemQuantity = quantity;
    }

    /** The text last searched for through NEI. The recipe viewer keeps its search text itself, NEI's world file is not written. */
    public static String getSearchExpression() {
        return searchExpression;
    }

    public static void setSearchExpression(String expression) {
        searchExpression = expression;
    }

    public static boolean getBooleanSetting(String name) {
        return "true".equalsIgnoreCase(value(name)) || "yes".equalsIgnoreCase(value(name));
    }

    public static void setBooleanSetting(String name, boolean value) {
        synchronized (global) {
            getSetting(name).setBooleanValue(value);
        }
    }

    public static int getIntSetting(String name) {
        try {
            String value = value(name);
            return value == null ? 0 : Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public static void setIntSetting(String name, int value) {
        synchronized (global) {
            getSetting(name).setIntValue(value);
        }
    }

    public static boolean isHidden() {
        return true;
    }

    public static boolean isEnabled() {
        return false;
    }

    public static boolean canCheatItem(legacyconnector.v1_7_10.net.minecraft.item.ItemStack stack) {
        return false;
    }

    public static boolean hasSMPCounterPart() {
        return false;
    }
}
