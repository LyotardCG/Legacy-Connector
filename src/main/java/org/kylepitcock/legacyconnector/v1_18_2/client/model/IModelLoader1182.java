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
}
