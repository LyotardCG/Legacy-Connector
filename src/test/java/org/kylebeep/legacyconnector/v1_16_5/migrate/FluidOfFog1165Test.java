package org.kylebeep.legacyconnector.v1_16_5.migrate;

import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Proxy;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.material.FogType;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.GameForTests;

/** 1.16.5's {@code Camera.getFluidInCamera} answered the fluid itself, 1.21.1's a kind of fog. */
class FluidOfFog1165Test {
    private static BlockGetter of(FluidState fluid) {
        return (BlockGetter) Proxy.newProxyInstance(BlockGetter.class.getClassLoader(), new Class<?>[] {BlockGetter.class},
                (p, m, a) -> m.getName().equals("getFluidState") ? a[0].equals(BlockPos.ZERO) ? fluid : Fluids.EMPTY.defaultFluidState() : m.getName().equals("getBlockState") ? net.minecraft.world.level.block.Blocks.AIR.defaultBlockState() : null);
    }

    @Test
    void theHookGetsTheLevelsFluid() {
        GameForTests.boot();
        FluidState flowing = Fluids.FLOWING_WATER.getFlowing(4, false);
        assertSame(flowing, MixinTargets1165.fluidAt(FogType.WATER, of(flowing), BlockPos.ZERO, 0.1), "water by its tag, yet not the source");
        assertSame(Fluids.EMPTY.defaultFluidState(), MixinTargets1165.fluidAt(FogType.NONE, of(flowing), BlockPos.ZERO, 0.95), "above the surface");
        assertSame(Fluids.LAVA.defaultFluidState(), MixinTargets1165.fluidAt(FogType.LAVA, of(Fluids.EMPTY.defaultFluidState()), BlockPos.ZERO, 0.5), "lava in front of the camera");
    }

    @Test
    void anUnchangedAnswerKeepsTheGamesFog() {
        GameForTests.boot();
        assertSame(FogType.POWDER_SNOW, MixinTargets1165.fogOfFluid(MixinTargets1165.fluidOfFog(FogType.POWDER_SNOW, null), FogType.POWDER_SNOW));
        MixinTargets1165.fluidOfFog(FogType.WATER, null);
        assertSame(FogType.NONE, MixinTargets1165.fogOfFluid(Fluids.EMPTY.defaultFluidState(), FogType.WATER), "a changed one counts");
    }
}
