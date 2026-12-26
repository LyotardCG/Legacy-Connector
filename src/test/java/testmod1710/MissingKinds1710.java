package testmod1710;

import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.BlockClay;
import legacyconnector.v1_7_10.net.minecraft.block.BlockDispenser;
import legacyconnector.v1_7_10.net.minecraft.block.BlockDropper;
import legacyconnector.v1_7_10.net.minecraft.block.BlockHardenedClay;
import legacyconnector.v1_7_10.net.minecraft.block.BlockNetherWart;
import legacyconnector.v1_7_10.net.minecraft.block.BlockNote;
import legacyconnector.v1_7_10.net.minecraft.block.BlockOre;
import legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneLight;
import legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneOre;
import legacyconnector.v1_7_10.net.minecraft.block.BlockSnowBlock;
import legacyconnector.v1_7_10.net.minecraft.block.BlockSponge;
import legacyconnector.v1_7_10.net.minecraft.block.BlockStoneSlab;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;

/** A mod's blocks built on the vanilla ones the game's own objects are made of. */
public final class MissingKinds1710 {
    private MissingKinds1710() {}

    public static class Clay extends BlockClay {}
    public static class Baked extends BlockHardenedClay {}
    public static class Sponge extends BlockSponge {}
    public static class Snow extends BlockSnowBlock {}
    public static class Wart extends BlockNetherWart {}
    public static class Note extends BlockNote {}
    public static class Dispenser extends BlockDispenser {}
    public static class Dropper extends BlockDropper {}

    public static class Lamp extends BlockRedstoneLight {
        public Lamp(boolean lit) { super(lit); }
    }

    public static class Redstone extends BlockRedstoneOre {
        public Redstone(boolean lit) { super(lit); }
    }

    public static class Slab extends BlockStoneSlab {
        public Slab(boolean two) { super(two); }
    }

    /** Gives a gem, and leaves the number to the vanilla ore. */
    public static class Gem extends BlockOre {
        @Override public Item getItemDropped(int meta, Random random, int fortune) { return Items.diamond; }
    }
}
