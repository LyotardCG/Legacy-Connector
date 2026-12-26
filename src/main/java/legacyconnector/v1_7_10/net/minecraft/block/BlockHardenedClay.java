package legacyconnector.v1_7_10.net.minecraft.block;

import legacyconnector.v1_7_10.net.minecraft.block.material.MapColor;
import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs;
import org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo;

/** The 1.7.10 hardened clay, for a mod's block built on it; the game's own is the modern block. */
public class BlockHardenedClay extends Block {
    public BlockHardenedClay(VanillaInfo info) {
        super(info);
    }

    public BlockHardenedClay() {
        super(Material.rock);
        setCreativeTab(CreativeTabs.tabBlock);
    }

    @Override
    public MapColor getMapColor(int meta) {
        return mcc$vanilla != null ? super.getMapColor(meta) : MapColor.adobeColor;
    }
}
