package testmod1710;

import java.util.ArrayList;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A mod's sheep that notes the Fortune level it is shorn with. */
public class Shorn1710 extends legacyconnector.v1_7_10.net.minecraft.entity.passive.EntitySheep {
    public int fortune = -1;

    public Shorn1710(World world) {
        super(world);
    }

    @Override
    public boolean isShearable(ItemStack tool, IBlockAccess world, int x, int y, int z) {
        return true;
    }

    @Override
    public ArrayList<ItemStack> onSheared(ItemStack tool, IBlockAccess world, int x, int y, int z, int fortune) {
        this.fortune = fortune;
        return new ArrayList<>();
    }
}
