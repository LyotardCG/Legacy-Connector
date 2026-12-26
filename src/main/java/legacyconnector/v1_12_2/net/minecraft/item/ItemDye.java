package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 dyes (one item, 16 colours by metadata) and bone meal. */
public class ItemDye extends Item {
    /** The RGB of each dye colour, by dye damage (0 black ... 15 white). */
    public static final int[] DYE_COLORS = {1973019, 11743532, 3887386, 5320730, 2437522, 8073150, 2651799, 11250603, 4408131, 14188952, 4312372, 14602026,
            6719955, 12801229, 15435844, 15790320};

    public ItemDye() {
        setHasSubtypes(true);
        setMaxDamage(0);
        setCreativeTab(legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs.MATERIALS);
    }

    /** Bone meal on a block: grows what can grow there (through the modern bone meal, which reaches legacy growables too). */
    public static boolean applyBonemeal(ItemStack stack, World worldIn, BlockPos target) {
        if (worldIn != null && worldIn.mcc$access() != null && !(worldIn.mcc$access() instanceof net.minecraft.world.level.Level)) {
            // chunk generation (a mod's world generator calls bone meal): the generation region, never the real level (it is not safe to touch from here)
            var state = worldIn.getBlockState(target);
            if (stack.isEmpty() || !(state.getBlock() instanceof legacyconnector.v1_12_2.net.minecraft.block.IGrowable g)) return false;
            if (!g.canGrow(worldIn, target, state, false) || !g.canUseBonemeal(worldIn, worldIn.rand, target, state)) return false;
            g.grow(worldIn, worldIn.rand, target, state);
            stack.shrink(1);
            return true;
        }
        if (worldIn == null || !(worldIn.mcc$level() instanceof net.minecraft.server.level.ServerLevel level)) return false;
        return grow(stack, level, target, net.minecraftforge.common.util.FakePlayerFactory.getMinecraft(level));
    }

    /** Without particles or a sound: 1.12.2's caller sent those (level event 2005). The bone meal event comes from the modern bone meal. */
    private static boolean grow(ItemStack stack, net.minecraft.world.level.Level level, BlockPos target, net.minecraft.world.entity.player.Player player) {
        if (stack.isEmpty()) return false;
        var modern = new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.BONE_MEAL, stack.getCount());
        int before = modern.getCount();
        if (!net.minecraft.world.item.BoneMealItem.applyBonemeal(modern, level, target.mcc$modern(), player)) return false;
        stack.shrink(before - modern.getCount());
        return true;
    }

    public static boolean applyBonemeal(ItemStack stack, World worldIn, BlockPos target, EntityPlayer player, legacyconnector.v1_12_2.net.minecraft.util.EnumHand hand) {
        var level = worldIn == null ? null : worldIn.mcc$level();
        if (level == null || player == null) return applyBonemeal(stack, worldIn, target);
        return grow(stack, level, target, player.mcc$player());
    }

    /** 1.11's form (1.12 added the hand). */
    public static boolean applyBonemeal(ItemStack stack, World worldIn, BlockPos target, EntityPlayer player) {
        return applyBonemeal(stack, worldIn, target, player, null);
    }

    /** The bone meal particles at a position: 0 means 15, and over a whole block's height where there is only air. */
    public static void spawnBonemealParticles(World worldIn, BlockPos pos, int amount) {
        if (amount == 0) amount = 15;
        var state = worldIn.getBlockState(pos);
        boolean air = state.getMaterial() == legacyconnector.v1_12_2.net.minecraft.block.material.Material.AIR;
        for (int i = 0; i < amount; i++) {
            double vx = itemRand.nextGaussian() * 0.02D;
            double vy = itemRand.nextGaussian() * 0.02D;
            double vz = itemRand.nextGaussian() * 0.02D;
            worldIn.spawnParticle(legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes.VILLAGER_HAPPY, pos.getX() + itemRand.nextFloat(),
                    pos.getY() + itemRand.nextFloat() * (air ? 1.0D : state.getBoundingBox(worldIn, pos).maxY), pos.getZ() + itemRand.nextFloat(), vx, vy, vz);
        }
    }

    @Override
    public boolean itemInteractionForEntity(ItemStack stack, EntityPlayer playerIn, legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase target,
            legacyconnector.v1_12_2.net.minecraft.util.EnumHand hand) {
        return mcc$dye(stack, target);
    }

    /** Dyes the fleece of an unshorn sheep; whether the target was a sheep at all (the click is used up then). */
    public static boolean mcc$dye(ItemStack stack, legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase target) {
        if (!(target instanceof legacyconnector.v1_12_2.net.minecraft.entity.passive.EntitySheep sheep)) return false;
        var color = EnumDyeColor.byDyeDamage(stack.getMetadata());
        if (!sheep.getSheared() && sheep.getFleeceColor() != color) {
            sheep.setFleeceColor(color);
            stack.shrink(1);
        }
        return true;
    }
}
