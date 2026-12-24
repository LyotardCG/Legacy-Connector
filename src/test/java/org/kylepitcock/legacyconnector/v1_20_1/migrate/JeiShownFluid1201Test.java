package org.kylepitcock.legacyconnector.v1_20_1.migrate;

import static org.junit.jupiter.api.Assertions.assertSame;

import net.minecraft.SharedConstants;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/**
 * JEI 19 takes only source fluids as ingredients (JEI 15 took any non-empty stack): the layer's {@code IPlatformFluidHelper.create} bridge shows a
 * flowing fluid as its source, so a mod listing every fluid of a tag still gets an ingredient back.
 */
class JeiShownFluid1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        if (net.neoforged.fml.loading.LoadingModList.get() == null)
            net.neoforged.fml.loading.LoadingModList.of(java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.List.of(), java.util.Map.of());
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    @Test
    void flowingFluidsAreShownAsTheirSource() {
        assertSame(Fluids.WATER, JeiCompat.shownFluid(Fluids.FLOWING_WATER));
        assertSame(Fluids.LAVA, JeiCompat.shownFluid(Fluids.FLOWING_LAVA));
    }

    @Test
    void sourceAndEmptyFluidsStay() {
        assertSame(Fluids.WATER, JeiCompat.shownFluid(Fluids.WATER));
        assertSame(Fluids.EMPTY, JeiCompat.shownFluid(Fluids.EMPTY));
    }
}
