package legacyconnector.v1_12_2.net.minecraftforge.common.brewing;

import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionBrewing;
import org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122;

/** Vanilla's brewing (potion mixes and container changes): the game's own brewing table (static in 1.20.1). */
public class VanillaBrewingRecipe implements IBrewingRecipe {
    @Override
    public boolean isInput(ItemStack stack) {
        var item = Stacks1122.toModern(stack).getItem();
        return item == net.minecraft.world.item.Items.POTION || item == net.minecraft.world.item.Items.SPLASH_POTION
                || item == net.minecraft.world.item.Items.LINGERING_POTION || item == net.minecraft.world.item.Items.GLASS_BOTTLE;
    }

    @Override
    public boolean isIngredient(ItemStack stack) {
        return PotionBrewing.isIngredient(Stacks1122.toModern(stack));
    }

    @Override
    public ItemStack getOutput(ItemStack input, ItemStack ingredient) {
        if (input.isEmpty() || ingredient.isEmpty() || !isIngredient(ingredient)) return ItemStack.EMPTY;
        var modernInput = Stacks1122.toModern(input);
        var modernIngredient = Stacks1122.toModern(ingredient);
        if (!PotionBrewing.hasMix(modernInput, modernIngredient)) return ItemStack.EMPTY;
        return Stacks1122.fromModern(PotionBrewing.mix(modernIngredient, modernInput));
    }
}
