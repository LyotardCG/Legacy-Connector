package org.kylebeep.legacyconnector.v1_7_10.adapter;

import com.google.gson.JsonObject;
import legacyconnector.v1_7_10.net.minecraft.item.crafting.IRecipe;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.Level;
import net.minecraftforge.registries.RegistryObject;
import org.kylebeep.legacyconnector.v1_7_10.bridge.RecipeBridge;

/**
 * A shaped legacy recipe that is a SUBCLASS of Forge's ShapedOreRecipe / vanilla ShapedRecipes with its own matching or result logic
 * (Thermal Expansion's machine and machine-upgrade recipes write the machine level and augments into the result's NBT). The pattern is
 * the data pack's, so recipe viewers show it as a normal shaped recipe; matching and the result come from the legacy object.
 */
public final class LegacyShapedCraftingRecipe extends ShapedRecipe {
    public static final RegistryObject<RecipeSerializer<LegacyShapedCraftingRecipe>> SERIALIZER =
            LegacyCraftingRecipe.REGISTER.register("legacy_shaped_recipe", Serializer::new);

    private final int index;
    private final ItemStack base;

    /** {@code from} is the data pack's pattern (a vanilla shaped recipe read from the same JSON). */
    public LegacyShapedCraftingRecipe(ShapedRecipe from, int index) {
        super(from.getId(), from.getGroup(), from.category(), from.getWidth(), from.getHeight(), from.getIngredients(), from.getResultItem(null), false);
        this.base = from.getResultItem(null);
        this.index = index;
    }

    private IRecipe legacy() {
        return RecipeBridge.custom(index);
    }

    @Override
    public boolean matches(CraftingContainer input, Level level) {
        IRecipe r = legacy();
        if (r == null || LegacyCraftingRecipe.isEmpty(input)) return false;
        try {
            return r.matches(LegacyCraftingRecipe.view(input), World.mcc$wrap(level));
        } catch (RuntimeException | LinkageError e) {
            LegacyCraftingRecipe.failed(e);
            return false;
        }
    }

    @Override
    public ItemStack assemble(CraftingContainer input, RegistryAccess registries) {
        IRecipe r = legacy();
        if (r == null) return ItemStack.EMPTY;
        try {
            var out = r.getCraftingResult(LegacyCraftingRecipe.view(input));
            return out == null ? ItemStack.EMPTY : legacyconnector.v1_7_10.net.minecraft.item.ItemStack.mcc$toModern(out);
        } catch (RuntimeException | LinkageError e) {
            LegacyCraftingRecipe.failed(e);
            return ItemStack.EMPTY;
        }
    }

    @Override
    public ItemStack getResultItem(RegistryAccess registries) {
        return base;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER.get();
    }

    private static final class Serializer implements RecipeSerializer<LegacyShapedCraftingRecipe> {
        @Override
        public LegacyShapedCraftingRecipe fromJson(ResourceLocation id, JsonObject json) {
            return new LegacyShapedCraftingRecipe(RecipeSerializer.SHAPED_RECIPE.fromJson(id, json), net.minecraft.util.GsonHelper.getAsInt(json, "index"));
        }

        @Override
        public LegacyShapedCraftingRecipe fromNetwork(ResourceLocation id, FriendlyByteBuf buf) {
            return new LegacyShapedCraftingRecipe(RecipeSerializer.SHAPED_RECIPE.fromNetwork(id, buf), buf.readVarInt());
        }

        @Override
        public void toNetwork(FriendlyByteBuf buf, LegacyShapedCraftingRecipe recipe) {
            RecipeSerializer.SHAPED_RECIPE.toNetwork(buf, recipe);
            buf.writeVarInt(recipe.index);
        }
    }
}
