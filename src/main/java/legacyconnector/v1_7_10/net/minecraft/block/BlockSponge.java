package legacyconnector.v1_7_10.net.minecraft.block;

import legacyconnector.v1_7_10.net.minecraft.block.material.Material;
import legacyconnector.v1_7_10.net.minecraft.creativetab.CreativeTabs;
import org.kylebeep.legacyconnector.v1_7_10.bridge.VanillaInfo;

/** The 1.7.10 sponge, for a mod's block built on it; the game's own is the modern block. */
public class BlockSponge extends Block {
    public BlockSponge(VanillaInfo info) {
        super(info);
    }

    protected BlockSponge() {
        super(Material.sponge);
        setCreativeTab(CreativeTabs.tabBlock);
    }
}
