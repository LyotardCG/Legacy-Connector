package org.kylebeep.legacyconnector.v1_20_1.migrate;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.recipebook.ServerPlaceRecipe;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.Vec3;

/** Recipe book placement and furnace recipe awards as 1.14 to 1.20.1 mods call them: single items, recipes instead of holders. */
public final class RecipePlacement1201 {
    private RecipePlacement1201() {}

    /** {@code placer.moveItemToGrid(slot, stack)}: one item like {@code stack} from the player's inventory into the slot; nothing when there is none. */
    public static void moveItemToGrid(ServerPlaceRecipe<?, ?> placer, Slot slot, ItemStack stack) {
        Inventory inventory = placer.inventory;
        int from = inventory.findSlotMatchingUnusedItem(stack);
        if (from == -1) return;
        ItemStack one = inventory.removeItem(from, 1);
        if (one.isEmpty()) return;
        if (slot.getItem().isEmpty()) slot.set(one);
        else slot.getItem().grow(1);
    }

    /** A placer with its own {@code moveItemToGrid(slot, stack)}. */
    public interface OneItem {
        void moveItemToGrid(Slot slot, ItemStack stack);
    }

    /** 1.21.1's {@code moveItemToGrid(slot, stack, count)} of such a placer: asked once for each item, as 1.20.1's {@code addItemToSlot} did; nothing is left. */
    public static int moveItems(Object placer, Slot slot, ItemStack stack, int count) {
        for (int i = 0; i < count; i++) ((OneItem) placer).moveItemToGrid(slot, stack);
        return 0;
    }

    /** {@code furnace.getRecipesToAwardAndPopExperience(level, pos)}: the recipes of the holders 1.21.1 answers. */
    public static List<Recipe<?>> usedRecipes(AbstractFurnaceBlockEntity furnace, ServerLevel level, Vec3 pos) {
        List<Recipe<?>> recipes = new ArrayList<>();
        for (RecipeHolder<?> holder : furnace.getRecipesToAwardAndPopExperience(level, pos)) recipes.add(holder.value());
        return recipes;
    }
}
