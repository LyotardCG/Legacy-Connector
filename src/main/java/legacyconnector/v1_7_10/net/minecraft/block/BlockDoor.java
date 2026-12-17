package legacyconnector.v1_7_10.net.minecraft.block;

import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.IconFlipped;
import legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.IIconRegister;
import legacyconnector.v1_7_10.net.minecraft.util.IIcon;

/** A two-block-tall door (and the base of mods' doors). */
public class BlockDoor extends Block {
    public BlockDoor(org.kylepitcock.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    protected BlockDoor(Material material) {
        super(material);
    }

    /** 1.7.10's upper-half icons (plain, mirrored); null for the vanilla wrappers, which take vanilla's door textures. */
    private IIcon[] field_150017_a;
    /** 1.7.10's lower-half icons (plain, mirrored). */
    private IIcon[] field_150016_b;

    /** As 1.7.10: {@code <texture>_upper} and {@code <texture>_lower}, each also mirrored for the hinge side. */
    @Override
    public void registerBlockIcons(IIconRegister register) {
        field_150017_a = new IIcon[2];
        field_150016_b = new IIcon[2];
        field_150017_a[0] = register.registerIcon(getTextureName() + "_upper");
        field_150016_b[0] = register.registerIcon(getTextureName() + "_lower");
        field_150017_a[1] = new IconFlipped(field_150017_a[0], true, false);
        field_150016_b[1] = new IconFlipped(field_150016_b[0], true, false);
    }

    /**
     * 1.7.10 answered the lower half for every metadata; the upper half's metadata (bit 8) answers the upper icon here, so the
     * generated model of a placed upper half shows the right texture.
     */
    @Override
    public IIcon getIcon(int side, int meta) {
        if (field_150016_b == null) return super.getIcon(side, meta);
        return (meta & 8) != 0 && side > 1 ? field_150017_a[0] : field_150016_b[0];
    }

    /** 1.7.10's door faces: upper or lower half, mirrored by facing, open state and hinge side. */
    @Override
    public IIcon getIcon(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z, int side) {
        if (field_150016_b == null) return super.getIcon(world, x, y, z, side);
        if (side == 0 || side == 1) return field_150016_b[0];
        int full = getFullMetadata(world, x, y, z);
        int facing = full & 3;
        boolean flip = false;
        if ((full & 4) != 0) {
            flip = facing == 0 && side == 2 || facing == 1 && side == 5 || facing == 2 && side == 3 || facing == 3 && side == 4;
        } else {
            flip = facing == 0 && side == 5 || facing == 1 && side == 3 || facing == 2 && side == 4 || facing == 3 && side == 2;
            if ((full & 16) != 0) flip = !flip;
        }
        return (full & 8) != 0 ? field_150017_a[flip ? 1 : 0] : field_150016_b[flip ? 1 : 0];
    }

    /** 1.7.10's name for {@link #getFullMetadata}. */
    public int func_150012_g(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        return getFullMetadata(world, x, y, z);
    }

    /** Opens or closes the door (the lower half's open bit). */
    public void func_150014_a(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, boolean open) {
        int meta = world.getBlockMetadata(x, y, z);
        if (((meta & 4) != 0) == open) return;
        int lowerY = (meta & 8) != 0 ? y - 1 : y;
        int lower = world.getBlockMetadata(x, lowerY, z);
        world.setBlockMetadataWithNotify(x, lowerY, z, open ? lower | 4 : lower & ~4, 2);
    }

    /** Whether the door is open, from the metadata of its lower half (either half may be asked). */
    public boolean func_150015_f(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        return (getFullMetadata(world, x, y, z) & 4) != 0;
    }

    /** The lower half's facing and open bits, plus bit 8 for the upper half and bit 16 for a right-hinged door (as 1.7.10 combined both halves). */
    public int getFullMetadata(legacyconnector.v1_7_10.net.minecraft.world.IBlockAccess world, int x, int y, int z) {
        int meta = world.getBlockMetadata(x, y, z);
        boolean upper = (meta & 8) != 0;
        int lower = upper ? world.getBlockMetadata(x, y - 1, z) : meta;
        int top = upper ? meta : world.getBlockMetadata(x, y + 1, z);
        return (lower & 7) | (upper ? 8 : 0) | ((top & 1) != 0 ? 16 : 0);
    }
}
