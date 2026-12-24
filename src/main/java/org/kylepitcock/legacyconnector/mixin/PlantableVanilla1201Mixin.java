package org.kylepitcock.legacyconnector.mixin;

import legacyconnector.v1_20_1.net.minecraftforge.common.IPlantable;
import net.minecraft.world.level.block.BushBlock;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Forge 1.20.1's {@code BushBlock} (every vanilla crop, sapling, flower, mushroom, stem, nether wart, sweet berry bush and lily pad) was an
 * {@code IPlantable}: a 1.20.1 mod that casts a vanilla crop to one ({@code (IPlantable) Blocks.POTATOES}, Just Enough Resources' plant entries) or asks
 * {@code instanceof IPlantable} gets the answer it got on Forge. The plant type and the plant state are the interface's Forge defaults.
 */
@Mixin(BushBlock.class)
public abstract class PlantableVanilla1201Mixin implements IPlantable {
}
