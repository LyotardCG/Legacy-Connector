package legacyconnector.v1_12_2.net.minecraft.util;

import java.util.List;
import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.inventory.IInventory;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;

/** A weighted loot entry of Minecraft 1.8 (item, stack size range, weight); 1.9 replaced it with loot tables. Kept for 1.8.9 mods. */
public class WeightedRandomChestContent extends WeightedRandom.Item {
    public ItemStack theItemId;
    public int minStackSize;
    public int maxStackSize;

    public WeightedRandomChestContent(Item item, int meta, int minimumChance, int maximumChance, int weight) {
        this(new ItemStack(item, 1, meta), minimumChance, maximumChance, weight);
    }

    public WeightedRandomChestContent(ItemStack stack, int minimumChance, int maximumChance, int weight) {
        super(weight);
        this.theItemId = stack;
        this.minStackSize = minimumChance;
        this.maxStackSize = maximumChance;
    }

    /** Forge: the stacks this entry contributes to one chest. */
    public ItemStack[] generateChestContent(Random random, IInventory inventory) {
        int count = minStackSize + (maxStackSize > minStackSize ? random.nextInt(maxStackSize - minStackSize + 1) : 0);
        ItemStack stack = theItemId.copy();
        stack.setCount(count);
        return new ItemStack[] {stack};
    }

    public static void generateChestContents(Random random, List<WeightedRandomChestContent> items, IInventory inventory, int rolls) {
        for (int i = 0; i < rolls && !items.isEmpty(); i++) {
            WeightedRandomChestContent entry = WeightedRandom.getRandomItem(random, items);
            for (ItemStack s : entry.generateChestContent(random, inventory)) {
                inventory.setInventorySlotContents(random.nextInt(inventory.getSizeInventory()), s);
            }
        }
    }
}
