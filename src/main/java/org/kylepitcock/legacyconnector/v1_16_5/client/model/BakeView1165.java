package org.kylepitcock.legacyconnector.v1_16_5.client.model;

import java.util.Map;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.client.resources.model.ModelResourceLocation;

/**
 * The baked models of the bake whose {@code ModifyBakingResult} (Forge 36's {@code ModelBakeEvent}) runs on this thread
 * ({@code ModelManagerBakeView1165Mixin}): Forge 36's manager held them, and the new missing model, while the event ran.
 */
public final class BakeView1165 {
    private static final ThreadLocal<Map<ModelResourceLocation, BakedModel>> BAKING = new ThreadLocal<>();

    private BakeView1165() {}

    public static void during(Map<ModelResourceLocation, BakedModel> models, Runnable event) {
        Map<ModelResourceLocation, BakedModel> outer = BAKING.get();
        BAKING.set(models);
        try {
            event.run();
        } finally {
            if (outer == null) BAKING.remove();
            else BAKING.set(outer);
        }
    }

    /** The bake's missing model while its event runs here, else null. */
    public static BakedModel missing() {
        Map<ModelResourceLocation, BakedModel> models = BAKING.get();
        return models == null ? null : models.get(ModelBakery.MISSING_MODEL_VARIANT);
    }

    /** The bake's model for {@code location} (or its missing model) while its event runs here, else null. */
    public static BakedModel model(ModelResourceLocation location) {
        Map<ModelResourceLocation, BakedModel> models = BAKING.get();
        if (models == null) return null;
        BakedModel model = location == null ? null : models.get(location);
        return model != null ? model : models.get(ModelBakery.MISSING_MODEL_VARIANT);
    }
}
