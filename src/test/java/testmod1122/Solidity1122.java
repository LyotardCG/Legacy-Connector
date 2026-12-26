package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockEndPortal;
import legacyconnector.v1_12_2.net.minecraft.block.BlockSnow;
import legacyconnector.v1_12_2.net.minecraft.block.BlockStairs;
import legacyconnector.v1_12_2.net.minecraft.block.BlockTorch;
import legacyconnector.v1_12_2.net.minecraft.block.material.MapColor;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;

/** A mod's blocks of materials that do not block movement, and one with a map colour of its own. */
public final class Solidity1122 {
    private Solidity1122() {}

    /** Says nothing about its collision: 1.12.2 used the bounding box, whatever the material. */
    public static class Box extends Block {
        public Box() { super(Material.CIRCUITS); }
    }

    public static class Ghost extends Block {
        public Ghost() { super(Material.CIRCUITS); }
        @Override public AxisAlignedBB getCollisionBoundingBox(IBlockState state, IBlockAccess world, BlockPos pos) { return NULL_AABB; }
    }

    public static class Torch extends BlockTorch {}
    public static class Layer extends BlockSnow {}

    /** An end portal of the mod's own, which leaves everything to the game's class. */
    public static class Portal extends BlockEndPortal {
        public Portal() { super(Material.PORTAL); }
    }

    public static class Steps extends BlockStairs {
        public Steps(Block of) { super(of.getDefaultState()); }
    }

    public static class Stone extends Block {
        public Stone() { super(Material.ROCK); }
    }

    public static class Painted extends Block {
        public Painted() { super(Material.ROCK); }
        @Override public MapColor getMapColor(IBlockState state, IBlockAccess world, BlockPos pos) { return MapColor.BLUE_STAINED_HARDENED_CLAY; }
    }
}
