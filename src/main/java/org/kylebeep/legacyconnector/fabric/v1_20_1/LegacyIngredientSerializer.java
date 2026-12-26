package org.kylebeep.legacyconnector.fabric.v1_20_1;

import com.google.gson.JsonObject;
import net.fabricmc.fabric.api.recipe.v1.ingredient.CustomIngredient;
import net.minecraft.network.FriendlyByteBuf;

/** The 1.20.1 methods of Fabric API's {@code CustomIngredientSerializer}: JSON and buffer where 1.21.1 asks for codecs. */
public interface LegacyIngredientSerializer {
    CustomIngredient read(JsonObject json);

    void write(JsonObject json, CustomIngredient ingredient);

    CustomIngredient read(FriendlyByteBuf buf);

    void write(FriendlyByteBuf buf, CustomIngredient ingredient);
}
