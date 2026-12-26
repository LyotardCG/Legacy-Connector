package legacyconnector.v1_7_10.codechicken.nei.api;

import com.google.common.collect.ArrayListMultimap;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_7_10.codechicken.nei.ItemStackSet;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.MovingObjectPosition;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import org.kylebeep.legacyconnector.compat.nei.NeiBridge;

/** NEI's item information: block highlight handlers (who names the block under the cursor). */
public class ItemInfo {
    public enum Layout {
        HEADER, BODY, FOOTER
    }

    public static final Map<Block, List<IHighlightHandler>> highlightIdentifiers = new LinkedHashMap<>();
    public static final List<IHighlightHandler> highlightHandlers = new ArrayList<>();

    /**
     * The stacks taken out of the item list. Mods add to it, ask it and take stacks out again while the game runs (an item that shows by a
     * setting): the recipe viewer follows every change.
     */
    public static final ItemStackSet hiddenItems = new ItemStackSet() {
        @Override
        public synchronized void put(ItemStack key, ItemStack value) {
            super.put(key, value);
            NeiBridge.hiddenChanged();
        }

        @Override
        public synchronized ItemStack remove(ItemStack key) {
            ItemStack old = super.remove(key);
            if (old != null) NeiBridge.hiddenChanged();
            return old;
        }

        @Override
        public synchronized void clear() {
            super.clear();
            NeiBridge.hiddenChanged();
        }

        @Override
        public synchronized ItemStack get(ItemStack key) {
            return super.get(key);
        }

        @Override
        public synchronized List<ItemStack> keys() {
            return super.keys();
        }
    };

    /** Further stacks of an item in the item list ({@code API.addItemVariant}). */
    public static final ArrayListMultimap<Item, ItemStack> itemVariants = ArrayListMultimap.create();

    /** The stacks that identify the target, from the highlight handlers: those of every block (the null key) first, then those of its block. */
    public static ArrayList<ItemStack> getIdentifierItems(World world, EntityPlayer player, MovingObjectPosition hit) {
        ArrayList<ItemStack> items = new ArrayList<>();
        if (hit == null || world == null) return items;
        Block block = world.getBlock(hit.blockX, hit.blockY, hit.blockZ);
        List<IHighlightHandler> handlers = new ArrayList<>();
        List<IHighlightHandler> everyBlock = highlightIdentifiers.get(null);
        if (everyBlock != null) handlers.addAll(everyBlock);
        List<IHighlightHandler> ofBlock = block == null ? null : highlightIdentifiers.get(block);
        if (ofBlock != null) handlers.addAll(ofBlock);
        for (IHighlightHandler h : handlers) {
            ItemStack s = h.identifyHighlight(world, player, hit);
            if (s != null) items.add(s);
        }
        return items;
    }

    /** The tooltip lines the highlight handlers add for the stack (header, body, footer in order). */
    public static List<String> getText(ItemStack itemStack, World world, EntityPlayer player, MovingObjectPosition hit) {
        List<String> lines = new ArrayList<>();
        for (Layout layout : Layout.values()) {
            for (IHighlightHandler h : highlightHandlers) lines = h.handleTextData(itemStack, world, player, hit, lines, layout);
        }
        return lines;
    }
}
