package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.SortedSet;
import java.util.TreeSet;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.client.resources.language.LanguageInfo;
import net.minecraft.client.resources.language.LanguageManager;
import net.minecraft.client.resources.metadata.language.LanguageMetadataSection;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * The language API Minecraft kept from 1.16 through 1.19.2 ({@code forward/1.19.2/mc-calls.tsv}, stage C). 1.19.3 lists languages by code and the
 * {@code LanguageInfo} record no longer carries it ({@link ClientMisc1192#getCode} finds it again); each helper answers what 1.19.2 answered.
 */
public final class Languages1192 {
    private Languages1192() {}

    /**
     * {@code LanguageManager.getLanguages()}: a sorted set of the languages. 1.19.2's {@code LanguageInfo} sorted by its code; the 1.19.3 record has no
     * order of its own, so the set orders by the code each info is listed under.
     */
    public static SortedSet<LanguageInfo> languages(LanguageManager manager) {
        Map<LanguageInfo, String> codes = new IdentityHashMap<>();
        for (Map.Entry<String, LanguageInfo> e : manager.getLanguages().entrySet()) codes.put(e.getValue(), e.getKey());
        TreeSet<LanguageInfo> set = new TreeSet<>((a, b) -> codeOf(codes, a).compareTo(codeOf(codes, b)));
        set.addAll(manager.getLanguages().values());
        return set;
    }

    private static String codeOf(Map<LanguageInfo, String> codes, LanguageInfo info) {
        String code = codes.get(info);
        return code != null ? code : ClientMisc1192.getCode(info);
    }

    /**
     * {@code ClientLanguage.loadFrom(resourceManager, languageInfos)}: 1.19.2 loaded the files of each listed language in order and read right to left when
     * any of them was bidirectional; 1.19.3 takes the codes and the direction.
     */
    public static ClientLanguage loadFrom(ResourceManager resourceManager, List<?> languages) {
        List<String> codes = new ArrayList<>(languages.size());
        boolean rightToLeft = false;
        for (Object o : languages) {
            if (o instanceof LanguageInfo info) {
                codes.add(ClientMisc1192.getCode(info));
                rightToLeft |= info.bidirectional();
            } else if (o != null) {
                codes.add(o.toString());
            }
        }
        return ClientLanguage.loadFrom(resourceManager, codes, rightToLeft);
    }

    /** {@code LanguageMetadataSection.getLanguages()}: the languages a pack declares (1.19.3: a map from the code to the info). */
    public static Collection<LanguageInfo> sectionLanguages(LanguageMetadataSection section) {
        return section.languages().values();
    }
}
