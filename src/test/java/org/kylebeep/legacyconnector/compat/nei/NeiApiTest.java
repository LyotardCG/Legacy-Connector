package org.kylebeep.legacyconnector.compat.nei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.codechicken.lib.vec.Rectangle4i;
import legacyconnector.v1_7_10.codechicken.nei.ItemStackMap;
import legacyconnector.v1_7_10.codechicken.nei.ItemStackSet;
import legacyconnector.v1_7_10.codechicken.nei.LayoutManager;
import legacyconnector.v1_7_10.codechicken.nei.NEIClientConfig;
import legacyconnector.v1_7_10.codechicken.nei.PositionedStack;
import legacyconnector.v1_7_10.codechicken.nei.api.API;
import legacyconnector.v1_7_10.codechicken.nei.api.ItemFilter;
import legacyconnector.v1_7_10.codechicken.nei.api.ItemInfo;
import legacyconnector.v1_7_10.codechicken.nei.config.DataDumper;
import legacyconnector.v1_7_10.codechicken.nei.config.OptionToggleButton;
import legacyconnector.v1_7_10.codechicken.nei.guihook.GuiContainerManager;
import legacyconnector.v1_7_10.codechicken.nei.guihook.IContainerSlotClickHandler;
import legacyconnector.v1_7_10.codechicken.nei.recipe.BrewingRecipeHandler;
import legacyconnector.v1_7_10.codechicken.nei.recipe.FurnaceRecipeHandler;
import legacyconnector.v1_7_10.net.minecraft.client.gui.inventory.GuiContainer;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.inventory.Slot;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import net.neoforged.fml.loading.FMLPaths;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.kylebeep.legacyconnector.GameForTests;
import org.kylebeep.legacyconnector.v1_7_10.bridge.LibraryTwins;

/** NEI's API as mods' plugins use it, answered without NEI. */
class NeiApiTest {
    @BeforeAll
    static void boot(@TempDir Path gameDir) {
        GameForTests.boot();
        if (FMLPaths.GAMEDIR.get() == null) FMLPaths.loadAbsolutePaths(gameDir);
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    @AfterAll
    static void leaveNothingBehind() {
        BrewingRecipeHandler.ingredients.clear();
        BrewingRecipeHandler.apotions.clear();
        NEIClientConfig.global.config.removeTag("tools");
        NEIClientConfig.global.config.removeTag("testmod");
    }

    private static ItemStack dye(int damage, String tag) {
        ItemStack s = new ItemStack(Items.dye, 1, damage);
        if (tag != null) {
            NBTTagCompound nbt = new NBTTagCompound();
            nbt.setString("k", tag);
            s.setTagCompound(nbt);
        }
        return s;
    }

    @Test
    void aStackMapKnowsExactAndOpenKeys() {
        ItemStackMap<String> map = new ItemStackMap<>();
        map.put(dye(3, null), "exact");
        assertEquals("exact", map.get(dye(3, null)));
        assertNull(map.get(dye(4, null)));
        assertNull(map.get(dye(3, "a")));
        map.put(dye(32767, "a"), "tag");
        assertEquals("tag", map.get(dye(9, "a")));
        ItemStack damage = dye(3, null);
        damage.setTagCompound(ItemStackMap.WILDCARD_TAG);
        map.put(damage, "damage");
        assertEquals("damage", map.get(dye(3, "b")));
        assertEquals("damage", map.get(dye(3, "a")), "the damage goes before the tag");
        map.put(ItemStackMap.wildcard(Items.dye), "item");
        assertEquals("item", map.get(dye(3, null)));
        assertEquals(4, map.size());
        assertEquals("item", map.remove(ItemStackMap.wildcard(Items.dye)));
        assertEquals("damage", map.get(dye(3, null)));
        assertEquals(3, map.keys().size());
    }

    @Test
    void aStackSetHoldsAddsAndRemoves() {
        ItemStackSet set = new ItemStackSet();
        ItemStack red = dye(1, null);
        set.add(red);
        assertTrue(set.contains(dye(1, null)));
        assertFalse(set.contains(dye(2, null)));
        assertSame(red, set.remove(dye(1, null)));
        assertTrue(set.isEmpty());
        assertTrue(ItemStackSet.of(Items.dye).matches(dye(7, "x")));
    }

    @Test
    void hiddenItemsAreOneListForTheApiAndTheViewer() {
        ItemStack stack = dye(5, null);
        API.hideItem(stack);
        assertTrue(ItemInfo.hiddenItems.contains(dye(5, null)));
        int hidden = NeiBridge.hiddenItems().size();
        ItemInfo.hiddenItems.remove(dye(5, null));
        assertEquals(hidden - 1, NeiBridge.hiddenItems().size());
        assertFalse(ItemInfo.hiddenItems.contains(dye(5, null)));
    }

    @Test
    void theSearchFieldTypesOnlyWithTheFocus() {
        var field = LayoutManager.searchField;
        field.setText("");
        field.setFocus(false);
        assertFalse(field.handleKeyPress(30, 'a'));
        field.setFocus(true);
        assertTrue(field.focused());
        assertSame(field, LayoutManager.getInputFocused());
        assertTrue(field.handleKeyPress(30, 'a'));
        assertTrue(field.handleKeyPress(48, 'b'));
        assertEquals("ab", field.text());
        assertTrue(field.handleKeyPress(14, (char) 8));
        assertEquals("a", field.text());
        assertEquals("a", NEIClientConfig.getSearchExpression());
        assertTrue(field.handleKeyPress(28, '\r'));
        assertFalse(field.focused());
        field.setText("");
    }

    @Test
    void theQuantityFieldTakesNumbersOnly() {
        var field = LayoutManager.quantity;
        field.setText("");
        field.setFocus(true);
        field.handleKeyPress(3, '2');
        field.handleKeyPress(30, 'a');
        field.handleKeyPress(6, '5');
        assertEquals(25, NEIClientConfig.getItemQuantity());
        field.setFocus(false);
        assertEquals("25", field.text());
        field.setText("0");
    }

    @Test
    void anOptionGetsItsNamesAndTagFromTheList() {
        DataDumper dumper = new DataDumper("tools.dump.testthing") {
            @Override
            public String[] header() {
                return new String[] {"a", "b"};
            }

            @Override
            public Iterable<String[]> dump(int mode) {
                return List.of();
            }
        };
        API.addOption(dumper);
        assertEquals("nei.options.tools.dump.testthing", dumper.fullName());
        assertEquals("nei.options.x", dumper.namespaced("x"));
        assertEquals("tools.dump.testthing", dumper.getTag().qualifiedname);
        assertEquals(0, dumper.getMode());
        dumper.getTag().setIntValue(2);
        assertEquals(2, NEIClientConfig.getIntSetting("tools.dump.testthing"));
        assertSame(dumper, NEIClientConfig.getOptionList().getOption("tools.dump.testthing"));
        assertNull(dumper.slot);
        assertEquals("a,\"b,\"\"c\"", DataDumper.concat(new String[] {"a", "b,\"c"}));

        OptionToggleButton toggle = new OptionToggleButton("testmod.flag", true);
        API.addOption(toggle);
        NEIClientConfig.global.config.getTag("testmod.flag").getBooleanValue(true);
        assertTrue(toggle.state());
        toggle.onClick(0);
        assertFalse(NEIClientConfig.getBooleanSetting("testmod.flag"));
    }

    @Test
    void slotClickHandlersRunNewestFirstAndEachIsTold() {
        List<String> calls = new ArrayList<>();
        class Handler implements IContainerSlotClickHandler {
            final String name;

            Handler(String name) {
                this.name = name;
            }

            @Override
            public void beforeSlotClick(GuiContainer gui, int slotIndex, int button, Slot slot, int modifier) {
                calls.add("before " + name);
            }

            @Override
            public boolean handleSlotClick(GuiContainer gui, int slotIndex, int button, Slot slot, int modifier, boolean eventconsumed) {
                calls.add(name + " " + slotIndex + " " + eventconsumed);
                return true;
            }

            @Override
            public void afterSlotClick(GuiContainer gui, int slotIndex, int button, Slot slot, int modifier) {
                calls.add("after " + name);
            }
        }
        assertFalse(GuiContainerManager.mcc$hasSlotClickHandlers());
        Handler first = new Handler("first"), second = new Handler("second");
        GuiContainerManager.addSlotClickHandler(first);
        GuiContainerManager.addSlotClickHandler(second);
        try {
            assertTrue(GuiContainerManager.mcc$hasSlotClickHandlers());
            GuiContainerManager manager = new GuiContainerManager(null);
            manager.handleMouseClick(null, 7, 0, 1);
            assertEquals(List.of("before second", "before first", "second 7 false", "first 7 true", "after second", "after first"), calls);
        } finally {
            GuiContainerManager.slotClickHandlers.remove(first);
            GuiContainerManager.slotClickHandlers.remove(second);
        }
    }

    @Test
    void withoutAScreenThereIsNoManager() {
        assertNull(GuiContainerManager.getManager());
    }

    @Test
    void theNameHasItsRaritysColour() {
        List<String> lines = GuiContainerManager.itemDisplayNameMultiline(dye(1, null), null, false);
        assertTrue(lines.get(0).startsWith("\u00a7f"), lines.get(0));
        assertFalse(GuiContainerManager.concatenatedDisplayName(dye(1, null), false).contains("\u00a7"));
    }

    @Test
    void aSmeltingPairStandsAtTheFurnacesSlots() {
        FurnaceRecipeHandler handler = new FurnaceRecipeHandler();
        ItemStack in = new ItemStack(Items.dye, 5, 0);
        FurnaceRecipeHandler.SmeltingPair pair = handler.new SmeltingPair(in, new ItemStack(Items.dye, 1, 1));
        assertEquals(1, ItemStack.mcc$get$stackSize(in));
        assertEquals(111, pair.getResult().relx);
        assertEquals(24, pair.getResult().rely);
        assertEquals(51, pair.getIngredients().get(0).relx);
    }

    @Test
    void theFurnaceHandlersLookupsAreThereForMachinesThatExtendIt() {
        class Machine extends FurnaceRecipeHandler {
        }
        FurnaceRecipeHandler machine = new Machine();
        machine.loadCraftingRecipes("smelting");
        assertEquals(0, machine.numRecipes(), "everything is only listed by the furnace's own handler");
        machine.loadCraftingRecipes("item", new ItemStack(Items.iron_ingot));
        int iron = machine.numRecipes(); // the ore, and what the game itself smelts to iron (raw iron)
        assertTrue(iron >= 1);
        for (int i = 0; i < iron; i++) assertSame(Items.iron_ingot, machine.getResultStack(i).item.getItem());
        machine.loadUsageRecipes("item", new ItemStack(Items.clay_ball));
        assertEquals(iron + 1, machine.numRecipes());
        assertSame(Items.brick, machine.getResultStack(iron).item.getItem());
        FurnaceRecipeHandler furnace = new FurnaceRecipeHandler();
        furnace.loadUsageRecipes("fuel");
        assertTrue(furnace.numRecipes() > 10);
    }

    @Test
    void theStackLookedUpIsShownWithItsDamageAndTag() {
        FurnaceRecipeHandler handler = new FurnaceRecipeHandler();
        FurnaceRecipeHandler.SmeltingPair pair = handler.new SmeltingPair(dye(4, null), dye(1, null));
        PositionedStack slot = new PositionedStack(List.of(new ItemStack(Items.clay_ball), dye(32767, null)), 0, 0, false);
        pair.setIngredientPermutation(List.of(slot), dye(4, "x"));
        assertSame(Items.dye, slot.item.getItem());
        assertEquals(4, slot.item.getItemDamage());
        assertEquals("x", slot.item.getTagCompound().getString("k"));
        assertEquals(2, slot.items.length, "the alternatives stay");
        assertNull(slot.items[1].getTagCompound());
    }

    @Test
    void brewingIsSearchedFromTheWaterBottle() {
        BrewingRecipeHandler.ingredients.add(new ItemStack(Items.nether_wart));
        BrewingRecipeHandler.ingredients.add(new ItemStack(Items.sugar));
        BrewingRecipeHandler.searchPotions();
        // water + wart = awkward (16), awkward + sugar = speed (8194)
        assertTrue(BrewingRecipeHandler.apotions.stream().anyMatch(r -> r.precursorPotion.item.getItemDamage() == 0 && r.result.item.getItemDamage() == 16));
        assertTrue(BrewingRecipeHandler.apotions.stream().anyMatch(r -> r.precursorPotion.item.getItemDamage() == 16 && r.result.item.getItemDamage() == 8194));
    }

    @Test
    void aSubsetOfStacksReadsItsStacks() {
        API.addSubset("test.dyes", List.of(dye(1, null)));
        assertThrows(NullPointerException.class, () -> API.addSubset("test.none", (Iterable<ItemStack>) null));
        ItemFilter all = ItemFilter.ALL;
        assertTrue(all.matches(null));
    }

    /** A library's own rectangle: same name, same public numbers. */
    public static class Twin {
        public static class Rectangle4i {
            public int x, y, w, h;
        }
    }

    @Test
    void aRectangleBecomesTheLibrarysOwn() {
        Object out = LibraryTwins.to(new Rectangle4i(1, 2, 3, 4), Twin.Rectangle4i.class);
        Twin.Rectangle4i r = (Twin.Rectangle4i) out;
        assertNotNull(r);
        assertEquals(List.of(1, 2, 3, 4), List.of(r.x, r.y, r.w, r.h));
        assertNull(LibraryTwins.to(null, Twin.Rectangle4i.class));
        assertNull(LibraryTwins.to("text", Twin.Rectangle4i.class));
    }
}
