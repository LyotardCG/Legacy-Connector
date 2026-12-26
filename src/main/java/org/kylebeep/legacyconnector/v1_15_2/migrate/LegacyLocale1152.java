package org.kylebeep.legacyconnector.v1_15_2.migrate;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.locale.Language;
import org.kylebeep.legacyconnector.v1_7_10.bridge.LegacyLang;

/**
 * 1.14/1.15's client {@code Locale}: the loaded translations in a map a mod may add its own to ({@code I18n.locale.storage.put(key, text)}). A text put there is
 * used wherever the loaded languages have none for the key; one that replaces a loaded text is only seen by readers of this object.
 */
public class LegacyLocale1152 {
    final Language language;
    public final Map<String, String> storage;

    public LegacyLocale1152() {
        this(Language.getInstance());
    }

    LegacyLocale1152(Language language) {
        this.language = language;
        this.storage = new Texts(language.getLanguageData());
    }

    /** 1.14/1.15's {@code Language.storage}: the loaded texts, where a mod's own are added as in the client's map ({@link #storage}). */
    public static Map<String, String> storageOf(Language language) {
        return new LegacyLocale1152(language).storage;
    }

    public String get(String key, Object[] arguments) {
        String text = getOrDefault(key);
        try {
            return String.format(text, arguments);
        } catch (java.util.IllegalFormatException e) {
            return "Format error: " + text;
        }
    }

    private String getOrDefault(String key) {
        String text = storage.get(key);
        return text != null ? text : language.getOrDefault(key);
    }

    public boolean has(String key) {
        return storage.containsKey(key) || language.has(key);
    }

    private static final class Texts extends HashMap<String, String> {
        private static final long serialVersionUID = 1L;

        Texts(Map<String, String> loaded) {
            super(loaded);   // copies through putVal: only the mod's own puts reach the overrides
        }

        @Override
        public String put(String key, String text) {
            if (key != null && text != null) LegacyLang.fallbackText(key, text);
            return super.put(key, text);
        }

        @Override
        public void putAll(Map<? extends String, ? extends String> texts) {
            texts.forEach(this::put);
        }

        @Override
        public String putIfAbsent(String key, String text) {
            String old = get(key);
            return old != null ? old : put(key, text);
        }
    }
}
