package legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.Reader;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.multipart.Multipart;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.multipart.Selector;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;

/**
 * 1.12.2 blockstate file: its {@code variants} by name and its {@code multipart} parts. Mods parse blockstates themselves with
 * {@link #parseFromReader} (CTM-style and connected-texture loaders). Forge's {@code forge_marker} format is not read here.
 */
public class ModelBlockDefinition {
    /** 1.12's reader of block states; mods use it for files of their own that hold variants. */
    public static final Gson GSON = new GsonBuilder()
            .registerTypeAdapter(ModelBlockDefinition.class, (JsonDeserializer<ModelBlockDefinition>) (json, type, context) -> mcc$fromJson(json.getAsJsonObject()))
            .registerTypeAdapter(Variant.class, (JsonDeserializer<Variant>) (json, type, context) -> VariantList.mcc$variant(json.getAsJsonObject()))
            .registerTypeAdapter(VariantList.class, (JsonDeserializer<VariantList>) (json, type, context) -> VariantList.mcc$fromJson(json))
            .registerTypeAdapter(Multipart.class, (JsonDeserializer<Multipart>) (json, type, context) -> Multipart.mcc$fromJson(json.getAsJsonArray()))
            .registerTypeAdapter(Selector.class, (JsonDeserializer<Selector>) (json, type, context) -> Selector.mcc$fromJson(json.getAsJsonObject()))
            .create();

    private final Map<String, VariantList> mapVariants = new LinkedHashMap<>();
    private Multipart multipartData;

    public static ModelBlockDefinition parseFromReader(Reader reader, ResourceLocation location) {
        try {
            JsonElement json = JsonParser.parseReader(reader);
            if (!json.isJsonObject()) throw new JsonParseException("Blockstate " + location + " is not a json object");
            return mcc$fromJson(json.getAsJsonObject());
        } catch (RuntimeException e) {
            throw new RuntimeException("Encountered an exception when loading model definition of '" + location + "' from: '" + location + "'", e);
        }
    }

    public ModelBlockDefinition(Map<String, VariantList> variants, Multipart multipart) {
        this.multipartData = multipart;
        this.mapVariants.putAll(variants);
    }

    /** The definitions of every resource pack merged: later packs replace variants by name and the multipart. */
    public ModelBlockDefinition(List<ModelBlockDefinition> parts) {
        ModelBlockDefinition last = null;
        for (ModelBlockDefinition def : parts) {
            if (def.hasMultipartData()) {
                mapVariants.clear();
                last = def;
            }
            mapVariants.putAll(def.mapVariants);
        }
        if (last != null) multipartData = last.multipartData;
    }

    public boolean hasVariant(String name) {
        return mapVariants.get(name) != null;
    }

    public VariantList getVariant(String name) {
        VariantList list = mapVariants.get(name);
        if (list == null) throw new MissingVariantException();
        return list;
    }

    public Map<String, VariantList> getVariants() {
        return mapVariants;
    }

    public boolean hasMultipartData() {
        return multipartData != null;
    }

    public Multipart getMultipartData() {
        return multipartData;
    }

    public Set<VariantList> getMultipartVariants() {
        Set<VariantList> set = new java.util.LinkedHashSet<>();
        for (VariantList list : mapVariants.values()) set.add(list);
        if (hasMultipartData()) set.addAll(multipartData.getVariants());
        return set;
    }

    @Override
    public boolean equals(Object o) {
        return this == o || o instanceof ModelBlockDefinition other && mapVariants.equals(other.mapVariants)
                && (multipartData == null ? other.multipartData == null : multipartData.equals(other.multipartData));
    }

    @Override
    public int hashCode() {
        return 31 * mapVariants.hashCode() + (multipartData == null ? 0 : multipartData.hashCode());
    }

    /** A blockstate json object: {@code variants} (name to variant list) and/or {@code multipart}. */
    public static ModelBlockDefinition mcc$fromJson(JsonObject json) {
        Map<String, VariantList> variants = new LinkedHashMap<>();
        if (json.has("variants")) {
            for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("variants").entrySet()) variants.put(e.getKey(), VariantList.mcc$fromJson(e.getValue()));
        }
        Multipart multipart = json.has("multipart") ? Multipart.mcc$fromJson(json.getAsJsonArray("multipart")) : null;
        if (variants.isEmpty() && (multipart == null || multipart.getSelectors().isEmpty())) throw new JsonParseException("Neither 'variants' nor 'multipart' found");
        return new ModelBlockDefinition(variants, multipart);
    }

    /** Reads a block state file for a mod's own {@code Gson}; the models of a variant are read by what that has for {@link Variant}. */
    public static class Deserializer implements JsonDeserializer<ModelBlockDefinition> {
        @Override
        public ModelBlockDefinition deserialize(JsonElement json, java.lang.reflect.Type type, com.google.gson.JsonDeserializationContext context)
                throws JsonParseException {
            JsonObject object = json.getAsJsonObject();
            Map<String, VariantList> variants = parseMapVariants(context, object);
            Multipart multipart = object.has("multipart") ? Multipart.mcc$fromJson(object.getAsJsonArray("multipart")) : null;
            if (variants.isEmpty() && (multipart == null || multipart.getVariants().isEmpty())) {
                throw new JsonParseException("Neither 'variants' nor 'multipart' found");
            }
            return new ModelBlockDefinition(variants, multipart);
        }

        protected Map<String, VariantList> parseMapVariants(com.google.gson.JsonDeserializationContext context, JsonObject object) {
            Map<String, VariantList> out = new LinkedHashMap<>();
            if (!object.has("variants")) return out;
            for (Map.Entry<String, JsonElement> e : legacyconnector.v1_12_2.net.minecraft.util.JsonUtils.getJsonObject(object, "variants").entrySet()) {
                List<Variant> models = new java.util.ArrayList<>();
                if (e.getValue().isJsonArray()) {
                    for (JsonElement model : e.getValue().getAsJsonArray()) models.add(context.deserialize(model, Variant.class));
                    if (models.isEmpty()) throw new JsonParseException("Empty variant array");
                } else {
                    models.add(context.deserialize(e.getValue(), Variant.class));
                }
                out.put(e.getKey(), new VariantList(models));
            }
            return out;
        }
    }

    public class MissingVariantException extends RuntimeException {
        public MissingVariantException() {
        }
    }
}
