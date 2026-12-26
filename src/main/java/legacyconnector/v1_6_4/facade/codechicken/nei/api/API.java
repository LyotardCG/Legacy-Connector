package legacyconnector.v1_6_4.facade.codechicken.nei.api;

import legacyconnector.v1_6_4.net.minecraft.util.Ids;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import org.kylebeep.legacyconnector.compat.nei.NeiBridge;

/** Facade of the bridged NEI API for 1.6.4 mods: NEI 1.6 addressed items by id. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class API {
    private API() {}

    /** {@code hideItem(itemId)}: every damage value of the item. */
    public static void hideItem(int id) {
        Item item = Ids.item(id);
        if (item != null) NeiBridge.hide(new ItemStack(item, 1, 32767));
    }

    /**
     * NEI 1.6.4 {@code registerHighlightIdentifier(blockId, handler)}: the handler names the block under the cursor. Id 0 stands for every block; such a handler
     * is kept under the null block, as NEI for 1.7.10 does.
     */
    public static void registerHighlightIdentifier(int blockId, legacyconnector.v1_7_10.codechicken.nei.api.IHighlightHandler handler) {
        legacyconnector.v1_7_10.net.minecraft.block.Block block = blockId == 0 ? null : Ids.block(blockId);
        if (blockId != 0 && block == null) return; // no such block: the original kept a list nothing ever asked
        legacyconnector.v1_7_10.codechicken.nei.api.API.registerHighlightIdentifier(block, handler);
    }
}
