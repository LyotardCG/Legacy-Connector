package legacyconnector.vb1_7_3.net.minecraft.block;

import java.util.Random;

import legacyconnector.vb1_7_3.net.minecraft.block.material.Material;

/** Beta 1.7.3 {@code BlockStone}: a stone block that drops cobblestone (id 4). */
public class StoneBlock extends Block {
    public StoneBlock(int id, int textureId) {
        super(id, textureId, Material.STONE);
    }

    @Override
    public int getDroppedItemId(int meta, Random random) {
        return 4;
    }
}
