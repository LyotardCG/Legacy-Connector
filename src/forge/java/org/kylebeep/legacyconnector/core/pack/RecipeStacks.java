package org.kylebeep.legacyconnector.core.pack;

import com.google.gson.JsonElement;
import java.util.List;
import java.util.function.Function;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.PartialNBTIngredient;
import org.kylebeep.legacyconnector.forge.compat.data.DataFormat120;

/** A modern stack as recipe JSON. Forge 1.20.1 port: a stack's data is its NBT tag, written as text, so types (an int, a short) and enchantments survive. */
public final class RecipeStacks {
    private RecipeStacks() {}

    /** The result JSON of {@code stack} (item, count, nbt). */
    public static JsonElement encode(ItemStack stack) {
        return DataFormat120.result(stack);
    }

    /** The ingredient that takes this item with (at least) the stack's data. */
    public static JsonElement ingredient(ItemStack stack) {
        return PartialNBTIngredient.of(stack.getItem(), stack.getTag()).toJson();
    }

    /** An ingredient that lists whole stacks, made by {@code kind}. */
    public static JsonElement ingredient(List<ItemStack> stacks, Function<List<ItemStack>, Ingredient> kind) {
        return kind.apply(stacks).toJson();
    }
}
