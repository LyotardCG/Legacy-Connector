package legacyconnector.v1_20_1.net.minecraftforge.common;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Forge 1.20.1's plantable marker (crops, saplings, flowers); removed in NeoForge 1.21.1, kept so the classes that implement it load. Forge's
 * {@code BushBlock}, {@code CactusBlock} and {@code SugarCaneBlock} implemented it, so vanilla's plants were plantables a mod could cast to and ask
 * (Just Enough Resources' plant entries): the layer's mixins ({@code PlantableVanilla1201Mixin}) give those classes the interface again.
 */
public interface IPlantable {
    /** Forge 1.20.1's default: by the vanilla class (crops and stems grow on farmland, nether wart on soul sand, ...), else plains. */
    default PlantType getPlantType(BlockGetter level, BlockPos pos) {
        if (this instanceof net.minecraft.world.level.block.CropBlock || this instanceof net.minecraft.world.level.block.StemBlock) return PlantType.CROP;
        if (this == net.minecraft.world.level.block.Blocks.DEAD_BUSH) return PlantType.DESERT;
        if (this == net.minecraft.world.level.block.Blocks.LILY_PAD) return PlantType.WATER;
        if (this == net.minecraft.world.level.block.Blocks.RED_MUSHROOM || this == net.minecraft.world.level.block.Blocks.BROWN_MUSHROOM) return PlantType.CAVE;
        if (this == net.minecraft.world.level.block.Blocks.NETHER_WART) return PlantType.NETHER;
        return PlantType.PLAINS;
    }

    /** Forge's {@code BushBlock} and its crops implemented this, so mod plants extending them do not: the block's own state at the position, else its default one. */
    default BlockState getPlant(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        if (this instanceof Block block && !state.is(block)) return block.defaultBlockState();
        return state;
    }
}
