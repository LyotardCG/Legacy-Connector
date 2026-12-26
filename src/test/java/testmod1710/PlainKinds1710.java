package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockFurnace;
import legacyconnector.v1_7_10.net.minecraft.block.BlockLeaves;
import legacyconnector.v1_7_10.net.minecraft.block.BlockPortal;
import legacyconnector.v1_7_10.net.minecraft.block.BlockTorch;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;

/** A mod's blocks of vanilla kinds that say nothing about their particles. */
public final class PlainKinds1710 {
    public static class Torch extends BlockTorch { }

    public static class Oven extends BlockFurnace {
        public Oven(boolean lit) { super(lit); }
    }

    public static class Gate extends BlockPortal { }

    public static class Leaves extends BlockLeaves {
        @Override public IIcon getIcon(int side, int meta) { return null; }
        @Override public String[] func_150125_e() { return new String[] {"own"}; }
    }

    public static class Plain extends Block {
        public Plain() { super(Material.rock); }
    }

    private PlainKinds1710() { }
}
