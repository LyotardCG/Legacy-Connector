package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.google.gson.JsonParser;
import com.google.gson.JsonSyntaxException;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.item.crafting.Ingredient;
import legacyconnector.v1_12_2.net.minecraftforge.common.crafting.CompoundIngredient;
import legacyconnector.v1_12_2.net.minecraftforge.common.crafting.CraftingHelper;
import legacyconnector.v1_12_2.net.minecraftforge.common.crafting.IngredientNBT;
import legacyconnector.v1_12_2.net.minecraftforge.common.crafting.JsonContext;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** A JSON array of ingredients: each keeps its own way of matching, the plain ones as one. */
class IngredientArray1122Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        EnchantmentRules1122Test.bootstrap();
    }

    private static Ingredient read(String json) {
        return CraftingHelper.getIngredient(JsonParser.parseString(json), new JsonContext("testmod"));
    }

    private static final String NAMED = "{'type':'minecraft:item_nbt','item':'minecraft:diamond','nbt':'{tier:2}'}";

    @Test
    void aStackWithNbtStillNeedsItsNbt() {
        var both = read("[{'item':'minecraft:stick'}," + NAMED + ",{'item':'minecraft:apple'}]");
        assertSame(CompoundIngredient.class, both.getClass());
        var children = new java.util.ArrayList<>(((CompoundIngredient) both).getChildren());
        assertEquals(2, children.size());
        assertSame(IngredientNBT.class, children.get(0).getClass());
        assertEquals(2, children.get(1).getMatchingStacks().length);
        assertTrue(both.apply(new ItemStack(Items.STICK)));
        assertTrue(both.apply(new ItemStack(Items.APPLE)));
        var diamond = new ItemStack(Items.DIAMOND);
        assertFalse(both.apply(diamond));
        diamond.setTagInfo("tier", new legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagInt(2));
        assertTrue(both.apply(diamond));
    }

    @Test
    void plainOnesAreOneIngredient() {
        var plain = read("[{'item':'minecraft:stick'},{'item':'minecraft:apple'}]");
        assertSame(Ingredient.class, plain.getClass());
        assertEquals(2, plain.getMatchingStacks().length);
        assertSame(IngredientNBT.class, read("[" + NAMED + "]").getClass());
    }

    @Test
    void anEmptyArrayIsAnError() {
        assertThrows(JsonSyntaxException.class, () -> read("[]"));
    }
}
