package legacyconnector.v1_12_2.net.minecraftforge.fml.common.registry;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.zip.ZipFile;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.FMLCommonHandler;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.Loader;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.ModContainer;

/**
 * FML's table of the mods' own translations (up to 1.8.9; {@code I18n} took over): the {@code .lang} files of the mods' jars and what mods add in code. A
 * key the asked language does not have is an empty string, English is no fallback. The files are read when the table is first asked, not while loading.
 */
public class LanguageRegistry {
    private static final LanguageRegistry INSTANCE = new LanguageRegistry();
    private static final Pattern LANG_FILE = Pattern.compile("assets/(.*)/lang/(?:.+/|)([\\w_-]+).lang");
    /** 1.8's {@code StringTranslate}: %d and %1$d become %s and %1$s. */
    private static final Pattern NUMBER = Pattern.compile("%(\\d+\\$)?[\\d\\.]*[df]");

    /** By language, in lower case: 1.8 wrote {@code en_US}, the game says {@code en_us} now. */
    private final Map<String, Properties> modLanguageData = new ConcurrentHashMap<>();
    private boolean mcc$filesRead;

    public static LanguageRegistry instance() {
        return INSTANCE;
    }

    private Properties mcc$table(String lang) {
        return modLanguageData.computeIfAbsent(String.valueOf(lang).toLowerCase(Locale.ROOT), l -> new Properties());
    }

    public String getStringLocalization(String key) {
        return getStringLocalization(key, FMLCommonHandler.instance().getCurrentLanguage());
    }

    public String getStringLocalization(String key, String lang) {
        mcc$readFiles();
        Properties table = lang == null ? null : modLanguageData.get(lang.toLowerCase(Locale.ROOT));
        String value = table == null ? null : table.getProperty(key);
        return value == null ? "" : value;
    }

    @Deprecated
    public void addStringLocalization(String key, String value) {
        addStringLocalization(key, "en_US", value);
    }

    @Deprecated
    public void addStringLocalization(String key, String lang, String value) {
        mcc$table(lang).put(key, value);
        org.kylebeep.legacyconnector.core.pack.GeneratedTranslations.put(lang, key, value);
    }

    public void injectLanguage(String language, HashMap<String, String> parsedLangFile) {
        mcc$table(language).putAll(parsedLangFile);
    }

    /** What a mod added in code stays: it did so after FML had read the files. */
    private synchronized void mcc$readFiles() {
        if (mcc$filesRead) return;
        mcc$filesRead = true;
        Map<String, Map<String, String>> files = new HashMap<>();
        for (ModContainer mod : Loader.instance().getActiveModList()) {
            File source = mod.getSource();
            if (source != null && source.isFile()) mcc$readJar(source, files);
        }
        files.forEach((lang, table) -> table.forEach(mcc$table(lang)::putIfAbsent));
    }

    /** The {@code .lang} files of a jar by language in lower case; a later one of the same language wins, as in FML. */
    static void mcc$readJar(File jar, Map<String, Map<String, String>> into) {
        try (ZipFile zip = new ZipFile(jar)) {
            for (var entry : java.util.Collections.list(zip.entries())) {
                Matcher m = LANG_FILE.matcher(entry.getName());
                if (!m.matches()) continue;
                try (InputStream in = zip.getInputStream(entry)) {
                    into.computeIfAbsent(m.group(2).toLowerCase(Locale.ROOT), l -> new HashMap<>()).putAll(mcc$parse(in));
                }
            }
        } catch (IOException e) {
            // no jar, no translations: as FML
        }
    }

    static Map<String, String> mcc$parse(InputStream in) throws IOException {
        Map<String, String> out = new HashMap<>();
        BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
        for (String line; (line = reader.readLine()) != null; ) {
            if (line.isEmpty() || line.charAt(0) == '#') continue;
            int at = line.indexOf('=');
            if (at >= 0) out.put(line.substring(0, at), NUMBER.matcher(line.substring(at + 1)).replaceAll("%$1s"));
        }
        return out;
    }
}
