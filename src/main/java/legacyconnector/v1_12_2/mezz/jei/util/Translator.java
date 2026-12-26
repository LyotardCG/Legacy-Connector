package legacyconnector.v1_12_2.mezz.jei.util;

/** JEI 4 (Minecraft 1.12.2) internals some plugins reach into; here a small working copy. Legacy plugins run on the modern JEI through org.kylebeep.legacyconnector.compat.jei.Jei1122Bridge. */
public final class Translator {
    private Translator() {}

    public static String translateToLocal(String key) {
        return legacyconnector.v1_12_2.net.minecraft.client.resources.I18n.format(key);
    }

    /** Lower case by the rules of the player's language. */
    public static String toLowercaseWithLocale(String string) {
        java.util.Locale locale = java.util.Locale.ENGLISH;
        var minecraft = net.minecraft.client.Minecraft.getInstance();
        if (minecraft != null && minecraft.getLanguageManager() != null) locale = minecraft.getLanguageManager().getJavaLocale();
        return string.toLowerCase(locale);
    }

    public static String translateToLocalFormatted(String key, Object... format) {
        return legacyconnector.v1_12_2.net.minecraft.client.resources.I18n.format(key, format);
    }
}
