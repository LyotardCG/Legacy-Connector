package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import com.google.gson.JsonObject;
import net.minecraft.client.resources.metadata.language.LanguageMetadataSection;
import net.minecraft.server.packs.metadata.MetadataSectionType;

/**
 * 1.16 to 1.19.2's {@code LanguageMetadataSectionSerializer} (gone in 1.19.3, where {@code LanguageMetadataSection.TYPE} reads the "language" section).
 * A 1.19.2 jar's {@code LanguageMetadataSection.SERIALIZER} reads {@link #INSTANCE}; every answer is the 1.21.1 type's, so a pack asked for this section
 * answers as if asked for {@code LanguageMetadataSection.TYPE}.
 */
public class LanguageMetadataSectionSerializer1192 implements MetadataSectionType<LanguageMetadataSection> {
    public static final LanguageMetadataSectionSerializer1192 INSTANCE = new LanguageMetadataSectionSerializer1192();

    public LanguageMetadataSectionSerializer1192() {
    }

    /** {@code LanguageMetadataSection.SERIALIZER}. */
    public static LanguageMetadataSectionSerializer1192 instance() {
        return INSTANCE;
    }

    @Override
    public String getMetadataSectionName() {
        return LanguageMetadataSection.TYPE.getMetadataSectionName();
    }

    @Override
    public LanguageMetadataSection fromJson(JsonObject json) {
        return LanguageMetadataSection.TYPE.fromJson(json);
    }

    @Override
    public JsonObject toJson(LanguageMetadataSection section) {
        return LanguageMetadataSection.TYPE.toJson(section);
    }
}
