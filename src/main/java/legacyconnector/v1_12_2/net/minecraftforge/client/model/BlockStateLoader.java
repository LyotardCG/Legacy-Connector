package legacyconnector.v1_12_2.net.minecraftforge.client.model;

import com.google.common.collect.ImmutableMap;
import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.io.Reader;
import java.io.StringReader;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ModelBlockDefinition;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ModelRotation;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.Variant;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.VariantList;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.common.model.IModelState;
import legacyconnector.v1_12_2.net.minecraftforge.common.model.TRSRTransformation;
import legacyconnector.v1_12_2.net.minecraftforge.fml.common.FMLLog;

/**
 * Forge's reader of block state files: the game's own format, or with {@code "forge_marker": 1} Forge's, whose variants can be given per property and share
 * {@code defaults}. The layer turns the files of resource packs into the modern format itself; this is for mods that read such text on their own.
 */
public class BlockStateLoader {
    /** Up to Minecraft 1.11.2. */
    public static ModelBlockDefinition load(Reader reader, Gson vanillaGSON) {
        return load(reader, null, vanillaGSON);
    }

    public static ModelBlockDefinition load(Reader reader, ResourceLocation location, Gson vanillaGSON) {
        String text;
        try {
            text = org.apache.commons.io.IOUtils.toString(reader);
        } catch (IOException e) {
            throw new RuntimeException(e);
        }
        JsonElement json = JsonParser.parseString(text);
        int marker = json.isJsonObject() && json.getAsJsonObject().has("forge_marker") ? json.getAsJsonObject().get("forge_marker").getAsInt() : 0;
        if (marker != 1) return vanillaGSON.fromJson(new StringReader(text), ModelBlockDefinition.class);
        Map<String, VariantList> variants = new LinkedHashMap<>();
        for (Map.Entry<String, List<Entry>> e : read(json.getAsJsonObject()).entrySet()) {
            List<Variant> list = new ArrayList<>();
            for (Entry v : e.getValue()) list.add(v.bake(location));
            variants.put(e.getKey(), new VariantList(list));
        }
        return new ModelBlockDefinition(variants, null);
    }

    /** The variants by name: what the file names in full, on top of the combinations of the per-property ones, on top of the defaults. */
    private static Map<String, List<Entry>> read(JsonObject json) {
        Entry defaults = json.has("defaults") ? new Entry(json.get("defaults"), null) : null;
        Map<String, Map<String, Entry>> properties = new TreeMap<>();
        Map<String, List<Entry>> named = new LinkedHashMap<>();
        if (!json.has("variants") || !json.get("variants").isJsonObject()) {
            throw new com.google.gson.JsonSyntaxException("Missing variants, expected to find a JsonObject");
        }
        for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("variants").entrySet()) {
            JsonElement value = e.getValue();
            if (value.isJsonArray()) {
                List<Entry> list = named.computeIfAbsent(e.getKey(), k -> new ArrayList<>());
                for (JsonElement one : value.getAsJsonArray()) list.add(new Entry(one, e.getKey()));
                continue;
            }
            JsonObject object = value.getAsJsonObject();
            if (!object.entrySet().isEmpty() && object.entrySet().iterator().next().getValue().isJsonObject()) {
                Map<String, Entry> values = new LinkedHashMap<>();
                for (Map.Entry<String, JsonElement> v : object.entrySet()) values.put(v.getKey(), new Entry(v.getValue(), e.getKey() + "=" + v.getKey()));
                properties.put(e.getKey(), values);
            } else {
                named.computeIfAbsent(e.getKey(), k -> new ArrayList<>()).add(new Entry(object, e.getKey()));
            }
        }
        Map<String, Entry> combined = new LinkedHashMap<>();
        for (Map.Entry<String, Map<String, Entry>> property : properties.entrySet()) {
            Map<String, Entry> next = new LinkedHashMap<>();
            for (Map.Entry<String, Entry> value : property.getValue().entrySet()) {
                String text = property.getKey() + "=" + value.getKey();
                if (combined.isEmpty()) next.put(text, new Entry(value.getValue()));
                for (Map.Entry<String, Entry> before : combined.entrySet()) {
                    next.put(before.getKey() + "," + text, new Entry(before.getValue()).fill(value.getValue()));
                }
            }
            combined = next;
        }
        Map<String, List<Entry>> out = new LinkedHashMap<>();
        combined.forEach((name, v) -> out.put(name, new ArrayList<>(List.of(v))));
        for (Map.Entry<String, List<Entry>> e : named.entrySet()) {
            Entry under = combined.get(e.getKey());
            List<Entry> list = new ArrayList<>();
            for (Entry v : e.getValue()) list.add(under == null ? v : new Entry(v).fill(under));
            out.put(e.getKey(), list);
        }
        for (Map.Entry<String, List<Entry>> e : out.entrySet()) {
            for (Entry v : e.getValue()) {
                if (defaults != null) v.fill(defaults);
                v.resolveTextures(e.getKey());
            }
        }
        return out;
    }

    /** One variant as written; what is absent is null. */
    private static final class Entry {
        private ResourceLocation model;
        private boolean modelSet;
        private final Map<String, String> textures = new LinkedHashMap<>();
        private IModelState state;
        private Boolean uvLock;
        private Boolean smooth;
        private Boolean gui3d;
        private Integer weight;
        private final Map<String, List<Entry>> submodels = new LinkedHashMap<>();
        private final Map<String, String> custom = new LinkedHashMap<>();

        Entry(Entry other) {
            fill(other);
        }

        Entry(JsonElement element, String name) {
            JsonObject json = element.getAsJsonObject();
            if (json.has("model")) {
                model = json.get("model").isJsonNull() ? null : blockLocation(json.get("model").getAsString());
                modelSet = true;
            }
            if (json.has("textures")) {
                for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("textures").entrySet()) {
                    textures.put(e.getKey(), e.getValue().isJsonNull() ? "" : e.getValue().getAsString());
                }
            }
            if (json.has("x") || json.has("y")) {
                int x = json.has("x") ? json.get("x").getAsInt() : 0;
                int y = json.has("y") ? json.get("y").getAsInt() : 0;
                ModelRotation rotation = ModelRotation.getModelRotation(x, y);
                if (rotation == null) throw new JsonParseException("Invalid BlockModelRotation x: " + x + " y: " + y);
                state = rotation;
            }
            if (json.has("transform")) {
                state = ForgeBlockStateV1.mcc$variantState(json.get("transform"))
                        .orElseThrow(() -> new JsonParseException("transform: cannot read " + json.get("transform")));
            }
            if (json.has("uvlock")) uvLock = json.get("uvlock").getAsBoolean();
            if (json.has("smooth_lighting")) smooth = json.get("smooth_lighting").getAsBoolean();
            if (json.has("gui3d")) gui3d = json.get("gui3d").getAsBoolean();
            if (json.has("weight")) weight = json.get("weight").getAsInt();
            if (json.has("submodel")) {
                JsonElement sub = json.get("submodel");
                if (sub.isJsonPrimitive()) {
                    // all that was read goes to the part, which has this model; the variant itself says nothing else and "custom" is not looked at
                    if (name == null) throw new RuntimeException("Attempted to use a simple submodel declaration outside a valid state variant declaration.");
                    Entry part = new Entry(this);
                    part.model = blockLocation(sub.getAsString());
                    part.modelSet = true;
                    model = null;
                    modelSet = false;
                    textures.clear();
                    state = null;
                    uvLock = smooth = gui3d = null;
                    weight = null;
                    submodels.put(name, List.of(part));
                    return;
                } else {
                    for (Map.Entry<String, JsonElement> e : sub.getAsJsonObject().entrySet()) {
                        List<Entry> choices = new ArrayList<>();
                        if (e.getValue().isJsonArray()) {
                            for (JsonElement one : e.getValue().getAsJsonArray()) choices.add(new Entry(one, null));
                        } else if (!e.getValue().isJsonNull()) {
                            choices.add(new Entry(e.getValue(), null));
                        }
                        for (Entry choice : choices) {
                            if (!choice.submodels.isEmpty()) throw new UnsupportedOperationException("Forge BlockStateLoader V1 does not support nested submodels.");
                        }
                        submodels.put(e.getKey(), choices);
                    }
                }
            }
            if (json.has("custom")) {
                for (Map.Entry<String, JsonElement> e : json.getAsJsonObject("custom").entrySet()) {
                    custom.put(e.getKey(), e.getValue().isJsonNull() ? null : e.getValue().toString());
                }
            }
        }

        private static ResourceLocation blockLocation(String location) {
            ResourceLocation rl = new ResourceLocation(location);
            return new ResourceLocation(rl.getNamespace(), "block/" + rl.getPath());
        }

        /** Takes what this variant does not say from {@code parent}. */
        Entry fill(Entry parent) {
            if (!modelSet) {
                model = parent.model;
                modelSet = parent.modelSet;
            }
            parent.textures.forEach(textures::putIfAbsent);
            if (state == null) state = parent.state;
            if (uvLock == null) uvLock = parent.uvLock;
            if (smooth == null) smooth = parent.smooth;
            if (gui3d == null) gui3d = parent.gui3d;
            if (weight == null) weight = parent.weight;
            parent.submodels.forEach(submodels::putIfAbsent);
            parent.custom.forEach((k, v) -> {
                if (!custom.containsKey(k)) custom.put(k, v);
            });
            return this;
        }

        /** {@code "#name"} stands for another texture of the variant. */
        void resolveTextures(String permutation) {
            for (Map.Entry<String, String> e : textures.entrySet()) {
                if (!e.getValue().startsWith("#")) continue;
                String texture = textures.get(e.getValue().substring(1));
                if (texture == null) {
                    FMLLog.log.fatal("Could not resolve texture name \"{}\" for permutation \"{}\"", e.getValue(), permutation);
                    throw new JsonParseException("Could not resolve texture name \"" + e.getValue() + "\" for permutation \"" + permutation + "\"");
                }
                e.setValue(texture);
            }
        }

        Variant bake(ResourceLocation blockstate) {
            boolean lock = uvLock != null && uvLock;
            int times = weight == null ? 1 : weight;
            if (model != null && submodels.isEmpty() && textures.isEmpty() && custom.isEmpty() && smooth == null && gui3d == null
                    && (state == null || state instanceof ModelRotation)) {
                return new Variant(model, state == null ? ModelRotation.X0_Y0 : (ModelRotation) state, lock, times);
            }
            // a variant's parts (submodels) are read and checked but not kept: the layer builds them from the resource packs, and has no model of parts to give out
            if (!submodels.isEmpty()) FMLLog.log.warn("The submodels of a variant of {} are left out", blockstate);
            return new ForgeVariant(model, state == null ? TRSRTransformation.identity() : state, lock, Optional.ofNullable(smooth), Optional.ofNullable(gui3d), times,
                    ImmutableMap.copyOf(textures), custom);
        }
    }

    /** A variant that changes its model: other textures, lighting, custom data or any transform. */
    private static class ForgeVariant extends Variant {
        private final ImmutableMap<String, String> textures;
        private final ImmutableMap<String, String> customData;
        private final Optional<Boolean> smooth;
        private final Optional<Boolean> gui3d;
        private final IModelState state;

        ForgeVariant(ResourceLocation model, IModelState state, boolean uvLock, Optional<Boolean> smooth, Optional<Boolean> gui3d, int weight,
                ImmutableMap<String, String> textures, Map<String, String> customData) {
            super(model == null ? new ResourceLocation("builtin/missing") : model, state instanceof ModelRotation r ? r : ModelRotation.X0_Y0, uvLock, weight);
            this.textures = textures;
            ImmutableMap.Builder<String, String> data = ImmutableMap.builder();
            customData.forEach((k, v) -> data.put(k, v == null ? "null" : v));
            this.customData = data.build();
            this.state = state;
            this.smooth = smooth;
            this.gui3d = gui3d;
        }

        @Override
        public IModel process(IModel base) {
            IModel model = base.process(customData).retexture(textures);
            if (smooth.isPresent()) model = model.smoothLighting(smooth.get());
            if (gui3d.isPresent()) model = model.gui3d(gui3d.get());
            return model.uvlock(isUvLock());
        }

        @Override
        public IModelState getState() {
            return state;
        }

        @Override
        public String toString() {
            StringBuilder text = new StringBuilder("TexturedVariant:");
            textures.forEach((k, v) -> text.append(" ").append(k).append(" = ").append(v));
            return text.toString();
        }
    }
}
