package legacyconnector.v1_6_4.codechicken.lib.lang;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashSet;
import java.util.Set;
import legacyconnector.v1_7_10.cpw.mods.fml.common.registry.LanguageRegistry;
import legacyconnector.v1_7_10.net.minecraft.client.Minecraft;
import legacyconnector.v1_7_10.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_7_10.net.minecraft.util.StatCollector;
import legacyconnector.v1_7_10.net.minecraft.util.StringTranslate;

/** The 1.6.4 library's translations: a mod's language files, their keys put behind the mod's own prefix. */
public class LangUtil {
    public static LangUtil instance = new LangUtil(null);

    public String prefix;

    public LangUtil(String prefix) {
        this.prefix = prefix;
    }

    public static String translateG(String key, Object... format) {
        return instance.translate(key, format);
    }

    public String translate(String key, Object... format) {
        String full = prefix == null || key.startsWith(prefix + ".") ? key : prefix + "." + key;
        String text = LanguageRegistry.instance().getStringLocalization(full);
        if (text.isEmpty()) text = StatCollector.translateToLocal(full);
        if (text.isEmpty()) return full;
        return format.length > 0 ? String.format(text, format) : text;
    }

    public void addLangFile(InputStream resource, String lang) throws IOException {
        StringTranslate.parseLangFile(resource).forEach((key, text) -> LanguageRegistry.instance().addStringLocalization(prefix == null ? key : prefix + "." + key, lang, text));
    }

    public static LangUtil loadLangDir(String domain) {
        return new LangUtil(domain).addLangDir(new ResourceLocation(domain, "lang"));
    }

    /** Reads the folder's files of the game's language and of English. */
    public LangUtil addLangDir(ResourceLocation dir) {
        Set<String> languages = new LinkedHashSet<>();
        languages.add("en_US");
        try {
            languages.add(Minecraft.getMinecraft().getLanguageManager().getCurrentLanguage().getLanguageCode());
        } catch (RuntimeException e) {
            // before the game has read its languages
        }
        for (String lang : languages) {
            try (InputStream in = Minecraft.getMinecraft().getResourceManager()
                    .getResource(new ResourceLocation(dir.getResourceDomain(), dir.getResourcePath() + "/" + lang + ".lang")).getInputStream()) {
                addLangFile(in, lang);
            } catch (IOException | RuntimeException e) {
                // the mod has no file for the language
            }
        }
        return this;
    }
}
