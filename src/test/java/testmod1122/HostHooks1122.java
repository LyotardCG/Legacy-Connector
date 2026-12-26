package testmod1122;

import java.util.List;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.potion.Potion;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import legacyconnector.v1_12_2.net.minecraft.world.biome.Biome;

/** Mod classes (outside the layer's packages) that answer the hooks of the *1122 host tests themselves. */
public final class HostHooks1122 {
    private HostHooks1122() {}

    /** A burning ghost: flames, dry in water, deep drops, and it forgives. */
    public static class Ghost extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie {
        public int attackers;
        public int waterAsked;

        public Ghost(World world) {
            super(world);
        }

        @Override
        public boolean canRenderOnFire() {
            return true;
        }

        @Override
        public boolean handleWaterMovement() {
            waterAsked++;
            return false;
        }

        @Override
        public int getMaxFallHeight() {
            return 77;
        }

        @Override
        public void setRevengeTarget(EntityLivingBase attacker) {
            attackers++;
        }
    }

    /** Copies the game's method: writes the inWater field and answers what it held before. */
    public static class Pirate extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie {
        public boolean wet;

        public Pirate(World world) {
            super(world);
        }

        @Override
        public boolean handleWaterMovement() {
            boolean before = mcc$get$inWater(this);
            mcc$set$inWater(this, wet);
            return before;
        }
    }

    /** Answers true and leaves the field alone. */
    public static class SaysWet extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie {
        public SaysWet(World world) {
            super(world);
        }

        @Override
        public boolean handleWaterMovement() {
            return true;
        }
    }

    /** Counts who hurt it, and keeps it. */
    public static class Grudge extends legacyconnector.v1_12_2.net.minecraft.entity.monster.EntityZombie {
        public int attackers;

        public Grudge(World world) {
            super(world);
        }

        @Override
        public void setRevengeTarget(EntityLivingBase attacker) {
            attackers++;
            super.setRevengeTarget(attacker);
        }
    }

    /** A bed whose direction is no property. */
    public static class SleepingBag extends Block {
        public Boolean occupied;

        public SleepingBag() {
            super(Material.CLOTH);
        }

        @Override
        public boolean isBed(IBlockState state, IBlockAccess world, BlockPos pos, Entity player) {
            return true;
        }

        @Override
        public EnumFacing getBedDirection(IBlockState state, IBlockAccess world, BlockPos pos) {
            return EnumFacing.EAST;
        }

        @Override
        public BlockPos getBedSpawnPosition(IBlockState state, IBlockAccess world, BlockPos pos, EntityPlayer player) {
            return pos.add(2, 0, 0);
        }

        @Override
        public void setBedOccupied(IBlockAccess world, BlockPos pos, EntityPlayer player, boolean occupied) {
            this.occupied = occupied;
        }

        @Override
        public boolean canEntitySpawn(IBlockState state, Entity entity) {
            return false;
        }
    }

    /** Eternal day over one biome of its own. */
    public static class SunnyProvider extends legacyconnector.v1_12_2.net.minecraft.world.WorldProviderSurface {
        public Biome biome;

        @Override
        public boolean isDaytime() {
            return true;
        }

        @Override
        public Biome getBiomeForCoords(BlockPos pos) {
            return biome;
        }
    }

    /** Answers with the chunk's biome, as vanilla's own body did. */
    public static class ChunkReadingProvider extends legacyconnector.v1_12_2.net.minecraft.world.WorldProviderSurface {
        public legacyconnector.v1_12_2.net.minecraft.world.chunk.Chunk chunk;

        @Override
        public Biome getBiomeForCoords(BlockPos pos) {
            return chunk.getBiome(pos, null);
        }
    }

    /** A world whose own answer is one biome. */
    public static class OneBiomeWorld extends legacyconnector.v1_12_2.net.minecraft.world.World {
        public Biome own;

        public OneBiomeWorld() {
            super((net.minecraft.world.level.LevelAccessor) null);
        }

        @Override
        public Biome getBiomeForCoordsBody(BlockPos pos) {
            return own;
        }
    }

    /** Clouds above the mountains. */
    public static class HighClouds extends legacyconnector.v1_12_2.net.minecraft.world.WorldType {
        public HighClouds() {
            super("high");
        }

        @Override
        public float getCloudHeight() {
            return 200;
        }
    }

    /** Ended by the items it names. */
    public static class CuredBy extends Potion {
        public List<ItemStack> items = List.of();

        public CuredBy() {
            super(false, 0);
        }

        @Override
        public List<ItemStack> getCurativeItems() {
            return items;
        }
    }
}
