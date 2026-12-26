package legacyconnector.v1_12_2.net.minecraft.client.resources.data;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.lang.reflect.Type;
import java.util.HashSet;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.client.resources.Language;
import net.minecraft.util.GsonHelper;

/** Reads the {@code language} section (the format is the same in the modern game). */
public class LanguageMetadataSectionSerializer extends BaseMetadataSectionSerializer<LanguageMetadataSection> {
    @Override
    public LanguageMetadataSection deserialize(JsonElement json, Type type, JsonDeserializationContext context) throws JsonParseException {
        Set<Language> languages = new HashSet<>();
        for (var entry : json.getAsJsonObject().entrySet()) {
            String code = entry.getKey();
            if (code.length() > 16) throw invalid(code, ": language code must not be more than 16 characters long");
            JsonObject body = GsonHelper.convertToJsonObject(entry.getValue(), "language");
            String region = GsonHelper.getAsString(body, "region");
            String name = GsonHelper.getAsString(body, "name");
            boolean bidirectional = GsonHelper.getAsBoolean(body, "bidirectional", false);
            if (region.isEmpty()) throw invalid(code, "->region: empty value");
            if (name.isEmpty()) throw invalid(code, "->name: empty value");
            languages.add(new Language(code, region, name, bidirectional));
        }
        return new LanguageMetadataSection(languages);
    }

    private static JsonParseException invalid(String code, String what) {
        return new JsonParseException("Invalid language->'" + code + "'" + what);
    }

    @Override
    public String getSectionName() {
        return "language";
    }
}
