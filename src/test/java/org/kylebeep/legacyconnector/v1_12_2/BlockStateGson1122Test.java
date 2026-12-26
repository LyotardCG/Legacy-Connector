package org.kylebeep.legacyconnector.v1_12_2;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.ModelBlockDefinition;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.Variant;
import legacyconnector.v1_12_2.net.minecraft.client.renderer.block.model.VariantList;
import org.junit.jupiter.api.Test;

/** {@code ModelBlockDefinition.GSON} reads variants, also as fields of a mod's own model file (Chisel 0.2.1's do). */
class BlockStateGson1122Test {
    static final class OwnFile {
        Variant model;
        VariantList models;
    }

    @Test
    void variantsInsideAModsOwnFile() {
        var file = ModelBlockDefinition.GSON.fromJson("{\"model\":{\"model\":\"chisel:a\",\"y\":90},\"models\":[{\"model\":\"b\"},{\"model\":\"c\",\"weight\":3}]}", OwnFile.class);
        assertEquals("chisel:block/a", file.model.getModelLocation().toString());
        assertEquals(2, file.models.getVariantList().size());
        assertEquals(3, file.models.getVariantList().get(1).getWeight());
    }

    @Test
    void aWholeBlockState() {
        var state = ModelBlockDefinition.GSON.fromJson("{\"variants\":{\"normal\":{\"model\":\"stone\"}}}", ModelBlockDefinition.class);
        assertEquals("minecraft:block/stone", state.getVariant("normal").getVariantList().get(0).getModelLocation().toString());
        assertThrows(com.google.gson.JsonParseException.class, () -> ModelBlockDefinition.GSON.fromJson("{}", ModelBlockDefinition.class));
    }
}
