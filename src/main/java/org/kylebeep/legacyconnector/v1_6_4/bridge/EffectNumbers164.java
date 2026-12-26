package org.kylebeep.legacyconnector.v1_6_4.bridge;

import legacyconnector.v1_6_4.net.minecraft.util.Ids;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.item.Item;

/** Block and item numbers of 1.6.4 and older inside effect data and particle names, turned into 1.7.10's. For use in calls made by such a mod. */
public final class EffectNumbers164 {
    private EffectNumbers164() {}

    /** The data of {@code playAuxSFX}: 1005 takes a record's number, 2001 a block's with the metadata above bit 12. */
    public static int data(int type, int data) {
        if (type == 1005) return data == 0 ? 0 : item(data);
        if (type != 2001 || (data & 4095) == 0) return data;
        Block block = Ids.block(data & 4095);
        return block == null ? 0 : Block.getIdFromBlock(block) + ((data >> 12 & 15) << 12);
    }

    /** {@code iconcrack_<item>[_<damage>]} and {@code tilecrack_<block>_<meta>}, which 1.7 calls {@code blockcrack_}; any other name as it is. */
    public static String particle(String name) {
        if (name == null || !name.startsWith("iconcrack_") && !name.startsWith("tilecrack_")) return name;
        String[] parts = name.split("_", 3);
        int number;
        try {
            number = Integer.parseInt(parts[1]);
        } catch (NumberFormatException e) {
            return name;
        }
        boolean icon = name.startsWith("iconcrack_");
        Block block = icon ? null : Ids.block(number);
        return (icon ? "iconcrack_" + item(number) : "blockcrack_" + (block == null ? 0 : Block.getIdFromBlock(block))) + (parts.length > 2 ? "_" + parts[2] : "");
    }

    private static int item(int number) {
        Item item = Ids.item(number);
        return item == null ? 0 : Item.getIdFromItem(item);
    }
}
