package testmod1122;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.BlockBed;
import legacyconnector.v1_12_2.net.minecraft.block.BlockButton;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFalling;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFarmland;
import legacyconnector.v1_12_2.net.minecraft.block.BlockFire;
import legacyconnector.v1_12_2.net.minecraft.block.BlockLeaves;
import legacyconnector.v1_12_2.net.minecraft.block.BlockLilyPad;
import legacyconnector.v1_12_2.net.minecraft.block.BlockPlanks;
import legacyconnector.v1_12_2.net.minecraft.block.BlockRedstoneTorch;
import legacyconnector.v1_12_2.net.minecraft.block.BlockTNT;
import legacyconnector.v1_12_2.net.minecraft.block.BlockTorch;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.item.EntityBoat;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.entity.projectile.EntityArrow;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.util.EnumParticleTypes;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** Blocks of a mod that extend the game's and add nothing, what falls on them, and a world that remembers what is done to it. */
public final class Trodden1122 {
    private Trodden1122() {}

    public static final class Yard extends World {
        public final Map<BlockPos, IBlockState> states = new HashMap<>();
        public final List<EnumParticleTypes> particles = new ArrayList<>();
        public final List<double[]> places = new ArrayList<>();
        public final List<String> done = new ArrayList<>();
        public final List<Entity> entities = new ArrayList<>();
        public boolean rain;

        public Yard() {
            super((net.minecraft.world.level.LevelAccessor) null);
        }

        @Override
        public IBlockState getBlockState(BlockPos pos) {
            return states.getOrDefault(pos, Blocks.STONE.getDefaultState());
        }

        @Override
        public boolean setBlockState(BlockPos pos, IBlockState state, int flags) {
            states.put(new BlockPos(pos), state);
            return true;
        }

        @Override
        public boolean destroyBlock(BlockPos pos, boolean drop) {
            done.add("destroyed " + drop);
            return setBlockState(pos, Blocks.AIR.getDefaultState(), 3);
        }

        @Override
        public void scheduleUpdate(BlockPos pos, Block block, int delay) {
            done.add("again in " + delay);
        }

        @Override
        public void notifyNeighborsOfStateChange(BlockPos pos, Block block, boolean observers) {}

        @Override
        public boolean isRainingAt(BlockPos pos) {
            return rain;
        }

        @Override
        public List getEntitiesWithinAABB(Class type, AxisAlignedBB box) {
            return entities.stream().filter(type::isInstance).toList();
        }

        @Override
        public List getEntitiesWithinAABBExcludingEntity(Entity except, AxisAlignedBB box) {
            return entities.stream().filter(e -> e != except && e.getEntityBoundingBox().intersects(box)).toList();
        }

        @Override
        public void spawnParticle(EnumParticleTypes type, double x, double y, double z, double vx, double vy, double vz, int... more) {
            particles.add(type);
            places.add(new double[] {x, y, z});
        }
    }

    /** Something that falls. */
    public static class Faller extends Entity {
        public List<String> falls;
        public boolean sneaks, tramples;

        protected Faller() {
            super((World) null);
        }

        public static Faller make() throws ReflectiveOperationException {
            var faller = org.kylebeep.legacyconnector.Allocated.of(Faller.class);
            faller.falls = new ArrayList<>();
            return faller;
        }

        @Override
        public void fall(float distance, float multiplier) {
            falls.add(distance + " x" + multiplier);
        }

        @Override
        public boolean isSneaking() {
            return sneaks;
        }

        @Override
        public boolean canTrample(World world, Block block, BlockPos pos, float distance) {
            return tramples;
        }

        @Override
        public void setPositionAndUpdate(double x, double y, double z) {
            falls.add(String.format(java.util.Locale.ROOT, "lifted to %.3f", y));
        }

        @Override
        public void entityInit() {}

        @Override
        public void readEntityFromNBT(NBTTagCompound tag) {}

        @Override
        public void writeEntityToNBT(NBTTagCompound tag) {}
    }

    public static final class Arrow extends EntityArrow {
        public boolean burns;

        private Arrow() {
            super((World) null);
        }

        public static Arrow make(boolean burns) throws ReflectiveOperationException {
            var arrow = org.kylebeep.legacyconnector.Allocated.of(Arrow.class);
            arrow.burns = burns;
            return arrow;
        }

        @Override
        public boolean isBurning() {
            return burns;
        }

        @Override
        public ItemStack getArrowStack() {
            return ItemStack.EMPTY;
        }
    }

    public static final class Boat extends EntityBoat {
        private Boat() {
            super((World) null);
        }
    }

    /** Only counts the calls of the base method, as a soft block of a mod makes them. */
    public static final class Pillow extends Block {
        public Pillow() {
            super(Material.CLOTH);
        }

        @Override
        public void onFallenUpon(World world, BlockPos pos, Entity entity, float distance) {
            super.onFallenUpon(world, pos, entity, distance * 0.25F);
        }
    }

    public static final class Bed extends BlockBed {}

    public static final class Farmland extends BlockFarmland {}

    public static final class LilyPad extends BlockLilyPad {}

    public static final class Torch extends BlockTorch {}

    public static final class RedTorch extends BlockRedstoneTorch {
        public RedTorch(boolean lit) {
            super(lit);
        }
    }

    public static final class Sand extends BlockFalling {}

    public static final class Fire extends BlockFire {}

    public static final class Leaves extends BlockLeaves {
        @Override
        public BlockPlanks.EnumType getWoodType(int meta) {
            return null;
        }

        @Override
        public List<ItemStack> onSheared(ItemStack item, legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess world, BlockPos pos, int fortune) {
            return List.of();
        }
    }

    public static final class Tnt extends BlockTNT {
        public final List<String> lit = new ArrayList<>();

        @Override
        public void explode(World world, BlockPos pos, IBlockState state, EntityLivingBase igniter) {
            lit.add("explode=" + state.getValue(EXPLODE));
        }
    }

    public static final class Button extends BlockButton {
        public final List<String> sounds = new ArrayList<>();

        public Button(boolean wooden) {
            super(wooden);
        }

        @Override
        public void playClickSound(EntityPlayer player, World world, BlockPos pos) {
            sounds.add("click");
        }

        @Override
        public void playReleaseSound(World world, BlockPos pos) {
            sounds.add("release");
        }
    }
}
