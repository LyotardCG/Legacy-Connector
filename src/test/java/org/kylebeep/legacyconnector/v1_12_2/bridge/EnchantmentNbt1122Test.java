package org.kylebeep.legacyconnector.v1_12_2.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import java.util.TreeMap;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagList;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.kylebeep.legacyconnector.core.EnchantmentWorld;

/** The same round as {@code EnchantmentNbt1710Test} for a 1.12.2 mod's live view of a stack. */
class EnchantmentNbt1122Test {
    /** Swift Sneak came after 1.12.2: a 1.12.2 mod cannot name it. */
    private static final String SHARPNESS = "minecraft:sharpness", MENDING = "minecraft:mending", LATER = "minecraft:swift_sneak";
    private static final int SHARP = 16, MEND = 70;
    private EnchantmentWorld world;

    @BeforeAll
    static void bootstrap() throws Exception {
        EnchantmentRules1122Test.bootstrap();
    }

    @BeforeEach
    void enterWorld() {
        world = new EnchantmentWorld(SHARPNESS, MENDING, LATER).join();
    }

    @AfterEach
    void leaveWorld() {
        EnchantmentWorld.leave();
    }

    enum Kind {
        SWORD("ench"), BOOK("StoredEnchantments");

        final String key;

        Kind(String key) {
            this.key = key;
        }

        DataComponentType<ItemEnchantments> type() {
            return this == BOOK ? DataComponents.STORED_ENCHANTMENTS : DataComponents.ENCHANTMENTS;
        }

        net.minecraft.world.item.ItemStack stack() {
            return new net.minecraft.world.item.ItemStack(this == BOOK ? Items.ENCHANTED_BOOK : Items.DIAMOND_SWORD);
        }

        /** A stack a mod enchanted through its tag. */
        net.minecraft.world.item.ItemStack with(int id, int level) {
            var stack = stack();
            NBTTagCompound tag = new NBTTagCompound(), entry = new NBTTagCompound();
            NBTTagList list = new NBTTagList();
            entry.setShort("id", (short) id);
            entry.setShort("lvl", (short) level);
            list.appendTag(entry);
            tag.setTag(key, list);
            ItemStack view = Stacks1122.view(stack);
            view.setTagCompound(tag);
            view.mcc$commit();
            return stack;
        }

        Map<Integer, Integer> read(net.minecraft.world.item.ItemStack stack) {
            Map<Integer, Integer> out = new TreeMap<>();
            NBTTagCompound tag = Stacks1122.view(stack).getTagCompound();
            NBTTagList list = tag == null ? new NBTTagList() : tag.getTagList(key, 10);
            for (int i = 0; i < list.tagCount(); i++) out.put((int) list.getCompoundTagAt(i).getShort("id"), (int) list.getCompoundTagAt(i).getShort("lvl"));
            return out;
        }
    }

    private int level(net.minecraft.world.item.ItemStack stack, Kind kind, String id) {
        return world.level(stack, kind.type(), id);
    }

    private static void write(net.minecraft.world.item.ItemStack stack) {
        ItemStack view = Stacks1122.view(stack);
        view.getTagCompound().setInteger("charge", 7);
        view.mcc$commit();
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void anotherKeyWrittenLaterKeepsWhatTheGameAdded(Kind kind) {
        var stack = kind.with(SHARP, 3);
        assertEquals(3, level(stack, kind, SHARPNESS));
        world.enchant(stack, kind.type(), MENDING, 1);
        world.enchant(stack, kind.type(), LATER, 2);
        world.enchant(stack, kind.type(), SHARPNESS, 4);
        write(stack);
        assertEquals(1, level(stack, kind, MENDING));
        assertEquals(2, level(stack, kind, LATER));
        assertEquals(4, level(stack, kind, SHARPNESS));
        assertEquals(Map.of(SHARP, 4, MEND, 1), kind.read(stack));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void aNullTagRemovesWhatTheTagNamed(Kind kind) {
        var stack = kind.with(SHARP, 3);
        world.enchant(stack, kind.type(), LATER, 2);
        ItemStack view = Stacks1122.view(stack);
        view.setTagCompound(null);
        view.mcc$commit();
        assertEquals(0, level(stack, kind, SHARPNESS));
        assertEquals(2, level(stack, kind, LATER));
    }

    /** The grindstone empties the component; the old list in the custom data must not show the enchantments again. */
    @Test
    void whatTheGrindstoneTookAwayIsGoneForTheModToo() {
        var sword = Kind.SWORD.with(SHARP, 3);
        assertEquals(Map.of(SHARP, 3), Kind.SWORD.read(sword));
        sword.set(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        assertEquals(Map.of(), Kind.SWORD.read(sword));
        assertEquals(Map.of(), Kind.SWORD.read(sword.copy()), "nor for a new view of the stack");
    }
}
