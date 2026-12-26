package legacyconnector.v1_12_2.net.minecraft.block;

import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyBool;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyEnum;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockFaceShape;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.init.SoundEvents;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.IStringSerializable;
import legacyconnector.v1_12_2.net.minecraft.util.Mirror;
import legacyconnector.v1_12_2.net.minecraft.util.Rotation;
import legacyconnector.v1_12_2.net.minecraft.util.SoundCategory;
import legacyconnector.v1_12_2.net.minecraft.util.math.AxisAlignedBB;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;
import legacyconnector.v1_12_2.net.minecraft.world.World;

/** 1.12.2 levers: a click turns them on or off; on, they power the block they sit on and their neighbours. */
public class BlockLever extends Block {
    public static final PropertyEnum<EnumOrientation> FACING = PropertyEnum.create("facing", EnumOrientation.class);
    public static final PropertyBool POWERED = PropertyBool.create("powered");

    protected static final AxisAlignedBB LEVER_NORTH_AABB = new AxisAlignedBB(0.3125D, 0.20000000298023224D, 0.625D, 0.6875D, 0.800000011920929D, 1.0D);
    protected static final AxisAlignedBB LEVER_SOUTH_AABB = new AxisAlignedBB(0.3125D, 0.20000000298023224D, 0.0D, 0.6875D, 0.800000011920929D, 0.375D);
    protected static final AxisAlignedBB LEVER_WEST_AABB = new AxisAlignedBB(0.625D, 0.20000000298023224D, 0.3125D, 1.0D, 0.800000011920929D, 0.6875D);
    protected static final AxisAlignedBB LEVER_EAST_AABB = new AxisAlignedBB(0.0D, 0.20000000298023224D, 0.3125D, 0.375D, 0.800000011920929D, 0.6875D);
    protected static final AxisAlignedBB LEVER_UP_AABB = new AxisAlignedBB(0.25D, 0.0D, 0.25D, 0.75D, 0.6000000238418579D, 0.75D);
    protected static final AxisAlignedBB LEVER_DOWN_AABB = new AxisAlignedBB(0.25D, 0.4000000059604645D, 0.25D, 0.75D, 1.0D, 0.75D);

    protected BlockLever() {
        super(Material.CIRCUITS);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumOrientation.NORTH).withProperty(POWERED, false));
        setCreativeTab(CreativeTabs.REDSTONE);
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, POWERED);
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, EnumOrientation.byMetadata(meta & 7)).withProperty(POWERED, (meta & 8) > 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getMetadata() | (state.getValue(POWERED) ? 8 : 0);
    }

    @Override
    public AxisAlignedBB getCollisionBoundingBox(IBlockState blockState, IBlockAccess worldIn, BlockPos pos) {
        return NULL_AABB;
    }

    @Override
    public boolean isOpaqueCube(IBlockState state) {
        return false;
    }

    @Override
    public boolean isFullCube(IBlockState state) {
        return false;
    }

    @Override
    public AxisAlignedBB getBoundingBox(IBlockState state, IBlockAccess source, BlockPos pos) {
        return mcc$staticBounds(state);
    }

    @Override
    public AxisAlignedBB mcc$staticBounds(IBlockState state) {
        return switch (state.getValue(FACING).getFacing()) {
            case EAST -> LEVER_EAST_AABB;
            case WEST -> LEVER_WEST_AABB;
            case SOUTH -> LEVER_SOUTH_AABB;
            case NORTH -> LEVER_NORTH_AABB;
            case UP -> LEVER_UP_AABB;
            case DOWN -> LEVER_DOWN_AABB;
        };
    }

    @Override
    public boolean canPlaceBlockOnSide(World worldIn, BlockPos pos, EnumFacing side) {
        return canAttachTo(worldIn, pos, side);
    }

    @Override
    public boolean canPlaceBlockAt(World worldIn, BlockPos pos) {
        for (EnumFacing side : EnumFacing.values()) if (canAttachTo(worldIn, pos, side)) return true;
        return false;
    }

    /** 1.8: the metadata of a lever on that face of a block (before the switch and the second floor/ceiling direction). */
    public static int getMetadataForFacing(EnumFacing facing) {
        return switch (facing) {
            case DOWN -> 0;
            case UP -> 5;
            case NORTH -> 4;
            case SOUTH -> 3;
            case WEST -> 2;
            case EAST -> 1;
        };
    }

    protected static boolean canAttachTo(World worldIn, BlockPos pos, EnumFacing side) {
        return BlockButton.canPlaceBlock(worldIn, pos, side);
    }

    /** Falls off when the block it hangs on is gone. */
    @Override
    public void neighborChanged(IBlockState state, World worldIn, BlockPos pos, Block blockIn, BlockPos fromPos) {
        // asks canPlaceBlockAt first, as the original: a mod's lever that overrides it falls by its own rule
        if (canPlaceBlockAt(worldIn, pos) && canAttachTo(worldIn, pos, state.getValue(FACING).getFacing())) return;
        dropBlockAsItem(worldIn, pos, state, 0);
        worldIn.setBlockToAir(pos);
    }

    @Override
    public boolean onBlockActivated(World worldIn, BlockPos pos, IBlockState state, EntityPlayer playerIn, EnumHand hand, EnumFacing facing, float hitX,
            float hitY, float hitZ) {
        if (worldIn.isRemote) return true;
        state = state.cycleProperty(POWERED);
        worldIn.setBlockState(pos, state, 3);
        // no player: a mod may turn its lever itself (from its scheduled tick)
        worldIn.playSound(null, pos, SoundEvents.BLOCK_LEVER_CLICK, SoundCategory.BLOCKS, 0.3F, state.getValue(POWERED) ? 0.6F : 0.5F);
        notifyNeighbors(worldIn, pos, state);
        return true;
    }

    @Override
    public void breakBlock(World worldIn, BlockPos pos, IBlockState state) {
        if (state.getValue(POWERED)) notifyNeighbors(worldIn, pos, state);
        super.breakBlock(worldIn, pos, state);
    }

    private void notifyNeighbors(World worldIn, BlockPos pos, IBlockState state) {
        worldIn.notifyNeighborsOfStateChange(pos, this, false);
        worldIn.notifyNeighborsOfStateChange(pos.offset(state.getValue(FACING).getFacing().getOpposite()), this, false);
    }

    @Override
    public int getWeakPower(IBlockState blockState, IBlockAccess blockAccess, BlockPos pos, EnumFacing side) {
        return blockState.getValue(POWERED) ? 15 : 0;
    }

    @Override
    public int getStrongPower(IBlockState blockState, IBlockAccess blockAccess, BlockPos pos, EnumFacing side) {
        return blockState.getValue(POWERED) && blockState.getValue(FACING).getFacing() == side ? 15 : 0;
    }

    @Override
    public boolean canProvidePower(IBlockState state) {
        return true;
    }

    /** A lever on the floor or ceiling keeps to its two directions there: a quarter turn swaps them, a half turn changes nothing. */
    @Override
    public IBlockState withRotation(IBlockState state, Rotation rot) {
        EnumOrientation now = state.getValue(FACING);
        EnumFacing side = now.getFacing();
        if (side.getAxis() != EnumFacing.Axis.Y) return state.withProperty(FACING, EnumOrientation.forFacings(rot.rotate(side), EnumFacing.NORTH));
        if (rot != Rotation.CLOCKWISE_90 && rot != Rotation.COUNTERCLOCKWISE_90) return state;
        return state.withProperty(FACING, switch (now) {
            case UP_X -> EnumOrientation.UP_Z;
            case UP_Z -> EnumOrientation.UP_X;
            case DOWN_X -> EnumOrientation.DOWN_Z;
            default -> EnumOrientation.DOWN_X;
        });
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirrorIn) {
        return state.withRotation(mirrorIn.toRotation(state.getValue(FACING).getFacing()));
    }

    @Override
    public BlockFaceShape getBlockFaceShape(IBlockAccess worldIn, IBlockState state, BlockPos pos, EnumFacing face) {
        return BlockFaceShape.UNDEFINED;
    }

    /** How the lever is attached and which way it points (metadata 0-7). */
    public enum EnumOrientation implements IStringSerializable {
        DOWN_X(0, "down_x", EnumFacing.DOWN), EAST(1, "east", EnumFacing.EAST), WEST(2, "west", EnumFacing.WEST), SOUTH(3, "south", EnumFacing.SOUTH),
        NORTH(4, "north", EnumFacing.NORTH), UP_Z(5, "up_z", EnumFacing.UP), UP_X(6, "up_x", EnumFacing.UP), DOWN_Z(7, "down_z", EnumFacing.DOWN);

        private static final EnumOrientation[] META_LOOKUP = new EnumOrientation[values().length];
        private final int meta;
        private final String name;
        private final EnumFacing facing;

        EnumOrientation(int meta, String name, EnumFacing facing) {
            this.meta = meta;
            this.name = name;
            this.facing = facing;
        }

        public int getMetadata() {
            return meta;
        }

        public EnumFacing getFacing() {
            return facing;
        }

        @Override
        public String toString() {
            return name;
        }

        public static EnumOrientation byMetadata(int meta) {
            if (meta < 0 || meta >= META_LOOKUP.length) meta = 0;
            return META_LOOKUP[meta];
        }

        public static EnumOrientation forFacings(EnumFacing clickedSide, EnumFacing entityFacing) {
            switch (clickedSide) {
                case DOWN:
                    switch (entityFacing.getAxis()) {
                        case X:
                            return DOWN_X;
                        case Z:
                            return DOWN_Z;
                        default:
                            throw new IllegalArgumentException("Invalid entityFacing " + entityFacing + " for facing " + clickedSide);
                    }
                case UP:
                    switch (entityFacing.getAxis()) {
                        case X:
                            return UP_X;
                        case Z:
                            return UP_Z;
                        default:
                            throw new IllegalArgumentException("Invalid entityFacing " + entityFacing + " for facing " + clickedSide);
                    }
                case NORTH:
                    return NORTH;
                case SOUTH:
                    return SOUTH;
                case WEST:
                    return WEST;
                case EAST:
                    return EAST;
                default:
                    throw new IllegalArgumentException("Invalid facing: " + clickedSide);
            }
        }

        @Override
        public String getName() {
            return name;
        }

        static {
            for (EnumOrientation o : values()) META_LOOKUP[o.getMetadata()] = o;
        }
    }

    /** 1.12: the clicked face if the lever can hang there, else another side it can, else the floor; turned to the placer. */
    @Override
    public legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState getStateForPlacement(legacyconnector.v1_12_2.net.minecraft.world.World world,
            legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta,
            legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase placer) {
        var state = getDefaultState().withProperty(POWERED, false);
        EnumFacing looking = placer == null ? EnumFacing.NORTH : placer.getHorizontalFacing();
        if (BlockButton.canPlaceBlock(world, pos, facing)) return state.withProperty(FACING, EnumOrientation.forFacings(facing, looking));
        for (EnumFacing side : new EnumFacing[] {EnumFacing.NORTH, EnumFacing.EAST, EnumFacing.SOUTH, EnumFacing.WEST}) {
            if (side != facing && BlockButton.canPlaceBlock(world, pos, side)) return state.withProperty(FACING, EnumOrientation.forFacings(side, looking));
        }
        return world.getBlockState(pos.down()).isTopSolid() ? state.withProperty(FACING, EnumOrientation.forFacings(EnumFacing.UP, looking)) : state;
    }
}
