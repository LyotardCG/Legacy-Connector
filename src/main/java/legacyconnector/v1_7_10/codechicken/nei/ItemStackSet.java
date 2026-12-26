package legacyconnector.v1_7_10.codechicken.nei;

import legacyconnector.v1_7_10.codechicken.nei.api.ItemFilter;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** NEI's set of item stacks, with the open keys of {@link ItemStackMap}. */
public class ItemStackSet extends ItemStackMap<ItemStack> implements ItemFilter {
    public ItemStackSet with(ItemStack... items) {
        for (ItemStack item : items) add(item);
        return this;
    }

    public ItemStackSet with(Item... items) {
        for (Item item : items) add(wildcard(item));
        return this;
    }

    public ItemStackSet with(Block... blocks) {
        for (Block block : blocks) add(wildcard(Item.getItemFromBlock(block)));
        return this;
    }

    public void add(ItemStack item) {
        put(item, item);
    }

    public boolean contains(ItemStack item) {
        return get(item) != null;
    }

    public boolean containsAll(Item item) {
        return get(wildcard(item)) != null;
    }

    @Override
    public boolean matches(ItemStack item) {
        return contains(item);
    }

    public static ItemStackSet of(Block... blocks) {
        return new ItemStackSet().with(blocks);
    }

    public static ItemStackSet of(Item... items) {
        return new ItemStackSet().with(items);
    }

    public static ItemStackSet of(ItemStack... items) {
        return new ItemStackSet().with(items);
    }
}
