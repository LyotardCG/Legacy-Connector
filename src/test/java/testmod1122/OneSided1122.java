package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A block of a mod that goes onto floors only. */
public class OneSided1122 extends Block {
    public OneSided1122() {
        super(Material.ROCK);
    }

    @Override
    public boolean canPlaceBlockOnSide(World world, BlockPos pos, EnumFacing side) {
        return side == EnumFacing.UP;
    }

    /** A block that says itself whether another may take its place, whatever its material says. */
    public static class Gives extends Block {
        private final boolean way;

        public Gives(Material material, boolean way) {
            super(material);
            this.way = way;
        }

        @Override
        public boolean isReplaceable(legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess world, BlockPos pos) {
            return way;
        }
    }

    /** A plant that says nothing itself, as most mods' saplings. */
    public static class Sapling extends legacyconnector.v1_12_2.net.minecraft.block.BlockBush {}
}
