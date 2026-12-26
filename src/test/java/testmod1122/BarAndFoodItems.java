package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.item.ItemFood;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** Test classes of a "mod": items with their own durability bar and foods with and without their own end of eating. */
public final class BarAndFoodItems {
    private BarAndFoodItems() {}

    /** Says when the bar shows and leaves its width and colour to 1.12's defaults. */
    public static class OwnBar extends Item {
        @Override
        public boolean showDurabilityBar(ItemStack stack) {
            return true;
        }
    }

    /** Answers its damage per stack and leaves the whole bar to 1.12's defaults. */
    public static class DamageInTag extends Item {
        @Override
        public int getDamage(ItemStack stack) {
            return 40;
        }

        @Override
        public int getMaxDamage(ItemStack stack) {
            return 160;
        }
    }

    public static class PlainFood extends ItemFood {
        public PlainFood() {
            super(4, false);
        }
    }

    /** As a translated 1.8.9 food: its own 1.8 form, and the bridge the loader generates for the 1.12 one. */
    public static class FoodOf189 extends PlainFood {
        public int calls;

        @Override
        public ItemStack onItemUseFinish(ItemStack stack, World world, legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player) {
            calls++;
            return super.onItemUseFinish(stack, world, player);
        }

        @Override
        public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
            return onItemUseFinish(stack, world, (legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer) entity);
        }
    }

    public static class FoodWithEnd extends PlainFood {
        @Override
        public ItemStack onItemUseFinish(ItemStack stack, World world, EntityLivingBase entity) {
            return super.onItemUseFinish(stack, world, entity);
        }
    }
}
