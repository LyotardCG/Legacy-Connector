package legacyconnector.vb1_7_3.net.minecraft.item;

import legacyconnector.vb1_7_3.net.minecraft.block.Block;
import legacyconnector.vb1_7_3.net.minecraft.entity.player.PlayerEntity;
import legacyconnector.vb1_7_3.net.minecraft.world.World;

/**
 * Beta 1.7.3 {@code ItemHoe}: one per stack, its durability from the tool material; used on the top of grass or dirt with air above, it
 * tills the block into farmland. (Beta's own check also tilled dirt from any side and under any block, an operator-precedence slip that
 * 1.0 fixed; the intended rule is kept.) Mods subclass it for their own hoes.
 */
public class HoeItem extends Item {
    private static final int GRASS = 2, DIRT = 3, FARMLAND = 60;

    public HoeItem(int id, ToolMaterial material) {
        super(id);
        setMaxCount(1);
        setMaxDamage(material.getDurability());
    }

    @Override
    public boolean useOnBlock(ItemStack stack, PlayerEntity player, World world, int x, int y, int z, int side) {
        int block = world.getBlockId(x, y, z);
        int above = world.getBlockId(x, y + 1, z);
        if (side == 0 || above != 0 || block != GRASS && block != DIRT) return false;
        Block farmland = Block.BLOCKS[FARMLAND];
        if (farmland != null && farmland.soundGroup != null) {
            world.playSound(x + 0.5, y + 0.5, z + 0.5, farmland.soundGroup.getSound(), (farmland.soundGroup.getVolume() + 1.0F) / 2.0F,
                    farmland.soundGroup.getPitch() * 0.8F);
        }
        if (world.isRemote) return true;
        world.setBlock(x, y, z, FARMLAND);
        stack.damage(1, player);
        return true;
    }

    @Override
    public boolean isHandheld() {
        return true;
    }
}
