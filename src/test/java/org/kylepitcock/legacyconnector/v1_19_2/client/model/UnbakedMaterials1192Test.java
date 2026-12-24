package org.kylepitcock.legacyconnector.v1_19_2.client.model;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import net.minecraft.client.renderer.block.model.BlockModel;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.UnbakedModel;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

/** 1.19.2's {@code getMaterials} on a plain block model: the textures of its slots and its parents' (mods scan them for their own metadata). */
class UnbakedMaterials1192Test {
    @Test
    void aBlockModelAnswersTheTexturesOfItsSlotsAndParents() {
        BlockModel parent = BlockModel.fromString("{\"textures\": {\"particle\": \"#all\", \"side\": \"m:block/side\"}}");
        BlockModel child = BlockModel.fromString("{\"parent\": \"m:block/parent\", \"textures\": {\"all\": \"m:block/frame\"}}");
        Map<ResourceLocation, UnbakedModel> models = Map.of(ResourceLocation.parse("m:block/parent"), parent);
        var materials = UnbakedModels1192.callGetMaterials(child, models::get, new HashSet<>());
        assertEquals(List.of("m:block/frame", "m:block/side"),
                materials.stream().map(Material::texture).map(ResourceLocation::toString).sorted().distinct().collect(Collectors.toList()));
    }
}
