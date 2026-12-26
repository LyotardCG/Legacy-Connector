package legacyconnector.vb1_7_3.net.minecraft.block;

import java.util.Random;

import legacyconnector.vb1_7_3.net.minecraft.block.material.Material;

/** Beta's ore (MCP {@code BlockOre}): stone that drops itself, except for the game's coal, diamond and lapis ores. */
public class OreBlock extends Block {
    private static final int COAL_ORE = 16, LAPIS_ORE = 21, DIAMOND_ORE = 56;
    private static final int COAL = 263, DIAMOND = 264, DYE = 351, LAPIS_DYE = 4;

    public OreBlock(int id, int textureId) {
        super(id, textureId, Material.STONE);
    }

    @Override
    public int getDroppedItemId(int meta, Random random) {
        return switch (id) {
            case COAL_ORE -> COAL;
            case DIAMOND_ORE -> DIAMOND;
            case LAPIS_ORE -> DYE;
            default -> id;
        };
    }

    @Override
    public int getDroppedItemCount(Random random) {
        return id == LAPIS_ORE ? 4 + random.nextInt(5) : 1;
    }

    @Override
    public int getDroppedItemMeta(int meta) {
        return id == LAPIS_ORE ? LAPIS_DYE : 0;
    }
}
