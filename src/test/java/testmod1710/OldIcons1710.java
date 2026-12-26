package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;

/** An item with the sprite sheet index method of 1.2.5 to 1.4.7. */
public class OldIcons1710 extends Item {
    public int getIconIndex(ItemStack stack, int pass, EntityPlayer player, ItemStack usingItem, int useRemaining) {
        return 100 + pass + useRemaining;
    }

    /** What the loader makes of {@code super.getIconIndex(...)} in an override. */
    public static class Asking extends OldIcons1710 {
        @Override
        public int getIconIndex(ItemStack stack, int pass, EntityPlayer player, ItemStack usingItem, int useRemaining) {
            return 1000 + legacyconnector.v1_6_4.facade.net.minecraft.item.Item.mcc$super$getIconIndex(this, stack, pass, player, usingItem, useRemaining);
        }
    }
}
