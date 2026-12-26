package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.Map;
import java.util.function.BiFunction;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;

/**
 * Bridges the old sprite-getter function used by AlienEvo's static block model baker, and 1.20.1's {@code ModelBakery.cacheAndQueueDependencies} for
 * mixins that cache a model themselves.
 */
public final class ModelBakeryCompat {
    private ModelBakeryCompat() {}

    public static BiFunction<ResourceLocation, Material, TextureAtlasSprite> asBiFunction(
            ModelBakery.TextureGetter textureGetter) {
        return (location, material) ->
                textureGetter.get(ModelResourceLocation.standalone(location), material);
    }

    /** 1.20.1's {@code ModelBakery.blockStateResources} (the block state files by their path), which 1.21.1 only hands to the bakery's constructor. */
    public static Map<ResourceLocation, java.util.List<net.minecraft.client.resources.model.BlockStateModelLoader.LoadedJson>> blockStateResources(ModelBakery bakery) {
        return ((BlockStateFiles) bakery).legacyconnector$blockStateResources();
    }

    /** The bakery with the block state files it was made with (its mixin). */
    public interface BlockStateFiles {
        Map<ResourceLocation, java.util.List<net.minecraft.client.resources.model.BlockStateModelLoader.LoadedJson>> legacyconnector$blockStateResources();
    }

    /**
     * 1.20.1's {@code cacheAndQueueDependencies(location, model)}: the model is the one for that location, and its dependencies load. A mixin that
     * replaced a block's or item's model at the old {@code loadModel} (a library rendering those blocks itself: the hook moved to {@code registerModel},
     * mixin-targets.tsv) hands a model location: then the model is the top-level model of that block state or item, as 1.20.1's {@code loadTopLevel} made
     * it from the cache. Any other location is a plain cached model.
     */
    public static void cacheAndQueueDependencies(ModelBakery bakery, ResourceLocation location, net.minecraft.client.resources.model.UnbakedModel model) {
        var access = (org.kylebeep.legacyconnector.mixin.ModelBakeryModelsAccess) bakery;
        access.legacyconnector$unbakedCache().put(location, model);
        if (location instanceof LegacyModelResourceLocation) access.legacyconnector$topLevelModels().put(ModelLocationCompat.modern(location), model);
        for (ResourceLocation dependency : model.getDependencies()) {
            try {
                access.legacyconnector$getModel(dependency);
            } catch (RuntimeException e) {
                // a missing dependency bakes as the missing model, as on 1.20.1
            }
        }
    }

    /**
     * 1.20.1's {@code loadTopLevel(modelLocation)}: the model of that location becomes a top-level (baked) model, and is cached under the location. An
     * {@code inventory} location is the item model {@code <namespace>:item/<path>} (a mod that keeps its item models in sub-folders loads them so); any
     * other variant is a block state variant, which 1.21.1 has loaded already when the block's state definition exists (then it is only cached).
     */
    public static void loadTopLevel(ModelBakery bakery, LegacyModelResourceLocation location) {
        var access = (org.kylebeep.legacyconnector.mixin.ModelBakeryModelsAccess) bakery;
        ModelResourceLocation modern = ModelLocationCompat.modern(location);
        if (modern == null) return;
        net.minecraft.client.resources.model.UnbakedModel model = "inventory".equals(modern.variant())
                ? access.legacyconnector$getModel(modern.id().withPrefix("item/"))
                : access.legacyconnector$topLevelModels().get(modern);
        if (model == null) return;
        cacheAndQueueDependencies(bakery, location, model);
    }

    /**
     * After the bakery has loaded its models: a model a 1.20.1 mod put into {@code unbakedCache} under a model location (a block state or item
     * location) is the model that location bakes. 1.20.1's {@code topLevelModels} only listed the locations and baking read their models from
     * {@code unbakedCache}, so such a put replaced the item's or block state's model (a mod that points its items at models in sub-folders);
     * 1.21.1 bakes the models kept in {@code topLevelModels}, so they are moved there. Locations that are not top-level stay unbaked, as in 1.20.1.
     * A bakery that loads models only when they are asked for lists no item and no block state here: those of the registries count too ({@link #bakes}).
     */
    public static void promoteLegacyLocations(ModelBakery bakery) {
        var access = (org.kylebeep.legacyconnector.mixin.ModelBakeryModelsAccess) bakery;
        Map<ResourceLocation, net.minecraft.client.resources.model.UnbakedModel> cache = access.legacyconnector$unbakedCache();
        Map<ModelResourceLocation, net.minecraft.client.resources.model.UnbakedModel> top = access.legacyconnector$topLevelModels();
        java.util.List<Map.Entry<ResourceLocation, net.minecraft.client.resources.model.UnbakedModel>> legacy = new java.util.ArrayList<>();
        for (Map.Entry<ResourceLocation, net.minecraft.client.resources.model.UnbakedModel> e : cache.entrySet()) {
            if (e.getKey() instanceof LegacyModelResourceLocation && e.getValue() != null) legacy.add(Map.entry(e.getKey(), e.getValue()));
        }
        for (Map.Entry<ResourceLocation, net.minecraft.client.resources.model.UnbakedModel> e : legacy) {
            ModelResourceLocation modern = ModelLocationCompat.modern(e.getKey());
            if (modern == null) continue;
            boolean listed = top.containsKey(modern);
            if (listed ? top.get(modern) == e.getValue() : !bakes(modern)) continue;
            e.getValue().resolveParents(access::legacyconnector$getModel);
            top.put(modern, e.getValue());
        }
    }

    /** Whether the game bakes a model for this location: a registered item's inventory model or an existing state of a registered block. */
    static boolean bakes(ModelResourceLocation location) {
        if ("inventory".equals(location.variant())) return net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(location.id());
        var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK.getOptional(location.id()).orElse(null);
        if (block == null) return false;
        for (var state : block.getStateDefinition().getPossibleStates()) {
            if (net.minecraft.client.renderer.block.BlockModelShaper.stateToModelLocation(location.id(), state).equals(location)) return true;
        }
        return false;
    }
}
