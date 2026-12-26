package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityPig;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;

/** 1.12.2 saddle: put on a grown pig by a right click. */
public class ItemSaddle extends Item {
    public ItemSaddle() {
        setMaxStackSize(1);
        setCreativeTab(legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs.TRANSPORTATION);
    }

    @Override
    public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer playerIn, EntityLivingBase target, EnumHand hand) {
        return mcc$saddle(stack, playerIn, target);
    }

    /** Whether the target was a pig at all: the click is used up then, even on one that cannot take the saddle. */
    public static boolean mcc$saddle(ItemStack stack, EntityPlayer player, EntityLivingBase target) {
        if (!(target instanceof EntityPig pig)) return false;
        if (!pig.getSaddled() && !pig.isChild()) {
            pig.setSaddled(true);
            EntityPig.mcc$get$world(pig).playSound(player, EntityPig.mcc$get$posX(pig), EntityPig.mcc$get$posY(pig), EntityPig.mcc$get$posZ(pig),
                    legacyconnector.v1_12_2.net.minecraft.init.SoundEvents.ENTITY_PIG_SADDLE, legacyconnector.v1_12_2.net.minecraft.util.SoundCategory.NEUTRAL, 0.5F, 1.0F);
            stack.shrink(1);
        }
        return true;
    }
}
