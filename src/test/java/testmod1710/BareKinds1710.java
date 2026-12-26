package testmod1710;

import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockBeacon;
import legacyconnector.v1_7_10.net.minecraft.block.BlockBush;
import legacyconnector.v1_7_10.net.minecraft.block.BlockColored;
import legacyconnector.v1_7_10.net.minecraft.block.BlockCompressedPowered;
import legacyconnector.v1_7_10.net.minecraft.block.BlockCrops;
import legacyconnector.v1_7_10.net.minecraft.block.BlockDynamicLiquid;
import legacyconnector.v1_7_10.net.minecraft.block.BlockFire;
import legacyconnector.v1_7_10.net.minecraft.block.BlockGlowstone;
import legacyconnector.v1_7_10.net.minecraft.block.BlockGrass;
import legacyconnector.v1_7_10.net.minecraft.block.BlockHay;
import legacyconnector.v1_7_10.net.minecraft.block.BlockMelon;
import legacyconnector.v1_7_10.net.minecraft.block.BlockMycelium;
import legacyconnector.v1_7_10.net.minecraft.block.BlockOldLog;
import legacyconnector.v1_7_10.net.minecraft.block.BlockOre;
import legacyconnector.v1_7_10.net.minecraft.block.BlockPistonExtension;
import legacyconnector.v1_7_10.net.minecraft.block.BlockPistonMoving;
import legacyconnector.v1_7_10.net.minecraft.block.BlockPortal;
import legacyconnector.v1_7_10.net.minecraft.block.BlockSand;
import legacyconnector.v1_7_10.net.minecraft.block.BlockSandStone;
import legacyconnector.v1_7_10.net.minecraft.block.BlockSlab;
import legacyconnector.v1_7_10.net.minecraft.block.BlockSoulSand;
import legacyconnector.v1_7_10.net.minecraft.block.BlockStainedGlassPane;
import legacyconnector.v1_7_10.net.minecraft.block.BlockStairs;
import legacyconnector.v1_7_10.net.minecraft.block.BlockTripWireHook;
import legacyconnector.v1_7_10.net.minecraft.block.BlockVine;
import legacyconnector.v1_7_10.net.minecraft.block.BlockWeb;
import legacyconnector.v1_7_10.net.minecraft.block.material.MapColor;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;

/** A mod's blocks built on vanilla ones that set nothing themselves. */
public final class BareKinds1710 {
    private BareKinds1710() {}

    public static class Bush extends BlockBush { public Bush() { super(Material.plants); } }
    public static class Crop extends BlockCrops {}
    public static class Beacon extends BlockBeacon {}
    public static class Colored extends BlockColored { public Colored() { super(Material.cloth); } }
    public static class Glow extends BlockGlowstone { public Glow() { super(Material.glass); } }
    public static class Grass extends BlockGrass {}
    public static class Mycelium extends BlockMycelium {}
    public static class Log extends BlockOldLog {}
    public static class Ore extends BlockOre {}
    public static class Sand extends BlockSand {}
    public static class Stairs extends BlockStairs { public Stairs(Block of) { super(of, 0); } }
    public static class Powered extends BlockCompressedPowered { public Powered() { super(MapColor.stoneColor); } }
    public static class Hook extends BlockTripWireHook {}
    public static class Pane extends BlockStainedGlassPane {}
    public static class Vine extends BlockVine {}
    public static class Web extends BlockWeb {}
    public static class Flowing extends BlockDynamicLiquid { public Flowing() { super(Material.water); } }
    public static class Fire extends BlockFire {}
    public static class Portal extends BlockPortal {}
    public static class PistonHead extends BlockPistonExtension {}
    public static class Moving extends BlockPistonMoving {}
    public static class Hay extends BlockHay {}
    public static class Melon extends BlockMelon {}
    public static class SandStone extends BlockSandStone {}
    public static class SoulSand extends BlockSoulSand {}

    public static class Slab extends BlockSlab {
        public Slab(boolean two) {
            super(two, Material.rock);
        }
    }
}
