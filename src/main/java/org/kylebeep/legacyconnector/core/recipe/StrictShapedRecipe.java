package org.kylebeep.legacyconnector.core.recipe;

import com.google.gson.JsonObject;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.RegistryObject;

/** Vanilla shaped-recipe data and behavior, matching the authored orientation only (vanilla also tries the mirrored pattern). */
public final class StrictShapedRecipe extends ShapedRecipe {
    public static final DeferredRegister<RecipeSerializer<?>> REGISTER = DeferredRegister.create(Registries.RECIPE_SERIALIZER, "legacyconnector");
    public static final RegistryObject<RecipeSerializer<StrictShapedRecipe>> SERIALIZER =
            REGISTER.register("strict_shaped", () -> new RecipeSerializer<>() {
                @Override public StrictShapedRecipe fromJson(ResourceLocation id, JsonObject json) {
                    return new StrictShapedRecipe(RecipeSerializer.SHAPED_RECIPE.fromJson(id, json));
                }
                @Override public StrictShapedRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
                    return new StrictShapedRecipe(RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf));
                }
                @Override public void toNetwork(FriendlyByteBuf buf, StrictShapedRecipe recipe) {
                    RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe);
                }
            });

    public StrictShapedRecipe(ShapedRecipe from) {
        super(from.getId(), from.getGroup(), from.category(), from.getWidth(), from.getHeight(), from.getIngredients(), from.getResultItem(null),
                from.showNotification());
    }

    @Override public boolean matches(CraftingContainer input, Level level) {
        for (int x = 0; x <= input.getWidth() - getWidth(); x++) {
            for (int y = 0; y <= input.getHeight() - getHeight(); y++) {
                if (matchesAt(input, x, y)) return true;
            }
        }
        return false;
    }

    private boolean matchesAt(CraftingContainer input, int dx, int dy) {
        for (int x = 0; x < input.getWidth(); x++) {
            for (int y = 0; y < input.getHeight(); y++) {
                int px = x - dx, py = y - dy;
                var stack = input.getItem(x + y * input.getWidth());
                boolean inside = px >= 0 && py >= 0 && px < getWidth() && py < getHeight();
                if (inside ? !getIngredients().get(px + py * getWidth()).test(stack) : !stack.isEmpty()) return false;
            }
        }
        return true;
    }

    @Override public RecipeSerializer<?> getSerializer() { return SERIALIZER.get(); }
}
