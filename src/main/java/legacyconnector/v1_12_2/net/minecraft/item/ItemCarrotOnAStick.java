package legacyconnector.v1_12_2.net.minecraft.item;

/** 1.12.2 carrot on a stick: boosts the saddled pig the player rides, wearing the stick (the modern item's boost). */
public class ItemCarrotOnAStick extends Item {
    public ItemCarrotOnAStick() {
        setCreativeTab(legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs.TRANSPORTATION);
        setMaxStackSize(1);
        setMaxDamage(25);
    }

    @Override
    public boolean isFull3D() {
        return true;
    }

    @Override
    public boolean shouldRotateAroundWhenRendering() {
        return true;
    }

    @Override
    public legacyconnector.v1_12_2.net.minecraft.util.ActionResult<ItemStack> onItemRightClick(legacyconnector.v1_12_2.net.minecraft.world.World worldIn,
            legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer playerIn, legacyconnector.v1_12_2.net.minecraft.util.EnumHand handIn) {
        if (!worldIn.isRemote && playerIn.isRiding() && playerIn.getRidingEntity() instanceof legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityPig pig && pig.mcc$hosted()) {
            ItemStack held = playerIn.getHeldItem(handIn);
            ItemStack spurred = mcc$spur(pig, playerIn, held);
            return new legacyconnector.v1_12_2.net.minecraft.util.ActionResult<>(spurred != null ? legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.SUCCESS
                    : legacyconnector.v1_12_2.net.minecraft.util.EnumActionResult.PASS, spurred != null ? spurred : held);
        }
        return mcc$useModern(net.minecraft.world.item.Items.CARROT_ON_A_STICK, worldIn, playerIn, handIn);
    }

    /** Spurs a mod's pig for 7 of the stick's 25 uses; what is held afterwards (a fishing rod once the carrot is gone), or null when it did nothing. */
    public static ItemStack mcc$spur(legacyconnector.v1_12_2.net.minecraft.entity.passive.EntityPig pig,
            legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer player, ItemStack stack) {
        if (stack.getMaxDamage() - stack.getMetadata() < 7 || !pig.boost()) return null;
        stack.damageItem(7, player);
        if (!stack.isEmpty()) return stack;
        ItemStack rod = new ItemStack(legacyconnector.v1_12_2.net.minecraft.init.Items.FISHING_ROD);
        rod.setTagCompound(stack.getTagCompound());
        return rod;
    }
}
