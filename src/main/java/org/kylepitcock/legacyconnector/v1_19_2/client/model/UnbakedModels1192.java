package org.kylepitcock.legacyconnector.v1_19_2.client.model;

import com.mojang.datafixers.util.Pair;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.renderer.block.model.ItemOverride;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelState;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.ResourceLocation;

/**
 * The 1.18.2 / 1.19.2 {@code UnbakedModel} contract on 1.21.1: {@code bake(ModelBakery, Function, ModelState, ResourceLocation)} and
 * {@code getMaterials(Function, Set)} became {@code bake(ModelBaker, Function, ModelState)} and {@code resolveParents(Function)} in 1.19.3. A mod's
 * own model keeps its old methods; forward stage C makes it implement {@link Bake} / {@link Materials} and gives it the new ones, which call these
 * helpers ({@code self:} rows of mc-bridges.tsv). Calls of the old methods on any model go through {@link #callBake} and {@link #callGetMaterials}.
 */
public final class UnbakedModels1192 {
    private UnbakedModels1192() {}

    /** A mod's model with the 1.19.2 {@code bake}. */
    public interface Bake {
        BakedModel bake(ModelBakery bakery, Function<Material, TextureAtlasSprite> spriteGetter, ModelState state, ResourceLocation location);
    }

    /** A mod's model with the 1.19.2 {@code getMaterials}, which also resolved the parent models. */
    public interface Materials {
        Collection<Material> getMaterials(Function<ResourceLocation, UnbakedModel> modelGetter, Set<Pair<String, String>> missingTextureErrors);
    }

    /** The 1.21.1 {@code bake} of a mod's model: its own 1.19.2 {@code bake}, with this baker as the one its bakery calls reach. */
    public static BakedModel bake(Object self, ModelBaker baker, Function<Material, TextureAtlasSprite> spriteGetter, ModelState state) {
        return Bakery1192.with(baker, () -> ((Bake) self).bake(null, spriteGetter, state, null));
    }

    /** The 1.21.1 {@code resolveParents} of a mod's model: its own {@code getMaterials}, which asked the getter for the parents. */
    public static void resolveParents(Object self, Function<ResourceLocation, UnbakedModel> resolver) {
        ((Materials) self).getMaterials(resolver, new HashSet<>());
    }

    /** {@code model.bake(bakery, sprites, state, location)} on any model. */
    public static BakedModel callBake(UnbakedModel model, ModelBakery bakery, Function<Material, TextureAtlasSprite> spriteGetter, ModelState state,
            ResourceLocation location) {
        if (model instanceof Bake legacy) return legacy.bake(bakery, spriteGetter, state, location);
        return model.bake(Bakery1192.baker(), spriteGetter, state);
    }

    /** {@code blockModel.bake(bakery, sprites, state, location)} (typed as the call's owner: a client class the verifier need not load twice). */
    public static BakedModel callBake(BlockModel model, ModelBakery bakery, Function<Material, TextureAtlasSprite> spriteGetter, ModelState state,
            ResourceLocation location) {
        return callBake((UnbakedModel) model, bakery, spriteGetter, state, location);
    }

    /**
     * {@code model.getMaterials(getter, errors)} on any model: a 1.21.1 model resolves its parents and names no textures (atlases list theirs since
     * 1.19.3, so the textures a 1.19.2 model collected here no longer decide what is stitched).
     */
    public static Collection<Material> callGetMaterials(UnbakedModel model, Function<ResourceLocation, UnbakedModel> modelGetter,
            Set<Pair<String, String>> missingTextureErrors) {
        if (model instanceof Materials legacy) return legacy.getMaterials(modelGetter, missingTextureErrors);
        model.resolveParents(modelGetter);
        return List.of();
    }

    /** {@code blockModel.bake(bakery, owner, sprites, state, location, guiLight3d)}. */
    public static BakedModel bakeBlockModel(BlockModel model, ModelBakery bakery, BlockModel owner, Function<Material, TextureAtlasSprite> spriteGetter,
            ModelState state, ResourceLocation location, boolean guiLight3d) {
        return model.bake(Bakery1192.baker(), owner, spriteGetter, state, guiLight3d);
    }

    /** {@code blockModel.bakeVanilla(bakery, owner, sprites, state, location, guiLight3d)}. */
    public static BakedModel bakeVanilla(BlockModel model, ModelBakery bakery, BlockModel owner, Function<Material, TextureAtlasSprite> spriteGetter,
            ModelState state, ResourceLocation location, boolean guiLight3d) {
        return model.bakeVanilla(Bakery1192.baker(), owner, spriteGetter, state, guiLight3d);
    }

    /** {@code blockModel.getOverrides(bakery, owner, sprites)}. */
    public static ItemOverrides getOverrides(BlockModel model, ModelBakery bakery, BlockModel owner, Function<Material, TextureAtlasSprite> spriteGetter) {
        return model.getOverrides(Bakery1192.baker(), owner, spriteGetter);
    }

    /** {@code new ItemOverrides(bakery, model, modelGetter, overrides)}: 1.19.3 asks the baker for the override models. */
    public static ItemOverrides itemOverrides(ModelBakery bakery, BlockModel model, Function<ResourceLocation, UnbakedModel> modelGetter,
            List<ItemOverride> overrides) {
        return new ItemOverrides(Bakery1192.baker(), model, overrides);
    }

    /** Forge 40-43's {@code new ItemOverrides(bakery, model, modelGetter, spriteGetter, overrides)}. */
    public static ItemOverrides itemOverrides(ModelBakery bakery, UnbakedModel model, Function<ResourceLocation, UnbakedModel> modelGetter,
            Function<Material, TextureAtlasSprite> spriteGetter, List<ItemOverride> overrides) {
        return new ItemOverrides(Bakery1192.baker(), model, overrides, spriteGetter);
    }
}
