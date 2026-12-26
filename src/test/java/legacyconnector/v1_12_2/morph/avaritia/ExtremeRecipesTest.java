package legacyconnector.v1_12_2.morph.avaritia;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import legacyconnector.v1_12_2.morph.avaritia.block.BlockResource;
import legacyconnector.v1_12_2.morph.avaritia.recipe.AvaritiaRecipeManager;
import legacyconnector.v1_12_2.morph.avaritia.recipe.extreme.ExtremeShapedRecipe;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.inventory.Container;
import legacyconnector.v1_12_2.net.minecraft.inventory.InventoryCrafting;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.Ingredient;
import legacyconnector.v1_12_2.net.minecraft.util.ResourceLocation;
import legacyconnector.v1_12_2.net.minecraftforge.common.crafting.CraftingHelper.ShapedPrimer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** The 9x9 table's recipes of 1.12.2 code, without the native mod: its items, its blocks and the craft itself need a running game. */
class ExtremeRecipesTest {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
    }

    /** A stick and, right of it, a diamond. */
    private static ExtremeShapedRecipe recipe() {
        ShapedPrimer primer = new ShapedPrimer();
        primer.width = 2;
        primer.height = 1;
        primer.input.add(Ingredient.fromItem(Items.STICK));
        primer.input.add(Ingredient.fromItem(Items.DIAMOND));
        return new ExtremeShapedRecipe(new ItemStack(Items.DIAMOND, 3), primer);
    }

    private static InventoryCrafting grid(int stick, int diamond) {
        var grid = new InventoryCrafting(new Container() {
            @Override public boolean canInteractWith(legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player) { return true; }
            @Override public void onCraftMatrixChanged(legacyconnector.v1_12_2.net.minecraft.inventory.IInventory inventory) { }
        }, 9, 9);
        grid.setInventorySlotContents(stick, new ItemStack(Items.STICK));
        grid.setInventorySlotContents(diamond, new ItemStack(Items.DIAMOND));
        return grid;
    }

    @Test
    void aPatternFitsAnywhereAndMirrored() {
        ExtremeShapedRecipe recipe = recipe();
        assertTrue(recipe.matches(grid(0, 1), null));
        assertTrue(recipe.matches(grid(79, 80), null));
        assertFalse(recipe.matches(grid(8, 9), null), "not across the edge");
        assertTrue(recipe.matches(grid(41, 40), null));
        recipe.setMirrored(false);
        assertFalse(recipe.matches(grid(41, 40), null));
        assertTrue(recipe.canFit(9, 9));
        assertFalse(recipe.canFit(3, 3));
        assertEquals(3, recipe.getRecipeOutput().getCount());
    }

    @Test
    void aModCanRegisterBeforeThereIsAWorld() {
        ResourceLocation id = new ResourceLocation("extremetest", "panel");
        ExtremeShapedRecipe recipe = recipe();
        recipe.setRegistryName(id);
        assertEquals(id, recipe.getRegistryName());
        var recipes = AvaritiaRecipeManager.EXTREME_RECIPES;
        assertNull(recipes.put(id, recipe));
        assertSame(recipe, recipes.get(id));
        assertTrue(recipes.values().contains(recipe));
        assertSame(recipe, recipes.remove(id));
        assertFalse(recipes.containsKey(id));
    }

    /** The numbers add-ons for the original write: 4 the neutronium ingot, 5 the catalyst, 6 the infinity ingot. */
    @Test
    void theMaterialsAreSubtypesOfOneItem() throws ReflectiveOperationException {
        // two items 1.12.2 has nothing for; what is bound to them would stay for every test after this one
        var first = net.minecraft.world.item.Items.HOST_ARMOR_TRIM_SMITHING_TEMPLATE;
        var catalyst = net.minecraft.world.item.Items.RAISER_ARMOR_TRIM_SMITHING_TEMPLATE;
        try {
            materials(first, catalyst);
        } finally {
            var bound = org.kylebeep.legacyconnector.v1_12_2.bridge.Vanilla1122.class.getDeclaredField("BOUND_VARIANTS");
            bound.setAccessible(true);
            var map = (java.util.Map<?, ?>) bound.get(null);
            map.remove(first);
            map.remove(catalyst);
        }
    }

    private static void materials(net.minecraft.world.item.Item first, net.minecraft.world.item.Item catalyst) {
        var resource = new legacyconnector.v1_12_2.morph.avaritia.item.ItemResource();
        assertEquals("avaritia:resource", String.valueOf(resource.getRegistryName()));
        assertTrue(resource.getHasSubtypes());
        var names = legacyconnector.v1_12_2.morph.avaritia.item.ItemResource.mcc$NATIVE;
        assertEquals("neutron_ingot", names.get(4));
        assertEquals("infinity_catalyst", names.get(5));
        assertEquals("infinity_ingot", names.get(6));
        var items = new java.util.LinkedHashMap<Integer, net.minecraft.world.item.Item>();
        items.put(0, first);
        items.put(5, catalyst);
        org.kylebeep.legacyconnector.v1_12_2.bridge.ItemBridge1122.bindVariants(resource, items);
        assertSame(items.get(5), org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.toModern(new ItemStack(resource, 1, 5)).getItem());
        ItemStack back = org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.fromModern(new net.minecraft.world.item.ItemStack(items.get(5)));
        assertSame(resource, back.getItem());
        assertEquals(5, back.getMetadata());
        org.junit.jupiter.api.Assertions.assertNotNull(org.kylebeep.legacyconnector.v1_12_2.bridge.RecipeBridge1122.ingredientOfStack(new ItemStack(resource, 1, 5)));
        org.junit.jupiter.api.Assertions.assertNull(org.kylebeep.legacyconnector.v1_12_2.bridge.RecipeBridge1122.ingredientOfStack(new ItemStack(resource, 1, 6)),
                "the running mod has no such material: a recipe asks for no other one");
        // a stack somebody has does not vanish for it
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
        var had = org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.fromModern(new net.minecraft.world.item.ItemStack(items.get(5), 3));
        had.setItemDamage(6);
        var stored = org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.toModern(had.copy());
        assertEquals(3, stored.getCount());
        ItemStack again = org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.fromModern(stored);
        assertSame(resource, again.getItem());
        assertEquals(6, again.getMetadata());
    }

    @Test
    void theThreeStorageBlocksAreSubtypes() {
        BlockResource block = new BlockResource();
        assertEquals("avaritia:block_resource", String.valueOf(block.getRegistryName()));
        for (var type : BlockResource.Type.values()) {
            var state = block.getStateFromMeta(type.getMetadata());
            assertSame(type, state.getValue(BlockResource.VARIANT));
            assertEquals(type.getMetadata(), block.damageDropped(state));
        }
        assertSame(BlockResource.Type.NEUTRONIUM, block.getStateFromMeta(9).getValue(BlockResource.VARIANT));
    }
}
