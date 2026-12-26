package legacyconnector.v1_12_2.net.minecraft.item;

import legacyconnector.v1_12_2.net.minecraft.block.BlockLeaves;

/** The item of a leaves block: one subtype per wood type, always the non-decaying (player placed) state. */
public class ItemLeaves extends ItemBlock {
    private final BlockLeaves leaves;

    public ItemLeaves(BlockLeaves block) {
        super(block);
        this.leaves = block;
        setMaxDamage(0);
        setHasSubtypes(true);
    }

    @Override
    public int getMetadata(int damage) {
        return damage | 4;
    }

    @Override
    protected String defaultKey(ItemStack stack) {
        return super.getUnlocalizedName() + "." + leaves.getWoodType(stack.getMetadata()).getUnlocalizedName();
    }

    /** 1.8: the item of a tinted block takes the block's own tint ({@code Block.getRenderColor}); from 1.9 on colour handlers do that. */
    @Override
    public int getColorFromItemStack(ItemStack stack, int renderPass) {
        return leaves.getRenderColor(leaves.getStateFromMeta(stack.getMetadata()));
    }
}
