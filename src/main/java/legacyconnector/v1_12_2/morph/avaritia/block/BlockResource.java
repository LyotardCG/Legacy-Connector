package legacyconnector.v1_12_2.morph.avaritia.block;

import legacyconnector.v1_12_2.net.minecraft.block.Block;
import legacyconnector.v1_12_2.net.minecraft.block.SoundType;
import legacyconnector.v1_12_2.net.minecraft.block.material.Material;
import legacyconnector.v1_12_2.net.minecraft.block.properties.IProperty;
import legacyconnector.v1_12_2.net.minecraft.block.properties.PropertyEnum;
import legacyconnector.v1_12_2.net.minecraft.block.state.BlockStateContainer;
import legacyconnector.v1_12_2.net.minecraft.block.state.IBlockState;
import legacyconnector.v1_12_2.net.minecraft.creativetab.CreativeTabs;
import legacyconnector.v1_12_2.net.minecraft.entity.Entity;
import legacyconnector.v1_12_2.net.minecraft.item.ItemStack;
import legacyconnector.v1_12_2.net.minecraft.util.IStringSerializable;
import legacyconnector.v1_12_2.net.minecraft.util.NonNullList;
import legacyconnector.v1_12_2.net.minecraft.util.math.BlockPos;
import legacyconnector.v1_12_2.net.minecraft.world.IBlockAccess;

/** The three storage blocks as the subtypes of one block. In the world they are the native mod's blocks, see {@code ModBlocks.resource}. */
public class BlockResource extends Block {
    public static final PropertyEnum<Type> VARIANT = PropertyEnum.create("type", Type.class);

    public BlockResource() {
        super(Material.IRON);
        setUnlocalizedName("avaritia:block_resource");
        setRegistryName("avaritia:block_resource");
        setSoundType(SoundType.METAL);
        setHarvestLevel("pickaxe", 3);
        setHardness(50.0F);
        setResistance(2000.0F);
        setDefaultState(getBlockState().getBaseState().withProperty(VARIANT, Type.NEUTRONIUM));
    }

    @Override protected BlockStateContainer createBlockState() { return new BlockStateContainer(this, new IProperty[] {VARIANT}); }
    @Override public IBlockState getStateFromMeta(int meta) { return getDefaultState().withProperty(VARIANT, Type.byMetadata(meta)); }
    @Override public int getMetaFromState(IBlockState state) { return ((Type) state.getValue(VARIANT)).getMetadata(); }
    @Override public int damageDropped(IBlockState state) { return getMetaFromState(state); }

    @Override
    public void getSubBlocks(CreativeTabs tab, NonNullList<ItemStack> list) {
        for (Type type : Type.values()) list.add(new ItemStack(this, 1, type.getMetadata()));
    }

    @Override public boolean isBeaconBase(IBlockAccess world, BlockPos pos, BlockPos beacon) { return true; }
    @Override public boolean canEntityDestroy(IBlockState state, IBlockAccess world, BlockPos pos, Entity entity) { return false; }

    public enum Type implements IStringSerializable {
        NEUTRONIUM("neutronium"),
        INFINITY("infinity"),
        CRYSTAL_MATRIX("crystal_matrix");

        private final String name;

        Type(String name) {
            this.name = name;
        }

        public int getMetadata() { return ordinal(); }
        @Override public String getName() { return name; }

        /** The first one for a metadata there is none of. */
        public static Type byMetadata(int meta) {
            return meta < 0 || meta >= values().length ? NEUTRONIUM : values()[meta];
        }
    }
}
