package legacyconnector.v1_12_2.mezz.jei.ingredients;

import java.util.Comparator;
import legacyconnector.v1_12_2.mezz.jei.gui.ingredients.IIngredientListElement;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;

/** JEI 4's (1.12.2) order of the list: Minecraft first, then the mods by name; in one mod the items first, each kind in its own order. */
@SuppressWarnings("rawtypes")
public final class IngredientListElementComparator implements Comparator<IIngredientListElement> {
    public static final IngredientListElementComparator INSTANCE = new IngredientListElementComparator();

    private IngredientListElementComparator() {
    }

    @Override
    public int compare(IIngredientListElement a, IIngredientListElement b) {
        String modA = a.getModNameForSorting(), modB = b.getModNameForSorting();
        if (!modA.equals(modB)) return modA.equals("Minecraft") ? -1 : modB.equals("Minecraft") ? 1 : modA.compareTo(modB);
        boolean itemA = a.getIngredient() instanceof ItemStack, itemB = b.getIngredient() instanceof ItemStack;
        if (itemA != itemB) return itemA ? -1 : 1;
        return Integer.compare(a.getOrderIndex(), b.getOrderIndex());
    }
}
