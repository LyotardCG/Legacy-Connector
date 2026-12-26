package testmod1710;

import java.util.ArrayList;
import java.util.List;
import legacyconnector.v1_7_10.net.minecraft.block.BlockCocoa;
import legacyconnector.v1_7_10.net.minecraft.block.BlockGlass;
import legacyconnector.v1_7_10.net.minecraft.block.BlockHopper;
import legacyconnector.v1_7_10.net.minecraft.block.BlockIce;
import legacyconnector.v1_7_10.net.minecraft.block.BlockPistonBase;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.world.World;

/** A mod's blocks that are vanilla kinds with nothing of their own. */
public final class OwnVanillaKinds1710 {
    public static class Funnel extends BlockHopper { }

    public static class Piston extends BlockPistonBase {
        public Piston(boolean sticky) { super(sticky); }
    }

    public static class Pod extends BlockCocoa {
        public List<String> dropped = new ArrayList<>();
        @Override public void dropBlockAsItemWithChance(World world, int x, int y, int z, int meta, float chance, int fortune) { dropped.add("drop " + meta); }
    }

    public static class Ice extends BlockIce {
        public List<ItemStack> dropped = new ArrayList<>();
        @Override public void dropBlockAsItem(World world, int x, int y, int z, ItemStack stack) { dropped.add(stack); }
    }

    public static class Pane extends BlockGlass {
        public Pane() { super(Material.glass, false); }
    }

    private OwnVanillaKinds1710() { }
}
