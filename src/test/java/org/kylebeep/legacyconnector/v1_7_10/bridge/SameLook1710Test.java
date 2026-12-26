package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.Items;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** What an old mod saves of the game's items (a machine's slots, a bag) is the same item when it reads it again. */
class SameLook1710Test {
    @BeforeAll
    static void boot() {
        GameForTests.boot();
        org.kylebeep.legacyconnector.core.data.TestComponents.bindLegacyMeta();
    }

    private static NBTTagCompound saved(net.minecraft.world.item.Item item) {
        return ItemStack.mcc$wrap(new net.minecraft.world.item.ItemStack(item, 3)).writeToNBT(new NBTTagCompound());
    }

    private static net.minecraft.world.item.ItemStack read(NBTTagCompound tag) {
        return ItemStack.mcc$toModern(ItemStack.loadItemStackFromNBT(tag));
    }

    @Test
    void everyItemOfTheGameComesBack() {
        List<String> wrong = new ArrayList<>();
        for (var item : BuiltInRegistries.ITEM) {
            var id = BuiltInRegistries.ITEM.getKey(item);
            if (item == Items.AIR || !id.getNamespace().equals("minecraft")) continue;
            var back = read(saved(item));
            if (back.getItem() != item || back.getCount() != 3) wrong.add(id.getPath() + " -> " + back);
        }
        assertEquals(List.of(), wrong);
    }

    /** A mod that writes another damage into the tag means that one. */
    @Test
    void whatAModChangedInTheTagCounts() {
        NBTTagCompound tag = saved(Items.WHITE_WOOL);
        tag.setShort("Damage", (short) 14);
        assertSame(Items.RED_WOOL, read(tag).getItem());
        tag = saved(Items.DEEPSLATE_IRON_ORE);
        assertSame(Items.DEEPSLATE_IRON_ORE, read(tag).getItem());
        tag.setString("mcc:legacy", "minecraft:gold_ore");
        assertSame(Items.GOLD_ORE, read(tag).getItem());
    }
}
