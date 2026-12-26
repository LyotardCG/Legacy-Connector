package org.kylebeep.legacyconnector.v1_16_5.migrate;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.recipebook.ServerPlaceRecipe;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.world.phys.Vec3;
import org.kylebeep.legacyconnector.v1_20_1.migrate.AbstractGaps1201;
import org.kylebeep.legacyconnector.v1_20_1.migrate.RecipePlacement1201;

/**
 * 1.16's recipe book placement (forward stage A1). 1.16's furnace menus placed recipes with {@code ServerPlaceSmeltingRecipe}, a subclass that put
 * the one ingredient into the input slot; 1.21.1's furnaces place with the plain {@link ServerPlaceRecipe} (mc-classes.tsv renames the subclass to
 * it). {@code recipeClicked} took the recipe; 1.20.2 takes its holder.
 */
public final class RecipePlacement1165 {
    private RecipePlacement1165() {
    }

    /** {@code placer.recipeClicked(player, recipe, placeAll)}: the recipe as the holder the recipe manager knows it by. */
    @SuppressWarnings({"rawtypes", "unchecked"})
    public static void recipeClicked(ServerPlaceRecipe placer, ServerPlayer player, Recipe recipe, boolean placeAll) {
        RecipeHolder holder = AbstractGaps1201.recipeHolder(recipe);
        placer.recipeClicked(player, holder, placeAll);
    }

    /** {@code placer.moveItemToInventory(slot)}: the stack of a menu slot, one item after the other, into the player's inventory (1.14 to 1.16). */
    public static void moveItemToInventory(ServerPlaceRecipe<?, ?> placer, int index) {
        Slot slot = placer.menu.getSlot(index);
        ItemStack stack = slot.getItem();
        while (!stack.isEmpty()) {
            int before = stack.getCount();
            int to = placer.inventory.getSlotWithRemainingSpace(stack);
            if (to == -1) to = placer.inventory.getFreeSlot();
            // 1.16 logged the item it found no room for and removed it all the same; here it stays in the grid
            if (to == -1 || !placer.inventory.add(to, stack.copyWithCount(1))) return;
            slot.remove(1);
            stack = slot.getItem();
            if (!stack.isEmpty() && stack.getCount() >= before) return;
        }
    }

    /**
     * 1.16.5's body of {@code ServerPlaceRecipe.clearGrid()}: every slot up to grid width times height goes back through the placer's own method, the result
     * slot too, except that of the crafting table and of the player's own grid; then the menu clears its contents.
     */
    public static void clearGrid(net.minecraft.world.inventory.RecipeBookMenu<?, ?> menu, LegacyGridReturn1165 own) {
        for (int i = 0; i < menu.getGridWidth() * menu.getGridHeight() + 1; i++) {
            if (i == menu.getResultSlotIndex()
                    && (menu instanceof net.minecraft.world.inventory.CraftingMenu || menu instanceof net.minecraft.world.inventory.InventoryMenu)) continue;
            own.moveItemToInventory(i);
        }
        menu.clearCraftingContent();
    }

    /** {@code furnace.getRecipesToAwardAndPopExperience(level, pos)}: 1.17 takes the server level, the only one 1.16 dropped experience in. */
    public static List<Recipe<?>> usedRecipes(AbstractFurnaceBlockEntity furnace, Level level, Vec3 pos) {
        return level instanceof ServerLevel server ? RecipePlacement1201.usedRecipes(furnace, server, pos) : new ArrayList<>();
    }
}
