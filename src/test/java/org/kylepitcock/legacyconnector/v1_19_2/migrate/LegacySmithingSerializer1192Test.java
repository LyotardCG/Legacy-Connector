package org.kylepitcock.legacyconnector.v1_19_2.migrate;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.SmithingTransformRecipe;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** minecraft:smithing in the 1.19.2 shape, made at run time (ATM7: KubeJS 1.18.2's recipe event looks this serializer up by its old id). */
class LegacySmithingSerializer1192Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        Worldgen1192Test.bootstrap();
    }

    @Test
    void aTemplateLessSmithingRecipeReadsAsTheSmithingTransform() {
        JsonObject legacy = JsonParser.parseString("{\"type\":\"minecraft:smithing\",\"base\":{\"item\":\"minecraft:diamond_sword\"},"
                + "\"addition\":{\"item\":\"minecraft:netherite_ingot\"},\"result\":{\"item\":\"minecraft:netherite_sword\"}}").getAsJsonObject();
        SmithingTransformRecipe recipe = LegacySmithingSerializer1192.INSTANCE.codec().codec().parse(JsonOps.INSTANCE, legacy).getOrThrow();
        assertEquals(Items.NETHERITE_SWORD, recipe.getResultItem(null).getItem());
        assertTrue(recipe.isBaseIngredient(new ItemStack(Items.DIAMOND_SWORD)));
        assertTrue(recipe.isAdditionIngredient(new ItemStack(Items.NETHERITE_INGOT)));
        assertTrue(recipe.isTemplateIngredient(ItemStack.EMPTY), "no template, as the 1.19.2 recipe had no template slot");
        assertEquals("minecraft:smithing_transform", LegacySmithingSerializer1192.modernShape(legacy).get("type").getAsString());
    }
}
