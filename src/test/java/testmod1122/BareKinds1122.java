package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.block.BlockBanner;
import legacyconnector.v1_12_2.net.minecraft.block.BlockButtonWood;
import legacyconnector.v1_12_2.net.minecraft.block.BlockDaylightDetector;
import legacyconnector.v1_12_2.net.minecraft.block.BlockDeadBush;
import legacyconnector.v1_12_2.net.minecraft.block.BlockDirt;
import legacyconnector.v1_12_2.net.minecraft.block.BlockDragonEgg;
import legacyconnector.v1_12_2.net.minecraft.block.BlockEndRod;
import legacyconnector.v1_12_2.net.minecraft.block.BlockEnderChest;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFrostedIce;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFurnace;
import legacyconnector.v1_12_2.net.minecraft.block.BlockMagma;
import legacyconnector.v1_12_2.net.minecraft.block.BlockQuartz;
import legacyconnector.v1_12_2.net.minecraft.block.BlockSapling;
import legacyconnector.v1_12_2.net.minecraft.block.BlockTallGrass;

/** A mod's blocks of 1.12.2's own kinds that set nothing themselves. */
public final class BareKinds1122 {
    private BareKinds1122() {}

    public static class Banner extends BlockBanner.BlockBannerStanding {}
    public static class Button extends BlockButtonWood {}
    public static class Bush extends BlockDeadBush {}
    public static class Dirt extends BlockDirt {}
    public static class Egg extends BlockDragonEgg {}
    public static class Rod extends BlockEndRod {}
    public static class Chest extends BlockEnderChest {}
    public static class Ice extends BlockFrostedIce {}
    public static class Magma extends BlockMagma {}
    public static class Quartz extends BlockQuartz {}
    public static class Sapling extends BlockSapling {}
    public static class Grass extends BlockTallGrass {}

    public static class Furnace extends BlockFurnace {
        public Furnace() { super(false); }
    }

    public static class Sensor extends BlockDaylightDetector {
        public Sensor() { super(true); }
    }
}
