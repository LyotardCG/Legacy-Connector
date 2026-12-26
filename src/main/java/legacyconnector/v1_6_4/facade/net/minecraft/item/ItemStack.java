package legacyconnector.v1_6_4.facade.net.minecraft.item;

import legacyconnector.v1_6_4.net.minecraft.util.Ids;

/** Facade of the 1.7.10 shim's {@code ItemStack} for 1.6.4 mods: {@code stack.itemID}. See {@code Hierarchy.facadeOf}. Never instantiated. */
public final class ItemStack {
    private ItemStack() {}

    /** ItemStack.itemID */
    public static int mcc$get$itemID(legacyconnector.v1_7_10.net.minecraft.item.ItemStack self) {
        var item = self.getItem();
        if (item == null && self.mcc$pendingBlock() != null) return Ids.blockId(self.mcc$pendingBlock()); // new ItemStack(block) of a block not registered yet
        return Ids.itemId(item);
    }

    public static void mcc$set$itemID(legacyconnector.v1_7_10.net.minecraft.item.ItemStack self, int id) {
        self.setItem(Ids.item(id));
    }

    /**
     * 1.2.5 to 1.4.7 {@code interactWith(entity)}: a right click on a mob with the stack; true when the item did something. No player took part. The vanilla items
     * that act on mobs (saddle, dye, shears) are the modern ones and need one, so on the server Forge's fake player holds the stack.
     */
    public static boolean interactWith(legacyconnector.v1_7_10.net.minecraft.item.ItemStack self, legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase entity) {
        var item = self.getItem();
        var world = entity == null ? null : entity.getEntityWorld();
        var holder = world == null ? null : legacyconnector.v1_7_10.net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(world);
        return holder == null ? item.itemInteractionForEntity(self, entity) : item.itemInteractionForEntity(self, holder, entity);
    }
}
