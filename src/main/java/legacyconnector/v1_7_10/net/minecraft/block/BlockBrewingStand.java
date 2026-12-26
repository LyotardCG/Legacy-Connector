package legacyconnector.v1_7_10.net.minecraft.block;

/** The brewing stand: three bottle arms around a rod on a base plate; RenderBlocks draws it (render type 25). */
public class BlockBrewingStand extends BlockContainer {
    public java.util.Random rand = new java.util.Random();
    public legacyconnector.v1_7_10.net.minecraft.util.IIcon iconBrewingStandBase;

    public BlockBrewingStand(org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo info) {
        super(info);
    }

    public BlockBrewingStand() {
        super(legacyconnector.v1_7_10.net.minecraft.block.material.Material.iron);
    }

    @Override
    public void registerBlockIcons(legacyconnector.v1_7_10.net.minecraft.client.renderer.texture.IIconRegister register) {
        super.registerBlockIcons(register);
        iconBrewingStandBase = register.registerIcon(getTextureName() + "_base");
    }

    @Override
    public legacyconnector.v1_7_10.net.minecraft.util.IIcon getIcon(int side, int meta) {
        return mcc$ownIcon() != null ? blockIcon : mcc$vanillaIcon("brewing_stand");
    }

    public legacyconnector.v1_7_10.net.minecraft.util.IIcon getIconBrewingStandBase() {
        return iconBrewingStandBase != null ? iconBrewingStandBase : mcc$vanillaIcon("brewing_stand_base");
    }

    @Override
    public boolean isOpaqueCube() {
        return false;
    }

    @Override
    public boolean renderAsNormalBlock() {
        return false;
    }

    @Override
    public int getRenderType() {
        return 25;
    }

    @Override
    public void setBlockBoundsForItemRender() {
        setBlockBounds(0.0F, 0.0F, 0.0F, 1.0F, 0.125F, 1.0F);
    }

    /** Smoke over the rod. */
    @Override
    public void randomDisplayTick(legacyconnector.v1_7_10.net.minecraft.world.World world, int x, int y, int z, java.util.Random random) {
        if (mcc$vanilla != null) {
            super.randomDisplayTick(world, x, y, z, random); // the game's own block shows its own
            return;
        }
        double px = x + 0.4F + random.nextFloat() * 0.2F;
        double py = y + 0.7F + random.nextFloat() * 0.3F;
        double pz = z + 0.4F + random.nextFloat() * 0.2F;
        world.spawnParticle("smoke", px, py, pz, 0.0D, 0.0D, 0.0D);
    }
}
