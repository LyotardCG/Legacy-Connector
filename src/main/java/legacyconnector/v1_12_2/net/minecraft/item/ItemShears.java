package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.enchantment.EnchantmentHelper;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.init.Enchantments;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraftforge.common.IShearable;

/** Shears: fast on leaves, wool and webs; harvest webs, redstone wire and tripwire; wear by one per block. */
public class ItemShears extends Item {
    public ItemShears() {
        setMaxStackSize(1);
        setMaxDamage(238);
        setCreativeTab(legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs.TOOLS);
    }

    @Override
    public boolean onBlockDestroyed(ItemStack stack, World worldIn, IBlockState state, BlockPos pos, EntityLivingBase entityLiving) {
        if (!worldIn.isRemote) stack.damageItem(1, entityLiving);
        var b = state.getBlock();
        return b instanceof IShearable || state.getMaterial() == legacyconnector.v1_12_2.net.minecraft.block.material.Material.LEAVES
                || legacyconnector.v1_12_2.net.minecraft.block.Block.mcc$named(b, "web", "tallgrass", "vine", "tripwire", "wool")
                || super.onBlockDestroyed(stack, worldIn, state, pos, entityLiving);
    }

    @Override
    public boolean canHarvestBlock(IBlockState blockIn) {
        return legacyconnector.v1_12_2.net.minecraft.block.Block.mcc$named(blockIn.getBlock(), "web", "redstone_wire", "tripwire");
    }

    @Override
    public float getDestroySpeed(ItemStack stack, IBlockState state) {
        var b = state.getBlock();
        if (legacyconnector.v1_12_2.net.minecraft.block.Block.mcc$named(b, "web") || state.getMaterial() == legacyconnector.v1_12_2.net.minecraft.block.material.Material.LEAVES) {
            return 15.0F;
        }
        return legacyconnector.v1_12_2.net.minecraft.block.Block.mcc$named(b, "wool") ? 5.0F : super.getDestroySpeed(stack, state);
    }

    /** Forge: shears take what an {@link IShearable} mob gives. */
    @Override
    public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer player, EntityLivingBase entity, EnumHand hand) {
        return mcc$shear(stack, entity);
    }

    /** What shears do to a mob, whichever shears they are; true when it can be shorn at all. */
    public static boolean mcc$shear(ItemStack stack, EntityLivingBase entity) {
        World world = Entity.mcc$get$world(entity);
        if (world.isRemote || !(entity instanceof IShearable target)) return false;
        BlockPos pos = new BlockPos(Entity.mcc$get$posX(entity), Entity.mcc$get$posY(entity), Entity.mcc$get$posZ(entity));
        if (target.isShearable(stack, world, pos)) {
            var drops = target.onSheared(stack, world, pos, EnchantmentHelper.getEnchantmentLevel(legacyconnector.v1_12_2.net.minecraft.init.Enchantments.FORTUNE, stack));
            java.util.Random rand = new java.util.Random();
            for (ItemStack drop : drops) {
                Entity item = entity.entityDropItem(drop, 1.0F);
                if (item == null) continue; // an empty stack
                Entity.mcc$set$motionY(item, Entity.mcc$get$motionY(item) + rand.nextFloat() * 0.05F);
                Entity.mcc$set$motionX(item, Entity.mcc$get$motionX(item) + (rand.nextFloat() - rand.nextFloat()) * 0.1F);
                Entity.mcc$set$motionZ(item, Entity.mcc$get$motionZ(item) + (rand.nextFloat() - rand.nextFloat()) * 0.1F);
            }
            stack.damageItem(1, entity);
        }
        return true;
    }
}
