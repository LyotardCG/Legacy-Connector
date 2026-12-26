package org.kylebeep.legacyconnector.mixin;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;
import legacyconnector.v1_20_1.net.minecraftforge.common.IPlantable;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import org.kylebeep.legacyconnector.v1_20_1.migrate.PlantSoil1201;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Forge's {@code Block.canSustainPlant} with an {@code IPlantable} (to 1.20.1), put back for mods' hooks ({@code E} row of
 * {@code forward/1.20.1/mixin-targets.tsv}); see {@link PlantSoil1201}. It is the only method of that name the class declares: mods name it without a
 * descriptor. {@link BlockStateSoilLegacy1201Mixin} asks it.
 */
@Mixin(value = Block.class, priority = 100)
public abstract class BlockSoilLegacy1201Mixin implements PlantSoil1201.Old {
    @Override
    public boolean canSustainPlant(BlockState state, BlockGetter level, BlockPos pos, Direction facing, IPlantable plantable) {
        return PlantSoil1201.body(state, level, pos, facing, plantable);
    }

    /** {@code Block.canSustainPlant} itself on a block that overrides it (an {@code invokespecial}, which Java code cannot write for its own class). */
    @Unique
    private static volatile MethodHandle legacyconnector$soil;

    @Override
    public boolean legacyconnector$blockSoil(BlockState state, BlockGetter level, BlockPos pos, Direction facing, IPlantable plantable) {
        try {
            MethodHandle soil = legacyconnector$soil;
            if (soil == null) legacyconnector$soil = soil = MethodHandles.lookup().findSpecial(Block.class, "canSustainPlant",
                    MethodType.methodType(boolean.class, BlockState.class, BlockGetter.class, BlockPos.class, Direction.class, IPlantable.class), Block.class);
            return (boolean) soil.invokeExact((Block) (Object) this, state, level, pos, facing, plantable);
        } catch (RuntimeException | Error e) {
            throw e;
        } catch (Throwable e) {
            throw new IllegalStateException(e);
        }
    }
}
