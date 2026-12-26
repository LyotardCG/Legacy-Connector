package legacyconnector.v1_12_2.mezz.jei.config;

/**
 * JEI 4's (1.12.2) settings mods ask for. They are the modern JEI's own: its overlay, cheat and edit mode switches, its search text and its
 * mod name format.
 */
public final class Config {
    public enum SearchMode {
        ENABLED, REQUIRE_PREFIX, DISABLED
    }

    private static final String MOD_NAME_FORMAT_CODE = "%MODNAME%";

    private Config() {
    }

    /** Whether the list is switched on; always, while its key is not bound to anything (nothing could switch it on again). */
    public static boolean isOverlayEnabled() {
        return org.kylebeep.legacyconnector.compat.jei.Jei1122Overlay.toggle("isOverlayEnabled", true) || KeyBindings.toggleOverlay.getKeyCode() == 0;
    }

    public static void toggleOverlayEnabled() {
        org.kylebeep.legacyconnector.compat.jei.Jei1122Overlay.switchToggle("toggleOverlayEnabled");
    }

    public static boolean isBookmarkOverlayEnabled() {
        return isOverlayEnabled() && org.kylebeep.legacyconnector.compat.jei.Jei1122Overlay.toggle("isBookmarkOverlayEnabled", true);
    }

    public static boolean isCheatItemsEnabled() {
        return org.kylebeep.legacyconnector.compat.jei.Jei1122Overlay.toggle("isCheatItemsEnabled", false);
    }

    public static boolean isEditModeEnabled() {
        return org.kylebeep.legacyconnector.compat.jei.Jei1122Overlay.toggle("isEditModeEnabled", false);
    }

    /** JEI 4's own debugging output, off unless its developers switched it on. */
    public static boolean isDebugModeEnabled() {
        return false;
    }

    /** The formatting codes before a mod's name, or a text with {@code %MODNAME%} in its place; empty when tooltips show no mod name. */
    public static String getModNameFormat() {
        String sample = org.kylebeep.legacyconnector.compat.jei.Jei1122Overlay.formattedModName(MOD_NAME_FORMAT_CODE);
        if (sample == null) return "";
        return sample.endsWith(MOD_NAME_FORMAT_CODE) ? sample.substring(0, sample.length() - MOD_NAME_FORMAT_CODE.length()) : sample;
    }

    public static String getFilterText() {
        return org.kylebeep.legacyconnector.compat.jei.Jei1122Overlay.filterText();
    }

    /** Whether the search text changed. */
    public static boolean setFilterText(String filterText) {
        if (getFilterText().equals(filterText)) return false;
        org.kylebeep.legacyconnector.compat.jei.Jei1122Overlay.filterText(filterText);
        return true;
    }

    // JEI 4's search settings at their defaults; the modern JEI searches its own list by its own settings
    public static SearchMode getModNameSearchMode() {
        return SearchMode.REQUIRE_PREFIX;
    }

    public static SearchMode getTooltipSearchMode() {
        return SearchMode.ENABLED;
    }

    public static SearchMode getOreDictSearchMode() {
        return SearchMode.DISABLED;
    }

    public static SearchMode getCreativeTabSearchMode() {
        return SearchMode.DISABLED;
    }

    public static SearchMode getColorSearchMode() {
        return SearchMode.DISABLED;
    }

    public static SearchMode getResourceIdSearchMode() {
        return SearchMode.DISABLED;
    }
}
