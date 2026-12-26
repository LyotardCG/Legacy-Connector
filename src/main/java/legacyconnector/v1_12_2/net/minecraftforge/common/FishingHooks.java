package legacyconnector.v1_12_2.net.minecraftforge.common;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.stats.StatBase;
import legacyconnector.v1_12_2.net.minecraft.stats.StatList;
import legacyconnector.v1_12_2.net.minecraft.util.WeightedRandom;
import legacyconnector.v1_12_2.net.minecraft.util.WeightedRandomFishable;

/**
 * Forge 1.8.9 fishing loot lists, for the mods of that version. Additions are recorded and served to legacy code that draws from them
 * ({@link #getRandomFishable}), and modern fishing catches them too: {@code LegacyFishingLoot} swaps a catch for an
 * added entry of the same category with the share of the category's weight the entry had in 1.8.9.
 */
public class FishingHooks {
    public static final ArrayList<WeightedRandomFishable> junk = new ArrayList<>();
    public static final ArrayList<WeightedRandomFishable> treasure = new ArrayList<>();
    public static final ArrayList<WeightedRandomFishable> fish = new ArrayList<>();
    private static boolean defaults;
    /** Forge's own entries (vanilla's catches, which the modern loot tables already give). */
    private static final java.util.Set<WeightedRandomFishable> DEFAULTS = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());

    static {
        // mods read the lists themselves (they are public fields in Forge), so they hold Forge's entries from the start
        try {
            ensureDefaults();
        } catch (Throwable t) {
            junk.clear();
            treasure.clear();
            fish.clear();
            DEFAULTS.clear();
            defaults = false;
        }
        org.kylebeep.legacyconnector.v1_7_10.bridge.LegacyFishingLoot.addSource((category, random) -> {
            ItemStack caught = mcc$rollAdded(FishableCategory.values()[category], random);
            return caught == null ? null : org.kylebeep.legacyconnector.v1_12_2.bridge.Stacks1122.toModern(caught);
        });
    }

    private static List<List<WeightedRandomFishable>> vanilla;

    /** The game's own entries, 0 junk, 1 treasure, 2 fish: {@code EntityFishHook.JUNK}, {@code TREASURE} and {@code FISH}, lists of a fixed length. */
    public static synchronized List<WeightedRandomFishable> mcc$vanilla(int category) {
        if (vanilla == null) {
            vanilla = List.of(java.util.Arrays.asList(
                    new WeightedRandomFishable(new ItemStack(Items.LEATHER_BOOTS), 10).setMaxDamagePercent(0.9F),
                    new WeightedRandomFishable(new ItemStack(Items.LEATHER), 10),
                    new WeightedRandomFishable(new ItemStack(Items.BONE), 10),
                    // the potion without a kind was the water bottle
                    new WeightedRandomFishable(legacyconnector.v1_12_2.net.minecraft.potion.PotionUtils.addPotionToItemStack(new ItemStack(Items.POTIONITEM),
                            legacyconnector.v1_12_2.net.minecraft.init.PotionTypes.WATER), 10),
                    new WeightedRandomFishable(new ItemStack(Items.STRING), 5),
                    new WeightedRandomFishable(new ItemStack(Items.FISHING_ROD), 2).setMaxDamagePercent(0.9F),
                    new WeightedRandomFishable(new ItemStack(Items.BOWL), 10),
                    new WeightedRandomFishable(new ItemStack(Items.STICK), 5),
                    new WeightedRandomFishable(new ItemStack(Items.DYE, 10, 0), 1),
                    new WeightedRandomFishable(new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Blocks.TRIPWIRE_HOOK), 10),
                    new WeightedRandomFishable(new ItemStack(Items.ROTTEN_FLESH), 10)), java.util.Arrays.asList(
                    new WeightedRandomFishable(new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Blocks.WATERLILY), 1),
                    new WeightedRandomFishable(new ItemStack(Items.NAME_TAG), 1),
                    new WeightedRandomFishable(new ItemStack(Items.SADDLE), 1),
                    new WeightedRandomFishable(new ItemStack(Items.BOW), 1).setMaxDamagePercent(0.25F).setEnchantable(),
                    new WeightedRandomFishable(new ItemStack(Items.FISHING_ROD), 1).setMaxDamagePercent(0.25F).setEnchantable(),
                    new WeightedRandomFishable(new ItemStack(Items.BOOK), 1).setEnchantable()), java.util.Arrays.asList(
                    new WeightedRandomFishable(new ItemStack(Items.FISH, 1, 0), 60),
                    new WeightedRandomFishable(new ItemStack(Items.FISH, 1, 1), 25),
                    new WeightedRandomFishable(new ItemStack(Items.FISH, 1, 2), 2),
                    new WeightedRandomFishable(new ItemStack(Items.FISH, 1, 3), 13)));
        }
        return vanilla.get(category);
    }

    private static synchronized void ensureDefaults() {
        if (defaults) return;
        defaults = true;
        junk.addAll(mcc$vanilla(0));
        treasure.addAll(mcc$vanilla(1));
        fish.addAll(mcc$vanilla(2));
        DEFAULTS.addAll(junk);
        DEFAULTS.addAll(treasure);
        DEFAULTS.addAll(fish);
    }

    /**
     * A catch of the category from the entries mods added, drawn with their share of the whole category's weight; null
     * when the vanilla catch stays (no additions, or the roll fell on Forge's own entries).
     */
    public static ItemStack mcc$rollAdded(FishableCategory category, Random rand) {
        List<WeightedRandomFishable> added = new ArrayList<>();
        int total = 0, addedWeight = 0;
        synchronized (FishingHooks.class) {
            for (WeightedRandomFishable w : category.list()) {
                total += w.itemWeight;
                if (!DEFAULTS.contains(w)) {
                    added.add(w);
                    addedWeight += w.itemWeight;
                }
            }
        }
        if (addedWeight <= 0 || rand.nextInt(total) >= addedWeight) return null;
        return WeightedRandom.getRandomItem(rand, added, addedWeight).getItemStack(rand);
    }

    public static ItemStack getRandomFishable(Random rand, float chance) {
        return getRandomFishable(rand, chance, 0, 0);
    }

    public static ItemStack getRandomFishable(Random rand, float chance, int luck, int speed) {
        ensureDefaults();
        FishableCategory category = getFishableCategory(chance, luck, speed);
        List<WeightedRandomFishable> list = category.list();
        synchronized (FishingHooks.class) {
            if (list.isEmpty()) return ItemStack.EMPTY;
            return WeightedRandom.getRandomItem(rand, list).getItemStack(rand);
        }
    }

    public static FishableCategory getFishableCategory(float chance, int luck, int speed) {
        float junkChance = clamp(0.1F - luck * 0.025F - speed * 0.01F);
        float treasureChance = clamp(0.05F + luck * 0.01F - speed * 0.01F);
        if (chance < junkChance) return FishableCategory.JUNK;
        if (chance < junkChance + treasureChance) return FishableCategory.TREASURE;
        return FishableCategory.FISH;
    }

    private static float clamp(float f) {
        return f < 0.0F ? 0.0F : Math.min(f, 1.0F);
    }

    public static synchronized void removeJunk(ItemStack stack) {
        ensureDefaults();
        remove(junk, stack);
    }

    public static synchronized void addJunk(WeightedRandomFishable entry) {
        ensureDefaults();
        junk.add(entry);
    }

    public static synchronized void removeTreasure(ItemStack stack) {
        ensureDefaults();
        remove(treasure, stack);
    }

    public static synchronized void addTreasure(WeightedRandomFishable entry) {
        ensureDefaults();
        treasure.add(entry);
    }

    public static synchronized void removeFish(ItemStack stack) {
        ensureDefaults();
        remove(fish, stack);
    }

    public static synchronized void addFish(WeightedRandomFishable entry) {
        ensureDefaults();
        fish.add(entry);
    }

    /** Keeps the entries the predicate accepts and removes the others: the name says the opposite, the original did it this way round. */
    public static synchronized void removeJunk(com.google.common.base.Predicate<WeightedRandomFishable> filter) {
        ensureDefaults();
        keepIf(junk, filter);
    }

    public static synchronized void removeTreasure(com.google.common.base.Predicate<WeightedRandomFishable> filter) {
        ensureDefaults();
        keepIf(treasure, filter);
    }

    public static synchronized void removeFish(com.google.common.base.Predicate<WeightedRandomFishable> filter) {
        ensureDefaults();
        keepIf(fish, filter);
    }

    private static void keepIf(List<WeightedRandomFishable> list, com.google.common.base.Predicate<WeightedRandomFishable> filter) {
        list.removeIf(w -> !filter.apply(w));
    }

    private static void remove(List<WeightedRandomFishable> list, ItemStack stack) {
        for (Iterator<WeightedRandomFishable> it = list.iterator(); it.hasNext();) {
            WeightedRandomFishable w = it.next();
            ItemStack s = w.getItemStack(new Random(0));
            if (ItemStack.areItemStacksEqual(s, stack) || s != null && stack != null && s.getItem() == stack.getItem() && s.getItemDamage() == stack.getItemDamage()) {
                it.remove();
            }
        }
    }

    public enum FishableCategory {
        JUNK(StatList.junkFishedStat),
        TREASURE(StatList.treasureFishedStat),
        FISH(StatList.FISH_CAUGHT);

        public final StatBase stat;

        FishableCategory(StatBase stat) {
            this.stat = stat;
        }

        List<WeightedRandomFishable> list() {
            ensureDefaults();
            return switch (this) {
                case JUNK -> junk;
                case TREASURE -> treasure;
                case FISH -> fish;
            };
        }
    }
}
