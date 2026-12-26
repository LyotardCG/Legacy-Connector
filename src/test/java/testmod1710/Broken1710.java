package testmod1710;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import legacyconnector.v1_7_10.net.minecraft.block.Block;
import legacyconnector.v1_7_10.net.minecraft.block.BlockBed;
import legacyconnector.v1_7_10.net.minecraft.block.BlockGlass;
import legacyconnector.v1_7_10.net.minecraft.block.BlockIce;
import legacyconnector.v1_7_10.net.minecraft.block.BlockLeaves;
import legacyconnector.v1_7_10.net.minecraft.block.BlockRedstoneTorch;
import legacyconnector.v1_7_10.net.minecraft.block.BlockTorch;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.entity.Entity;
import legacyconnector.v1_7_10.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_7_10.net.minecraft.entity.player.PlayerCapabilities;
import legacyconnector.v1_7_10.net.minecraft.init.Items;
import legacyconnector.v1_7_10.net.minecraft.item.Item;
import legacyconnector.v1_7_10.net.minecraft.item.ItemStack;
import legacyconnector.v1_7_10.net.minecraft.util.ChunkCoordinates;
import legacyconnector.v1_7_10.net.minecraft.util.IChatComponent;
import legacyconnector.v1_7_10.net.minecraft.world.EnumSkyBlock;
import legacyconnector.v1_7_10.net.minecraft.world.Explosion;
import legacyconnector.v1_7_10.net.minecraft.world.World;
import legacyconnector.v1_7_10.net.minecraft.world.biome.BiomeGenBase;

/** Blocks of a mod that extend the game's and add nothing, in a world that remembers what is done to it. */
public final class Broken1710 {
    private Broken1710() {}

    public static final class Yard extends BlockWorld1710 {
        public final Map<List<Integer>, Integer> metas = new HashMap<>();
        public final List<String> particles = new ArrayList<>();
        public final List<double[]> places = new ArrayList<>();
        public final List<String> blasts = new ArrayList<>();
        public int light;
        public boolean rain;

        @Override
        public boolean setBlock(int x, int y, int z, Block block, int meta, int flags) {
            metas.put(List.of(x, y, z), meta);
            return super.setBlock(x, y, z, block, meta, flags);
        }

        @Override
        public boolean setBlockMetadataWithNotify(int x, int y, int z, int meta, int flags) {
            metas.put(List.of(x, y, z), meta);
            return true;
        }

        @Override
        public int getBlockMetadata(int x, int y, int z) {
            return metas.getOrDefault(List.of(x, y, z), 0);
        }

        @Override
        public int getSavedLightValue(EnumSkyBlock type, int x, int y, int z) {
            return type == EnumSkyBlock.Block ? light : 0;
        }

        @Override
        public boolean isSideSolid(int x, int y, int z, legacyconnector.v1_7_10.net.minecraftforge.common.util.ForgeDirection side, boolean otherwise) {
            return !isAirBlock(x, y, z);
        }

        @Override
        public boolean canLightningStrikeAt(int x, int y, int z) {
            return rain;
        }

        @Override
        public BiomeGenBase getBiomeGenForCoords(int x, int z) {
            return BiomeGenBase.plains;
        }

        @Override
        public Explosion newExplosion(Entity entity, double x, double y, double z, float strength, boolean fire, boolean smoke) {
            blasts.add(x + "," + y + "," + z + " " + strength + " " + fire + " " + smoke);
            return null;
        }

        @Override
        public void spawnParticle(String name, double x, double y, double z, double vx, double vy, double vz) {
            particles.add(name);
            places.add(new double[] {x, y, z});
        }
    }

    /** What the blocks dropped, and who {@code harvesters} named meanwhile. */
    public static final List<String> DROPS = new ArrayList<>();

    private static String told(ItemStack stack, Object player) {
        return (stack.getItem() == Items.diamond ? "itself" : stack.getItem() == Items.bed ? "bed" : stack.getItem() == Items.coal ? "coal" : "other")
                + (player == null ? "" : " for a player");
    }

    public static final class Ice extends BlockIce {
        @Override
        public void dropBlockAsItem(World world, int x, int y, int z, ItemStack stack) {
            DROPS.add(told(stack, harvesters.get()));
        }

        @Override
        public ItemStack createStackedBlock(int meta) {
            return new ItemStack(Items.diamond);
        }
    }

    public static final class Glass extends BlockGlass {
        public Glass() {
            super(Material.glass, false);
        }

        @Override
        public void dropBlockAsItem(World world, int x, int y, int z, ItemStack stack) {
            DROPS.add(told(stack, harvesters.get()));
        }
    }

    /** A block that drops one coal more for each level of Fortune. */
    public static final class Ore extends Block {
        public Ore() {
            super(Material.rock);
        }

        @Override
        public Item getItemDropped(int meta, Random random, int fortune) {
            return Items.coal;
        }

        @Override
        public int quantityDropped(int meta, int fortune, Random random) {
            return 1 + fortune;
        }

        @Override
        public void dropBlockAsItem(World world, int x, int y, int z, ItemStack stack) {
            DROPS.add(told(stack, harvesters.get()));
        }

        @Override
        public ItemStack createStackedBlock(int meta) {
            return new ItemStack(Items.diamond);
        }
    }

    /** A machine that says it can be taken whole. */
    public static final class Machine extends Block {
        private final boolean says;

        public Machine(boolean says) {
            super(Material.rock);
            this.says = says;
        }

        @Override
        public boolean hasTileEntity(int meta) {
            return meta == 1;
        }

        @Override
        public boolean canSilkHarvest() {
            return says || super.canSilkHarvest();
        }
    }

    public static final class Bed extends BlockBed {
        @Override
        public void dropBlockAsItem(World world, int x, int y, int z, ItemStack stack) {
            DROPS.add(told(stack, harvesters.get()));
        }
    }

    public static final class Torch extends BlockTorch {}

    public static final class RedTorch extends BlockRedstoneTorch {
        public RedTorch(boolean lit) {
            super(lit);
        }
    }

    public static final class Leaves extends BlockLeaves {
        public Leaves() {
            super(Material.leaves);
        }
    }

    /** A player without a game: what it holds, what it is told and where it sleeps. */
    public static final class Sleeper extends EntityPlayer {
        public ItemStack held;
        public EnumStatus answer;
        public List<String> told;
        public ChunkCoordinates slept;
        public float exhaustion;

        private Sleeper() {
            super((World) null, null);
        }

        public static Sleeper make(boolean creative) throws ReflectiveOperationException {
            var player = org.kylebeep.legacyconnector.Allocated.of(Sleeper.class);
            var can = new PlayerCapabilities();
            PlayerCapabilities.mcc$set$isCreativeMode(can, creative);
            org.kylebeep.legacyconnector.Allocated.set(player, EntityPlayer.class, "capabilities", can);
            player.told = new ArrayList<>();
            player.answer = EnumStatus.OK;
            return player;
        }

        @Override
        public ItemStack getHeldItem() {
            return held;
        }

        /** No game player stands behind this one. */
        @Override
        public void addExhaustion(float amount) {
            exhaustion += amount;
        }

        @Override
        public EnumStatus sleepInBedAt(int x, int y, int z) {
            slept = new ChunkCoordinates(x, y, z);
            return answer;
        }

        @Override
        public void addChatComponentMessage(IChatComponent message) {
            told.add(((legacyconnector.v1_7_10.net.minecraft.util.ChatComponentTranslation) message).getKey());
        }

        @Override
        public boolean canCommandSenderUseCommand(int level, String command) {
            return false;
        }

        @Override
        public ChunkCoordinates getPlayerCoordinates() {
            return null;
        }

        @Override
        public void addChatMessage(IChatComponent message) {}
    }
}
