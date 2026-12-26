package org.kylebeep.legacyconnector.v1_7_10.bridge;

import static org.junit.jupiter.api.Assertions.*;

import java.util.Map;
import java.util.TreeMap;
import legacyconnector.v1_7_10.net.minecraft.enchantment.Enchantment;
import legacyconnector.v1_7_10.net.minecraft.enchantment.EnchantmentData;
import legacyconnector.v1_7_10.net.minecraft.enchantment.EnchantmentHelper;
import legacyconnector.v1_7_10.net.minecraft.enchantment.EnumEnchantmentType;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.ItemEnchantedBook;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_7_10.net.minecraft.nbt.NBTTagList;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.enchantment.ItemEnchantments;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.kylebeep.legacyconnector.core.EnchantmentWorld;

/** The enchantments of a stack in a 1.7.10 mod's tag ({@code ench}, {@code StoredEnchantments}) and in the game's components are the same ones, both ways. */
class EnchantmentNbt1710Test {
    private static final String SHARPNESS = "minecraft:sharpness", UNBREAKING = "minecraft:unbreaking", MENDING = "minecraft:mending";
    private static final int SHARP = 16, UNBREAK = 34;
    private EnchantmentWorld world;

    @BeforeAll
    static void bootstrap() throws Exception {
        EnchantmentRules1710Test.bootstrap();
    }

    @BeforeEach
    void enterWorld() {
        world = new EnchantmentWorld(SHARPNESS, UNBREAKING, MENDING).join();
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

        ItemStack stack() {
            return new ItemStack(this == BOOK ? Items.enchanted_book : Items.diamond_sword, 1, 0);
        }

        /** A stack a mod enchanted through the tag. */
        ItemStack with(int id, int level) {
            ItemStack stack = stack();
            NBTTagCompound tag = new NBTTagCompound();
            tag.setTag(key, list(id, level));
            stack.setTagCompound(tag);
            return stack;
        }

        /** The enchantments a mod reads from the tag. */
        Map<Integer, Integer> read(ItemStack stack) {
            Map<Integer, Integer> out = new TreeMap<>();
            NBTTagCompound tag = stack.getTagCompound();
            NBTTagList list = tag == null ? new NBTTagList() : tag.getTagList(key, 10);
            for (int i = 0; i < list.tagCount(); i++) out.put((int) list.getCompoundTagAt(i).getShort("id"), (int) list.getCompoundTagAt(i).getShort("lvl"));
            return out;
        }
    }

    private static NBTTagList list(int... idsAndLevels) {
        NBTTagList list = new NBTTagList();
        for (int i = 0; i < idsAndLevels.length; i += 2) list.appendTag(entry(idsAndLevels[i], idsAndLevels[i + 1]));
        return list;
    }

    private static NBTTagCompound entry(int id, int level) {
        NBTTagCompound e = new NBTTagCompound();
        e.setShort("id", (short) id);
        e.setShort("lvl", (short) level);
        return e;
    }

    private int level(ItemStack stack, Kind kind, String id) {
        return world.level(stack.mcc$modern(), kind.type(), id);
    }

    // ------------------------------------------------------------------ 1: a later write keeps what the game added

    @ParameterizedTest
    @EnumSource(Kind.class)
    void anotherKeyWrittenLaterKeepsWhatTheGameAdded(Kind kind) {
        ItemStack stack = kind.with(SHARP, 3);
        assertEquals(3, level(stack, kind, SHARPNESS));
        world.enchant(stack.mcc$modern(), kind.type(), MENDING, 1);
        world.enchant(stack.mcc$modern(), kind.type(), SHARPNESS, 4);
        stack.getTagCompound().setInteger("charge", 7);
        assertEquals(1, level(stack, kind, MENDING));
        assertEquals(4, level(stack, kind, SHARPNESS));
        assertEquals(Map.of(SHARP, 4), kind.read(stack));
        assertEquals(7, stack.getTagCompound().getInteger("charge"));
    }

    /** The tag object fetched before the anvil, written after it. */
    @ParameterizedTest
    @EnumSource(Kind.class)
    void aTagHeldSinceBeforeKeepsWhatTheGameAddedAndIsBroughtUpToDate(Kind kind) {
        ItemStack stack = kind.with(SHARP, 3);
        NBTTagCompound held = stack.getTagCompound();
        world.enchant(stack.mcc$modern(), kind.type(), MENDING, 1);
        world.enchant(stack.mcc$modern(), kind.type(), UNBREAKING, 2);
        held.setInteger("charge", 7);
        assertEquals(1, level(stack, kind, MENDING));
        assertEquals(2, level(stack, kind, UNBREAKING));
        assertEquals(3, level(stack, kind, SHARPNESS));
        assertSame(held, stack.getTagCompound(), "the tag that was just written is the stack's tag");
        assertEquals(Map.of(SHARP, 3, UNBREAK, 2), kind.read(stack));
        world.enchant(stack.mcc$modern(), kind.type(), MENDING, 0);
        held.setInteger("charge", 8);
        assertEquals(0, level(stack, kind, MENDING), "the held tag does not bring back what the game took away");
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void aListTheModChangesKeepsWhatItCannotName(Kind kind) {
        ItemStack stack = kind.with(SHARP, 3);
        world.enchant(stack.mcc$modern(), kind.type(), MENDING, 1);
        NBTTagCompound tag = stack.getTagCompound();
        tag.setTag(kind.key, list(UNBREAK, 2));
        assertEquals(1, level(stack, kind, MENDING));
        assertEquals(2, level(stack, kind, UNBREAKING));
        assertEquals(0, level(stack, kind, SHARPNESS));
    }

    /** Mods append an entry first and fill it in afterwards. */
    @ParameterizedTest
    @EnumSource(Kind.class)
    void anEntryFilledInAfterItWasAppendedCounts(Kind kind) {
        ItemStack stack = kind.with(SHARP, 3);
        NBTTagList list = stack.getTagCompound().getTagList(kind.key, 10);
        NBTTagCompound entry = new NBTTagCompound();
        list.appendTag(entry);
        entry.setShort("id", (short) UNBREAK);
        entry.setShort("lvl", (short) 2);
        assertEquals(2, level(stack, kind, UNBREAKING));
        assertEquals(Map.of(SHARP, 3, UNBREAK, 2), kind.read(stack));
    }

    // ------------------------------------------------------------------ 2: reading what the game enchanted

    @ParameterizedTest
    @EnumSource(Kind.class)
    void theTagShowsWhatTheGameEnchanted(Kind kind) {
        ItemStack stack = kind.stack();
        world.enchant(stack.mcc$modern(), kind.type(), SHARPNESS, 2);
        world.enchant(stack.mcc$modern(), kind.type(), MENDING, 1);
        assertTrue(stack.hasTagCompound());
        assertEquals(Map.of(SHARP, 2), kind.read(stack));
        assertSame(stack.getTagCompound(), stack.getTagCompound(), "an unchanged stack answers the same tag");
    }

    @Test
    void theBookItemAndTheHelperReadABookTheGameEnchanted() {
        ItemStack book = Kind.BOOK.stack();
        world.enchant(book.mcc$modern(), DataComponents.STORED_ENCHANTMENTS, SHARPNESS, 2);
        assertEquals(1, ((ItemEnchantedBook) Items.enchanted_book).func_92110_g(book).tagCount());
        assertEquals(Map.of(SHARP, 2), EnchantmentHelper.getEnchantments(book));
    }

    /** 1.7.10's helper stores a book's enchantments in the book, not on it. */
    @Test
    void theHelperStoresEnchantmentsInABook() {
        ItemStack book = Kind.BOOK.stack();
        EnchantmentHelper.setEnchantments(new java.util.LinkedHashMap<>(Map.of(SHARP, 2)), book);
        assertEquals(2, level(book, Kind.BOOK, SHARPNESS));
        assertEquals(0, level(book, Kind.SWORD, SHARPNESS));
        assertEquals(Map.of(SHARP, 2), Kind.BOOK.read(book));
    }

    @Test
    void anOldListDoesNotHideTheGamesLevels() {
        ItemStack sword = Kind.SWORD.with(SHARP, 1);
        world.enchant(sword.mcc$modern(), DataComponents.ENCHANTMENTS, SHARPNESS, 5);
        world.enchant(sword.mcc$modern(), DataComponents.ENCHANTMENTS, UNBREAKING, 3);
        assertEquals(5, EnchantmentHelper.getEnchantmentLevel(SHARP, sword));
        assertEquals(3, EnchantmentHelper.getEnchantmentLevel(UNBREAK, sword));
        // the grindstone
        sword.mcc$modern().set(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY);
        assertEquals(0, EnchantmentHelper.getEnchantmentLevel(SHARP, sword));
    }

    /** Two stacks alike but for their enchantments must not merge; two with the same ones are equal however they got them. */
    @ParameterizedTest
    @EnumSource(Kind.class)
    void tagsAreComparedWithTheEnchantments(Kind kind) {
        ItemStack one = kind.stack(), two = kind.stack();
        world.enchant(one.mcc$modern(), kind.type(), SHARPNESS, 2);
        assertFalse(ItemStack.areItemStackTagsEqual(one, two));
        world.enchant(two.mcc$modern(), kind.type(), SHARPNESS, 3);
        assertFalse(ItemStack.areItemStackTagsEqual(one, two));
        world.enchant(two.mcc$modern(), kind.type(), SHARPNESS, 2);
        assertTrue(ItemStack.areItemStackTagsEqual(one, two));
        assertTrue(ItemStack.areItemStackTagsEqual(one, kind.with(SHARP, 2)));
    }

    /** A storage keeps only id, damage and tag: everything comes back, also what 1.7.10 cannot name. */
    @ParameterizedTest
    @EnumSource(Kind.class)
    void aStackRebuiltFromItsTagHasAllEnchantments(Kind kind) {
        ItemStack stack = kind.with(SHARP, 3);
        world.enchant(stack.mcc$modern(), kind.type(), MENDING, 1);
        ItemStack again = kind.stack();
        again.setTagCompound((NBTTagCompound) stack.getTagCompound().copy());
        assertEquals(3, level(again, kind, SHARPNESS));
        assertEquals(1, level(again, kind, MENDING));
        NBTTagCompound less = (NBTTagCompound) stack.getTagCompound().copy();
        less.removeTag(kind.key);
        again = kind.stack();
        again.setTagCompound(less);
        assertEquals(0, level(again, kind, SHARPNESS));
        assertEquals(1, level(again, kind, MENDING));
    }

    // ------------------------------------------------------------------ 3: removal

    @ParameterizedTest
    @EnumSource(Kind.class)
    void removingTheListRemovesTheEnchantmentsItNamed(Kind kind) {
        ItemStack stack = kind.with(SHARP, 3);
        world.enchant(stack.mcc$modern(), kind.type(), MENDING, 1);
        stack.getTagCompound().removeTag(kind.key);
        assertEquals(0, level(stack, kind, SHARPNESS));
        assertEquals(1, level(stack, kind, MENDING));
        assertEquals(Map.of(), kind.read(stack));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void aNullTagRemovesTheEnchantments(Kind kind) {
        ItemStack stack = kind.with(SHARP, 3);
        stack.setTagCompound(null);
        assertEquals(0, level(stack, kind, SHARPNESS));
        assertFalse(stack.hasTagCompound());
        assertNull(stack.getTagCompound());
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void aTagWithoutTheListRemovesTheEnchantments(Kind kind) {
        ItemStack stack = kind.with(SHARP, 3);
        NBTTagCompound other = new NBTTagCompound();
        other.setInteger("charge", 7);
        stack.setTagCompound(other);
        assertEquals(0, level(stack, kind, SHARPNESS));
        assertEquals(7, stack.getTagCompound().getInteger("charge"));
    }

    // ------------------------------------------------------------------ 4: no world yet

    @ParameterizedTest
    @EnumSource(Kind.class)
    void aListWrittenBeforeAWorldArrivesWithTheWorld(Kind kind) {
        EnchantmentWorld.leave();
        ItemStack stack = kind.with(SHARP, 3);
        ItemStack output = stack.copy(); // a recipe's output, handed out in the world
        ItemStack read = stack.copy();
        assertEquals(Map.of(SHARP, 3), kind.read(stack));
        world.join();
        assertEquals(3, level(stack, kind, SHARPNESS));
        assertEquals(3, level(output, kind, SHARPNESS));
        assertEquals(Map.of(SHARP, 3), kind.read(read));
        assertEquals(3, level(read, kind, SHARPNESS));
    }

    /** Stacks the game loaded with a list that never became a component (saved before, or written by a data pack). */
    @ParameterizedTest
    @EnumSource(Kind.class)
    void aListOnlyInTheCustomDataBecomesTheComponentWhenRead(Kind kind) {
        ItemStack stack = kind.stack();
        var data = new net.minecraft.nbt.CompoundTag();
        data.put(kind.key, list(SHARP, 3).mcc$modern());
        stack.mcc$modern().set(DataComponents.CUSTOM_DATA, CustomData.of(data));
        assertEquals(Map.of(SHARP, 3), kind.read(stack));
        assertEquals(3, level(stack, kind, SHARPNESS));
    }

    // ------------------------------------------------------------------ what a tag can say and a component cannot

    @ParameterizedTest
    @EnumSource(Kind.class)
    void entriesTheGameHasNoPlaceForStayInTheTag(Kind kind) {
        ItemStack stack = kind.stack();
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag(kind.key, list(SHARP, 1000, 251, 2));
        stack.setTagCompound(tag);
        assertEquals(255, level(stack, kind, SHARPNESS));
        assertEquals(Map.of(SHARP, 1000, 251, 2), kind.read(stack.copy()));
        stack.getTagCompound().setInteger("charge", 7);
        assertEquals(Map.of(SHARP, 1000, 251, 2), kind.read(stack.copy()));
    }

    /** An empty list makes an item glint in 1.7.10. */
    @Test
    void anEmptyListStays() {
        ItemStack sword = Kind.SWORD.stack();
        NBTTagCompound tag = new NBTTagCompound();
        tag.setTag("ench", new NBTTagList());
        sword.setTagCompound(tag);
        assertTrue(sword.copy().getTagCompound().hasKey("ench", 9));
    }

    @ParameterizedTest
    @EnumSource(Kind.class)
    void aModsOwnEnchantmentTakesTheSameWay(Kind kind) {
        Enchantment own = new Enchantment(206 + kind.ordinal(), 1, EnumEnchantmentType.weapon) {};
        own.setName("nbt_test_" + kind.ordinal());
        String id = Enchantments1710.modernId(own).toString();
        world = new EnchantmentWorld(SHARPNESS, MENDING, id).join();
        ItemStack stack = kind.stack();
        if (kind == Kind.BOOK) ((ItemEnchantedBook) Items.enchanted_book).addEnchantment(stack, new EnchantmentData(own, 2));
        else stack.addEnchantment(own, 2);
        assertEquals(2, level(stack, kind, id));
        world.enchant(stack.mcc$modern(), kind.type(), id, 3);
        assertEquals(Map.of(own.effectId, 3), kind.read(stack));
    }
}
