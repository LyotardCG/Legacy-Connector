package legacyconnector.v1_20_1.net.minecraftforge.client.model;

import java.util.LinkedHashSet;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.client.event.ModelEvent;

/**
 * Forge 1.18.2's model bakery statics (Forge 41 moved extra models to {@code ModelEvent.RegisterAdditional}). A special model is loaded as a
 * standalone model on every model load from then on; during the 1.18.2 {@code ModelRegistryEvent} (posted with {@code RegisterAdditional}) it goes
 * into the running event.
 */
public final class ForgeModelBakery {
    private static final Set<ResourceLocation> SPECIAL = new LinkedHashSet<>();
    private static ModelEvent.RegisterAdditional current;

    private ForgeModelBakery() {}

    public static synchronized void addSpecialModel(ResourceLocation model) {
        if (!SPECIAL.add(model)) return;
        if (current != null) current.register(ModelResourceLocation.standalone(model));
    }

    public static synchronized Set<ResourceLocation> getSpecialModels() {
        return Set.copyOf(SPECIAL);
    }

    /** Forge 40's sprite getter of baking: the material's sprite on its atlas. */
    public static Function<Material, TextureAtlasSprite> defaultTextureGetter() {
        return Material::sprite;
    }

    /** Runs {@code body} (the 1.18.2 event) with {@code event} open for special models, then registers every special model known. */
    public static void during(ModelEvent.RegisterAdditional event, Runnable body) {
        synchronized (ForgeModelBakery.class) {
            current = event;
        }
        try {
            body.run();
        } finally {
            synchronized (ForgeModelBakery.class) {
                current = null;
                for (ResourceLocation model : SPECIAL) event.register(ModelResourceLocation.standalone(model));
            }
        }
    }
}
