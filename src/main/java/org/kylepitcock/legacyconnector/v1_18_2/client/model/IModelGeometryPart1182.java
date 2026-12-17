package org.kylepitcock.legacyconnector.v1_18_2.client.model;

import com.mojang.datafixers.util.Pair;
import java.util.Collection;
import java.util.Collections;
import java.util.Set;
import java.util.function.Function;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.ResourceLocation;

/** Forge 1.18.2's {@code IModelGeometryPart}: a named part of a geometry ({@link IModelConfiguration1182#getPartVisibility}). */
public interface IModelGeometryPart1182 {
    String name();

    default Collection<Material> getTextures(IModelConfiguration1182 owner, Function<ResourceLocation, UnbakedModel> modelGetter, Set<Pair<String, String>> missingTextureErrors) {
        return Collections.emptyList();
    }
}
