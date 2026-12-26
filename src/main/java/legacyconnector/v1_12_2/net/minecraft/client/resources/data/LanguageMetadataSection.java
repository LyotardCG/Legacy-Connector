package legacyconnector.v1_12_2.net.minecraft.client.resources.data;

import java.util.Collection;
import legacyconnector.v1_12_2.net.minecraft.client.resources.Language;

/** The {@code language} section of a resource pack's {@code pack.mcmeta}: the languages the pack adds. */
public class LanguageMetadataSection implements IMetadataSection {
    private final Collection<Language> languages;

    public LanguageMetadataSection(Collection<Language> languagesIn) {
        this.languages = languagesIn;
    }

    public Collection<Language> getLanguages() {
        return languages;
    }
}
