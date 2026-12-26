package legacyconnector.v1_12_2.net.minecraftforge.client.model;

import com.google.common.collect.ImmutableMap;

/** Forge's helper up to 1.11.2 for the optional model interfaces, which 1.12 made defaults of {@link IModel}: they answer the model itself where it has no such hook. */
public class ModelProcessingHelper {
    public static IModel retexture(IModel model, ImmutableMap<String, String> textures) {
        return model.retexture(textures);
    }

    public static IModel customData(IModel model, ImmutableMap<String, String> customData) {
        return model.process(customData);
    }

    public static IModel smoothLighting(IModel model, boolean smooth) {
        return model.smoothLighting(smooth);
    }

    public static IModel gui3d(IModel model, boolean gui3d) {
        return model.gui3d(gui3d);
    }

    public static IModel uvlock(IModel model, boolean uvlock) {
        return model.uvlock(uvlock);
    }
}
