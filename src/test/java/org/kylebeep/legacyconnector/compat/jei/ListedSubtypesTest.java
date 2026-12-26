package org.kylebeep.legacyconnector.compat.jei;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import java.util.List;
import java.util.Map;
import mezz.jei.api.ingredients.subtypes.IIngredientSubtypeInterpreter;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** The stacks of one legacy item that differ in tag or damage are entries of their own in JEI's list. */
class ListedSubtypesTest {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    private static ItemStack tagged(String value) {
        ItemStack stack = new ItemStack(Items.IRON_SWORD);
        CompoundTag tag = new CompoundTag();
        tag.putString("Injection", value);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
        return stack;
    }

    @Test
    void aPlainStackHasNoSubtype() {
        assertEquals(IIngredientSubtypeInterpreter.NONE, ListedSubtypes.of(new ItemStack(Items.IRON_SWORD)));
    }

    @Test
    void tagAndDamageTellStacksApart() {
        ItemStack worn = new ItemStack(Items.IRON_SWORD);
        worn.setDamageValue(5);
        assertNotEquals(ListedSubtypes.of(tagged("a")), ListedSubtypes.of(tagged("b")));
        assertNotEquals(IIngredientSubtypeInterpreter.NONE, ListedSubtypes.of(worn));
        assertEquals(ListedSubtypes.of(tagged("a")), ListedSubtypes.of(tagged("a")));
    }

    @Test
    void theOrderTheDataWasSetInDoesNotMatter() {
        ItemStack first = tagged("a");
        first.set(DataComponents.CUSTOM_NAME, Component.literal("x"));
        first.setDamageValue(3);
        ItemStack second = new ItemStack(Items.IRON_SWORD);
        second.setDamageValue(3);
        second.set(DataComponents.CUSTOM_NAME, Component.literal("x"));
        second.set(DataComponents.CUSTOM_DATA, tagged("a").get(DataComponents.CUSTOM_DATA));
        assertEquals(ListedSubtypes.of(first), ListedSubtypes.of(second));
    }

    @Test
    void hidingAWornStackHidesTheItem() {
        ItemStack worn = new ItemStack(Items.IRON_SWORD);
        worn.setDamageValue(5);
        assertEquals(IIngredientSubtypeInterpreter.NONE, ListedSubtypes.of(ListedSubtypes.hidingAnyDamage(worn)));
    }
}
