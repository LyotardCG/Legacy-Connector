package org.kylepitcock.legacyconnector.v1_18_2.client.model;

import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonObject;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;

/** Forge 1.18.2's {@code IModelLoader} (Forge 41: {@code IGeometryLoader}): reads a model file's custom geometry. */
public interface IModelLoader1182<T extends IModelGeometry1182<T>> extends ResourceManagerReloadListener {
    T read(JsonDeserializationContext deserializationContext, JsonObject modelContents);

    @Override
    default void onResourceManagerReload(ResourceManager resourceManager) {}

    /**
     * Forge 36's {@code IModelLoader.getResourceType()} (1.16 mods; Forge 37 dropped selective reloads): the kind of resource the loader reloads with.
     * 1.16 loaders override it or call it; nothing in the game asks it any more.
     */
    default org.kylepitcock.legacyconnector.v1_16_5.migrate.ResourceType1165 getResourceType() {
        return org.kylepitcock.legacyconnector.v1_16_5.migrate.VanillaResourceType1165.MODELS;
    }
}
