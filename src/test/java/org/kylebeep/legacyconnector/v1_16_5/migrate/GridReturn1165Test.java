package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.player.StackedContents;
import net.minecraft.world.inventory.RecipeBookMenu;
import net.minecraft.world.inventory.RecipeBookType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.16.5's clearGrid order for a placer with its own {@code moveItemToInventory(slot)}. */
class GridReturn1165Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static final class ModMenu extends RecipeBookMenu<CraftingInput, CraftingRecipe> {
        private final List<String> done;

        ModMenu(List<String> done) {
            super(null, 0);
            this.done = done;
        }

        @Override public void fillCraftSlotsStackedContents(StackedContents contents) {}
        @Override public void clearCraftingContent() { done.add("cleared"); }
        @Override public boolean recipeMatches(RecipeHolder<CraftingRecipe> recipe) { return false; }
        @Override public int getResultSlotIndex() { return 0; }
        @Override public int getGridWidth() { return 2; }
        @Override public int getGridHeight() { return 1; }
        @Override public int getSize() { return 3; }
        @Override public RecipeBookType getRecipeBookType() { return RecipeBookType.CRAFTING; }
        @Override public boolean shouldMoveToInventory(int slot) { return slot != 0; }
        @Override public ItemStack quickMoveStack(Player player, int slot) { return ItemStack.EMPTY; }
        @Override public boolean stillValid(Player player) { return true; }
    }

    @Test
    void everySlotOfAModsMenuGoesThroughThePlacer() {
        List<String> done = new ArrayList<>();
        RecipePlacement1165.clearGrid(new ModMenu(done), slot -> done.add("slot " + slot));
        assertEquals(List.of("slot 0", "slot 1", "slot 2", "cleared"), done);
    }
}
