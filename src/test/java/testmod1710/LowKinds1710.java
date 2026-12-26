package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.block.BlockDeadBush;
import legacyconnector.v1_7_10.net.minecraft.block.BlockDoublePlant;
import legacyconnector.v1_7_10.net.minecraft.block.BlockEnchantmentTable;
import legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneRepeater;
import legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneWire;
import legacyconnector.v1_7_10.net.minecraft.block.BlockTallGrass;
import legacyconnector.v1_7_10.net.minecraft.block.BlockTripWireHook;

/** A mod's blocks built on vanilla ones: most are lower than a block. */
public final class LowKinds1710 {
    private LowKinds1710() {}

    public static class Grass extends BlockTallGrass {}

    public static class Bush extends BlockDeadBush {}

    public static class Wire extends BlockRedstoneWire {}

    public static class Table extends BlockEnchantmentTable {}

    public static class Repeater extends BlockRedstoneRepeater {
        public Repeater() {
            super(false);
        }
    }

    public static class Tall extends BlockDoublePlant {}

    public static class Hook extends BlockTripWireHook {}
}
