package org.kylepitcock.legacyconnector.v1_16_5.migrate;

import net.minecraft.core.registries.Registries;
import net.minecraft.data.recipes.RecipeCategory;
import net.minecraft.data.recipes.ShapelessRecipeBuilder;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.ItemLike;
import org.kylepitcock.legacyconnector.v1_17_1.migrate.NamedTag1171;
import org.kylepitcock.legacyconnector.v1_17_1.migrate.Tag1171;

/**
 * 1.16's shapeless recipe builder members (forward stage A1, mc-calls.tsv block {@code r10-other-mc}; the shaped builder's are in
 * {@link Recipes1165}). 1.18 took tag keys where 1.16 took tags, 1.19.3 added the recipe book category (1.16 had none: MISC, as for the factories).
 */
public final class RecipeBuilders1165 {
    private RecipeBuilders1165() {
    }

    /** 1.16's {@code new ShapelessRecipeBuilder(result, count)}. */
    public static ShapelessRecipeBuilder newShapeless(ItemLike result, int count) {
        return new ShapelessRecipeBuilder(RecipeCategory.MISC, result, count);
    }

    /** 1.16's {@code builder.requires(tag)}: the tag's ingredient (by its key when the tag has a name, else its items). */
    public static ShapelessRecipeBuilder requires(ShapelessRecipeBuilder builder, Tag1171<Item> tag) {
        if (tag instanceof NamedTag1171<Item> n) return builder.requires(n.key());
        if (tag instanceof Tag1171.Named<Item> n) return builder.requires(TagKey.create(Registries.ITEM, n.getName()));
        return builder.requires(Ingredient.of(tag.getValues().stream().map(ItemStack::new)));
    }
}
