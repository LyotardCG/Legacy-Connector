package legacyconnector.v1_7_10.net.minecraft.item;

import legacyconnector.v1_7_10.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_7_10.net.minecraft.entity.passive.EntityPig;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;

/** 1.7.10 saddle: put on a grown pig by a right click. */
public class ItemSaddle extends Item {
    public ItemSaddle(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    public ItemSaddle() {
        super();
        setMaxStackSize(1);
        setCreativeTab(legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs.tabTransport);
    }

    /** Whether the target was a pig at all: the click is used up then, even on one that cannot take the saddle. */
    @Override
    public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer player, EntityLivingBase entity) {
        if (!(entity instanceof EntityPig pig)) return false;
        if (!pig.getSaddled() && !pig.isChild()) {
            pig.setSaddled(true);
            // silent before 1.7
            if (legacyconnector.v1_6_4.net.minecraft.util.Ids.versionOf(pig.getClass()) == null) pig.mcc$world().playSoundAtEntity(pig, "mob.horse.leather", 0.5F, 1.0F);
            stack.mcc$setCount(stack.mcc$count() - 1);
        }
        return true;
    }

    /** Hitting a pig with it does the same. */
    @Override
    public boolean hitEntity(ItemStack stack, EntityLivingBase target, EntityLivingBase attacker) {
        itemInteractionForEntity(stack, null, target);
        return true;
    }
}
