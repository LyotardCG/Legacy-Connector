package legacyconnector.v1_12_2.net.minecraft.block;

import java.util.Random;
import legacyconnector.v1_12_2.net.minecraft.block.material.MapColor;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyBool;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyDirection;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase;
import legacyconnector.v1_12_2.net.minecraft.entity.player.EntityPlayer;
import legacyconnector.v1_12_2.net.minecraft.init.Blocks;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.nbt.NBTTagCompound;
import legacyconnector.v1_12_2.net.minecraft.tileentity.CommandBlockBaseLogic;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntity;
import legacyconnector.v1_12_2.net.minecraft.tileentity.TileEntityCommandBlock;
import legacyconnector.v1_12_2.net.minecraft.util.EnumBlockRenderType;
import legacyconnector.v1_12_2.net.minecraft.util.EnumFacing;
import legacyconnector.v1_12_2.net.minecraft.util.EnumHand;
import legacyconnector.v1_12_2.net.minecraft.util.Mirror;
import legacyconnector.v1_12_2.net.minecraft.util.Rotation;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.World;
import org.kylebeep.legacyconnector.v1_12_2.bridge.VanillaSwap1122;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** 1.12.2's command block: metadata is the facing, bit 8 the condition; the chain behind it runs along the facing. */
public class BlockCommandBlock extends BlockContainer {
    private static final Logger LOGGER = LoggerFactory.getLogger("LegacyConnector/Blocks");
    public static final PropertyDirection FACING = BlockDirectional.FACING;
    public static final PropertyBool CONDITIONAL = PropertyBool.create("conditional");

    public BlockCommandBlock(MapColor color) {
        super(Material.IRON, color);
        setDefaultState(blockState.getBaseState().withProperty(FACING, EnumFacing.NORTH).withProperty(CONDITIONAL, false));
    }

    @Override
    public TileEntity createNewTileEntity(World worldIn, int meta) {
        TileEntityCommandBlock tile = new TileEntityCommandBlock();
        tile.setAuto(this == Blocks.CHAIN_COMMAND_BLOCK);
        return tile;
    }

    @Override
    public void neighborChanged(IBlockState state, World worldIn, BlockPos pos, Block blockIn, BlockPos fromPos) {
        if (VanillaSwap1122.superToVanilla(this)) return; // a swapped vanilla block's super call
        if (worldIn.isRemote || !(worldIn.getTileEntity(pos) instanceof TileEntityCommandBlock tile)) return;
        boolean powered = worldIn.isBlockPowered(pos);
        boolean was = tile.isPowered();
        tile.setPowered(powered);
        if (was || tile.isAuto() || tile.getMode() == TileEntityCommandBlock.Mode.SEQUENCE || !powered) return;
        tile.setConditionMet();
        worldIn.scheduleUpdate(pos, this, tickRate(worldIn));
    }

    @Override
    public void updateTick(World worldIn, BlockPos pos, IBlockState state, Random rand) {
        if (VanillaSwap1122.superToVanilla(this)) return; // a swapped vanilla block's super call
        if (worldIn.isRemote || !(worldIn.getTileEntity(pos) instanceof TileEntityCommandBlock tile)) return;
        CommandBlockBaseLogic logic = tile.getCommandBlockLogic();
        boolean says = logic.getCommand() != null && !logic.getCommand().isEmpty();
        TileEntityCommandBlock.Mode mode = tile.getMode();
        boolean met = tile.isConditionMet();
        if (mode == TileEntityCommandBlock.Mode.AUTO) {
            tile.setConditionMet();
            if (met) execute(state, worldIn, pos, logic, says);
            else if (tile.isConditional()) logic.setSuccessCount(0);
            if (tile.isPowered() || tile.isAuto()) worldIn.scheduleUpdate(pos, this, tickRate(worldIn));
        } else if (mode == TileEntityCommandBlock.Mode.REDSTONE) {
            if (met) execute(state, worldIn, pos, logic, says);
            else if (tile.isConditional()) logic.setSuccessCount(0);
        }
        worldIn.updateComparatorOutputLevel(pos, this);
    }

    private void execute(IBlockState state, World worldIn, BlockPos pos, CommandBlockBaseLogic logic, boolean says) {
        if (says) logic.trigger(worldIn);
        else logic.setSuccessCount(0);
        executeChain(worldIn, pos, state.getValue(FACING));
    }

    @Override
    public int tickRate(World worldIn) {
        return 1;
    }

    @Override
    public boolean onBlockActivated(World worldIn, BlockPos pos, IBlockState state, EntityPlayer playerIn, EnumHand hand, EnumFacing facing, float hitX,
            float hitY, float hitZ) {
        if (!(worldIn.getTileEntity(pos) instanceof TileEntityCommandBlock tile) || !playerIn.canUseCommandBlock()) return false;
        playerIn.displayGuiCommandBlock(tile);
        return true;
    }

    @Override
    public boolean hasComparatorInputOverride(IBlockState state) {
        return true;
    }

    @Override
    public int getComparatorInputOverride(IBlockState blockState, World worldIn, BlockPos pos) {
        return worldIn.getTileEntity(pos) instanceof TileEntityCommandBlock tile ? tile.getCommandBlockLogic().getSuccessCount() : 0;
    }

    @Override
    public void onBlockPlacedBy(World worldIn, BlockPos pos, IBlockState state, EntityLivingBase placer, ItemStack stack) {
        if (!(worldIn.getTileEntity(pos) instanceof TileEntityCommandBlock tile)) return;
        CommandBlockBaseLogic logic = tile.getCommandBlockLogic();
        if (stack.hasDisplayName()) logic.setName(stack.getDisplayName());
        if (worldIn.isRemote) return;
        NBTTagCompound tag = stack.getTagCompound();
        if (tag == null || !tag.hasKey("BlockEntityTag", 10)) {
            logic.setTrackOutput(worldIn.getGameRules().getBoolean("sendCommandFeedback"));
            tile.setAuto(this == Blocks.CHAIN_COMMAND_BLOCK);
        }
        if (tile.getMode() == TileEntityCommandBlock.Mode.SEQUENCE) tile.setPowered(worldIn.isBlockPowered(pos));
    }

    @Override
    public int quantityDropped(Random random) {
        return 0;
    }

    @Override
    public EnumBlockRenderType getRenderType(IBlockState state) {
        return EnumBlockRenderType.MODEL;
    }

    @Override
    public IBlockState getStateFromMeta(int meta) {
        return getDefaultState().withProperty(FACING, EnumFacing.byIndex(meta & 7)).withProperty(CONDITIONAL, (meta & 8) != 0);
    }

    @Override
    public int getMetaFromState(IBlockState state) {
        return state.getValue(FACING).getIndex() | (state.getValue(CONDITIONAL) ? 8 : 0);
    }

    @Override
    public IBlockState withRotation(IBlockState state, Rotation rot) {
        return state.withProperty(FACING, rot.rotate(state.getValue(FACING)));
    }

    @Override
    public IBlockState withMirror(IBlockState state, Mirror mirrorIn) {
        return state.withRotation(mirrorIn.toRotation(state.getValue(FACING)));
    }

    @Override
    protected BlockStateContainer createBlockState() {
        return new BlockStateContainer(this, FACING, CONDITIONAL);
    }

    @Override
    public IBlockState getStateForPlacement(World worldIn, BlockPos pos, EnumFacing facing, float hitX, float hitY, float hitZ, int meta,
            EntityLivingBase placer) {
        return getDefaultState().withProperty(FACING, EnumFacing.getDirectionFromEntityLiving(pos, placer)).withProperty(CONDITIONAL, false);
    }

    /** Runs the chain command blocks the facing leads to, as many as the game rule allows. */
    private static void executeChain(World worldIn, BlockPos pos, EnumFacing facing) {
        BlockPos.MutableBlockPos at = new BlockPos.MutableBlockPos(pos);
        int left = worldIn.getGameRules().getInt("maxCommandChainLength");
        while (left-- > 0) {
            at.move(facing);
            IBlockState state = worldIn.getBlockState(at);
            if (state.getBlock() != Blocks.CHAIN_COMMAND_BLOCK || !(worldIn.getTileEntity(at) instanceof TileEntityCommandBlock tile)
                    || tile.getMode() != TileEntityCommandBlock.Mode.SEQUENCE) break;
            if (tile.isPowered() || tile.isAuto()) {
                CommandBlockBaseLogic logic = tile.getCommandBlockLogic();
                if (tile.setConditionMet()) {
                    if (!logic.trigger(worldIn)) break;
                    worldIn.updateComparatorOutputLevel(at, state.getBlock());
                } else if (tile.isConditional()) {
                    logic.setSuccessCount(0);
                }
            }
            facing = state.getValue(FACING);
        }
        if (left <= 0) {
            LOGGER.warn("Commandblock chain tried to execute more than {} steps!", Math.max(worldIn.getGameRules().getInt("maxCommandChainLength"), 0));
        }
    }
}
