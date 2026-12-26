package org.kylebeep.legacyconnector.core.recipe;

import com.google.gson.JsonObject;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Legacy crafting may produce more items than one inventory slot can hold. Keep native crafting
 * and inventory handling, carrying the output count separately ({@code {"recipe": <shaped/shapeless>, "count": n}}). */
public final class OversizedCraftingRecipe {
    public static final DeferredRegister<RecipeSerializer<?>> REGISTER = DeferredRegister.create(Registries.RECIPE_SERIALIZER, "legacyconnector");
    public static final RegistryObject<RecipeSerializer<Shaped>> SHAPED = REGISTER.register("oversized_shaped", () -> new RecipeSerializer<>() {
        @Override public Shaped fromJson(ResourceLocation id, JsonObject json) {
            return new Shaped(RecipeSerializer.SHAPED_RECIPE.fromJson(id, GsonHelper.getAsJsonObject(json, "recipe")), positive(GsonHelper.getAsInt(json, "count")));
        }
        @Override public Shaped fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new Shaped(RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf), buf.readVarInt());
        }
        @Override public void toNetwork(FriendlyByteBuf buf, Shaped recipe) {
            RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe);
            buf.writeVarInt(recipe.count);
        }
    });
    public static final RegistryObject<RecipeSerializer<Shapeless>> SHAPELESS = REGISTER.register("oversized_shapeless", () -> new RecipeSerializer<>() {
        @Override public Shapeless fromJson(ResourceLocation id, JsonObject json) {
            return new Shapeless(RecipeSerializer.SHAPELESS_RECIPE.fromJson(id, GsonHelper.getAsJsonObject(json, "recipe")), positive(GsonHelper.getAsInt(json, "count")));
        }
        @Override public Shapeless fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new Shapeless(RecipeSerializer.SHAPELESS_RECIPE.fromNetwork(id, buf), buf.readVarInt());
        }
        @Override public void toNetwork(FriendlyByteBuf buf, Shapeless recipe) {
            RecipeSerializer.SHAPELESS_RECIPE.toNetwork(buf, recipe);
            buf.writeVarInt(recipe.count);
        }
    });
    private OversizedCraftingRecipe() {}

    private static int positive(int count) {
        if (count < 1) throw new IllegalArgumentException("Crafting output count must be positive");
        return count;
    }

    public static final class Shaped extends ShapedRecipe {
        private final int count;
        public Shaped(ShapedRecipe from, int count) {
            super(from.getId(), from.getGroup(), from.category(), from.getWidth(), from.getHeight(), from.getIngredients(),
                    from.getResultItem(null).copyWithCount(positive(count)), from.showNotification());
            this.count = count;
        }
        @Override public RecipeSerializer<?> getSerializer() { return SHAPED.get(); }
    }

    public static final class Shapeless extends ShapelessRecipe {
        private final int count;
        public Shapeless(ShapelessRecipe from, int count) {
            super(from.getId(), from.getGroup(), from.category(), from.getResultItem(null).copyWithCount(positive(count)), from.getIngredients());
            this.count = count;
        }
        @Override public RecipeSerializer<?> getSerializer() { return SHAPELESS.get(); }
    }
}
