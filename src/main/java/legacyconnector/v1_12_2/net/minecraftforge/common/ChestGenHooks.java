package legacyconnector.v1_12_2.net.minecraftforge.common;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.WeightedRandom;
import legacyconnector.v1_12_2.net.minecraft.util.WeightedRandomChestContent;

/**
 * Forge 1.8.9's structure-chest loot categories, for the mods of that version. The additions are served back to legacy code and become an extra pool
 * of the modern loot table of the same structure ({@code ChestLoot189}).
 */
public class ChestGenHooks {
    public static final String MINESHAFT_CORRIDOR = "mineshaftCorridor";
    public static final String PYRAMID_DESERT_CHEST = "pyramidDesertyChest";
    public static final String PYRAMID_JUNGLE_CHEST = "pyramidJungleChest";
    public static final String PYRAMID_JUNGLE_DISPENSER = "pyramidJungleDispenser";
    public static final String STRONGHOLD_CORRIDOR = "strongholdCorridor";
    public static final String STRONGHOLD_LIBRARY = "strongholdLibrary";
    public static final String STRONGHOLD_CROSSING = "strongholdCrossing";
    public static final String VILLAGE_BLACKSMITH = "villageBlacksmith";
    public static final String BONUS_CHEST = "bonusChest";
    public static final String DUNGEON_CHEST = "dungeonChest";

    private static final HashMap<String, ChestGenHooks> CHEST_INFO = new HashMap<>();

    static {
        org.kylebeep.legacyconnector.v1_8_9.bridge.ChestLoot189.used();
    }

    /** A category's list as handed out: a chest filled from it unchanged gets the category's modern loot table. */
    private static final class CategoryItems extends ArrayList<WeightedRandomChestContent> {
        private final transient String category;
        private final int handedOut;

        CategoryItems(String category, java.util.List<WeightedRandomChestContent> items) {
            super(items);
            this.category = category;
            this.handedOut = items.size();
        }
    }

    /** The category an item list came from, or null (a list the mod built or extended itself). */
    public static String mcc$categoryOf(java.util.List<WeightedRandomChestContent> items) {
        return items instanceof CategoryItems c && c.size() == c.handedOut ? c.category : null;
    }

    /** The registered entries. */
    public java.util.List<WeightedRandomChestContent> mcc$contents() {
        synchronized (contents) {
            return new ArrayList<>(contents);
        }
    }

    /** A category if a mod asked for it, else null (none is made). */
    public static synchronized ChestGenHooks mcc$existing(String category) {
        return CHEST_INFO.get(category);
    }

    private final String category;
    private int countMin = 3;
    private int countMax = 8;
    private final ArrayList<WeightedRandomChestContent> contents = new ArrayList<>();

    public ChestGenHooks(String category) {
        this.category = category;
    }

    public ChestGenHooks(String category, WeightedRandomChestContent[] items, int min, int max) {
        this(category);
        for (WeightedRandomChestContent i : items) contents.add(i);
        this.countMin = min;
        this.countMax = max;
    }

    /** 1.8: makes a category with these items, or replaces the one of that name. */
    public static synchronized void init(String category, java.util.List<WeightedRandomChestContent> items, int min, int max) {
        CHEST_INFO.put(category, new ChestGenHooks(category, items.toArray(new WeightedRandomChestContent[0]), min, max));
    }

    public static synchronized ChestGenHooks getInfo(String category) {
        return CHEST_INFO.computeIfAbsent(category, ChestGenHooks::new);
    }

    public static ArrayList<WeightedRandomChestContent> getItems(String category, Random rnd) {
        return getInfo(category).getItems(rnd);
    }

    public static int getCount(String category, Random rand) {
        return getInfo(category).getCount(rand);
    }

    public static void addItem(String category, WeightedRandomChestContent item) {
        getInfo(category).addItem(item);
    }

    public static void removeItem(String category, ItemStack item) {
        getInfo(category).removeItem(item);
    }

    public static ItemStack[] generateStacks(Random rand, ItemStack source, int min, int max) {
        int count = min + (max > min ? rand.nextInt(max - min + 1) : 0);
        ItemStack s = source.copy();
        s.setCount(count);
        return new ItemStack[] {s};
    }

    public static ItemStack getOneItem(String category, Random rand) {
        return getInfo(category).getOneItem(rand);
    }

    public void addItem(WeightedRandomChestContent item) {
        synchronized (contents) {
            contents.add(item);
        }
    }

    public void removeItem(ItemStack item) {
        synchronized (contents) {
            contents.removeIf(c -> c.theItemId != null && c.theItemId.isItemEqual(item));
        }
    }

    public ArrayList<WeightedRandomChestContent> getItems(Random rnd) {
        synchronized (contents) {
            return new CategoryItems(category, contents);
        }
    }

    public int getCount(Random rand) {
        return countMin < countMax ? countMin + rand.nextInt(countMax - countMin) : countMin;
    }

    public ItemStack getOneItem(Random rand) {
        ArrayList<WeightedRandomChestContent> items = getItems(rand);
        if (items.isEmpty()) return ItemStack.EMPTY;
        WeightedRandomChestContent item = WeightedRandom.getRandomItem(rand, items);
        ItemStack[] stacks = item.generateChestContent(rand, null);
        return stacks.length > 0 ? stacks[0] : ItemStack.EMPTY;
    }

    public int getMin() {
        return countMin;
    }

    public int getMax() {
        return countMax;
    }

    public void setMin(int value) {
        countMin = value;
    }

    public void setMax(int value) {
        countMax = value;
    }

    @Override
    public String toString() {
        return "ChestGenHooks{" + category + ", " + contents.size() + " entries}";
    }
}
