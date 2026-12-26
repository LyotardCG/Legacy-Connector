package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.Ingredient;

/** A mod's ingredients that decide themselves what they take. */
public final class OwnIngredients1122 {
    private OwnIngredients1122() {}

    /** Takes named items only, and lists nothing. */
    public static class Named extends Ingredient {
        public Named() {
            super(0);
        }

        @Override
        public boolean apply(ItemStack stack) {
            return stack != null && stack.hasDisplayName();
        }
    }

    /** Lists an item and takes it only with a tag, but leaves {@code isSimple} to the game. */
    public static class Tagged extends Ingredient {
        public Tagged(ItemStack stack) {
            super(stack);
        }

        @Override
        public boolean apply(ItemStack stack) {
            return super.apply(stack) && stack.hasTagCompound();
        }
    }

    /** Overrides nothing. */
    public static class Plain extends Ingredient {
        public Plain(ItemStack stack) {
            super(stack);
        }
    }
}
