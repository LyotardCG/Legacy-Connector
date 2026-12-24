package org.kylepitcock.legacyconnector.mixin;

import legacyconnector.v1_20_1.net.minecraftforge.common.crafting.IIngredientSerializer;
import legacyconnector.v1_20_1.net.minecraftforge.common.crafting.VanillaIngredientSerializer;
import net.minecraft.world.item.crafting.Ingredient;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Forge 1.20.1's {@code Ingredient.getSerializer()}, which NeoForge 1.21.1 dropped (custom ingredients have their own type there), put back so that
 * 1.20.1 mods' injections into it have a target ({@code E} row of {@code mixin-targets.tsv}). It answers what Forge's answered for a plain ingredient,
 * the vanilla serializer; a mod's injection answers its own ingredient classes that extend {@code Ingredient} without overriding it (a library that
 * keeps its ingredients loader-neutral hands Forge their serializer this way). {@code CraftingHelper.serializerOf} asks it when the class does not
 * declare one, so writing such an ingredient to the network or to JSON uses its serializer. Public, as Forge's was: mods call it from their own
 * classes (a material sync packet writing its ingredients at login), and a 1.20.1 ingredient class declaring its own overrides it.
 */
@Mixin(value = Ingredient.class, priority = 100)
public abstract class IngredientSerializerLegacy1201Mixin {
    public IIngredientSerializer<? extends Ingredient> getSerializer() {
        return VanillaIngredientSerializer.INSTANCE;
    }
}
