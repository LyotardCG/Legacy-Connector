package legacyconnector.v1_12_2.net.minecraftforge.common;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.WeightedRandom;
import legacyconnector.v1_12_2.net.minecraft.util.WeightedRandomChestContent;

/**
 * Forge 1.8.9's structure-chest loot categories, for the mods of that version. The additions are recorded and served back to legacy code;
 * 1.9 moved chest loot to loot tables, and this hosted layer does not inject these entries into them yet.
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
            return new ArrayList<>(contents);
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
