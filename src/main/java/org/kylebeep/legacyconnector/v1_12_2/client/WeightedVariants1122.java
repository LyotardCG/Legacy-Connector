package org.kylebeep.legacyconnector.v1_12_2.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.client.resources.model.WeightedBakedModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.client.model.geometry.IGeometryBakingContext;
import net.minecraftforge.client.model.geometry.IGeometryLoader;
import net.minecraftforge.client.model.geometry.IUnbakedGeometry;

/**
 * The weighted alternatives of a blockstate variant as a standalone model ({@code "loader": "legacyconnector:weighted1122", "models": [{"model",
 * "weight"}, ...]}): the position picks the one that is drawn, as for a variant of a blockstate file. The models of 1.12 states beyond their
 * block's metadata cannot be variants of the modern blockstate file (The Betweenlands' mud under water: bare, or with one of three kinds of
 * strands). Each alternative is a model of its own, already turned (see {@link VariantModel1122}).
 */
public record WeightedVariants1122(List<Alternative> alternatives) implements IUnbakedGeometry<WeightedVariants1122> {
    public static final ResourceLocation ID = new ResourceLocation("legacyconnector", "weighted1122");

    public record Alternative(ResourceLocation model, int weight) {}

    @Override
    public BakedModel bake(IGeometryBakingContext context, ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter, ModelState modelState,
            ItemOverrides overrides, ResourceLocation modelLocation) {
        var builder = new WeightedBakedModel.Builder();
        for (Alternative a : alternatives) builder.add(baker.bake(a.model(), modelState, spriteGetter), a.weight());
        return builder.build();
    }

    @Override
    public void resolveParents(Function<ResourceLocation, UnbakedModel> modelGetter, IGeometryBakingContext context) {
        for (Alternative a : alternatives) {
            UnbakedModel unbaked = modelGetter.apply(a.model());
            if (unbaked != null) unbaked.resolveParents(modelGetter);
        }
    }

    public static final class Loader implements IGeometryLoader<WeightedVariants1122> {
        public static final Loader INSTANCE = new Loader();

        private Loader() {}

        @Override
        public WeightedVariants1122 read(JsonObject json, JsonDeserializationContext context) throws JsonParseException {
            if (!(json.get("models") instanceof JsonArray models) || models.isEmpty()) throw new JsonParseException("weighted1122 model without \"models\"");
            List<Alternative> out = new ArrayList<>();
            for (JsonElement e : models) {
                JsonObject o = e.getAsJsonObject();
                out.add(new Alternative(new ResourceLocation(o.get("model").getAsString()), o.has("weight") ? Math.max(1, o.get("weight").getAsInt()) : 1));
            }
            return new WeightedVariants1122(List.copyOf(out));
        }
    }
}
