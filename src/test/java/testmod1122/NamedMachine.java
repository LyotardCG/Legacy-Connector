package testmod1122;

import legacyconnector.v1_12_2.net.minecraft.block.BlockContainer;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.init.Items;
import legacyconnector.v1_12_2.net.minecraft.item.Item;
import legacyconnector.v1_12_2.net.minecraft.stats.StatBase;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.util.text.ITextComponent;
import legacyconnector.v1_12_2.net.minecraft.util.text.TextComponentString;
import legacyconnector.v1_12_2.net.minecraft.world.IWorldNameable;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** A machine that can be renamed, with no harvesting of its own. */
public class NamedMachine extends BlockContainer {
    public Item drops = Items.DIAMOND;

    public NamedMachine() {
        super(Material.ROCK);
    }

    @Override
    public TileEntity createNewTileEntity(World world, int meta) {
        return new Tile();
    }

    @Override
    public Item getItemDropped(IBlockState state, java.util.Random rand, int fortune) {
        return drops;
    }

    @Override
    public int quantityDropped(java.util.Random rand) {
        return 3;
    }

    public static class Tile extends TileEntity implements IWorldNameable {
        public String name;

        @Override
        public String getName() {
            return name == null ? "container.machine" : name;
        }

        @Override
        public boolean hasCustomName() {
            return name != null;
        }

        @Override
        public ITextComponent getDisplayName() {
            return new TextComponentString(getName());
        }
    }

    /** Counts what harvesting costs; made without its constructor. */
    public static class Miner extends EntityPlayer {
        public int stats;
        public float exhaustion;

        public Miner(World world) {
            super(world, null);
        }

        @Override
        public void addStat(StatBase stat) {
            if (stat != null) stats++;
        }

        @Override
        public void addExhaustion(float amount) {
            exhaustion += amount;
        }

        @Override
        public boolean isSpectator() {
            return false;
        }

        @Override
        public boolean isCreative() {
            return false;
        }
    }
}
