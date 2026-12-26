package org.kylebeep.legacyconnector.v1_20_1;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;

import java.util.List;
import java.util.function.Consumer;
import legacyconnector.v1_20_1.ForgeApi1201;
import legacyconnector.v1_20_1.ForgeApiTail1201;
import legacyconnector.v1_20_1.net.minecraftforge.eventbus.api.Event$Result;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.level.BlockGrowFeatureEvent;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** Forge's {@code blockGrowFeature} (read in Forge 40.3, 43.4 and 47.4): the event it returns holds the feature that is to grow. */
class SaplingGrowEvent1201Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        if (dist.get(null) == null) dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), java.util.Map.of());
        }
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
        NeoForge.EVENT_BUS.start();
    }

    private static Holder<ConfiguredFeature<?, ?>> feature() {
        return Holder.direct(new ConfiguredFeature<>(Feature.NO_OP, FeatureConfiguration.NONE));
    }

    private static legacyconnector.v1_20_1.net.minecraftforge.event.level.SaplingGrowTreeEvent grow(Holder<ConfiguredFeature<?, ?>> asked,
            Consumer<BlockGrowFeatureEvent> handler) {
        NeoForge.EVENT_BUS.addListener(BlockGrowFeatureEvent.class, handler);
        try {
            return ForgeApiTail1201.fireBlockGrowFeature(null, RandomSource.create(1), BlockPos.ZERO, asked);
        } finally {
            NeoForge.EVENT_BUS.unregister(handler);
        }
    }

    @Test
    void theEventHoldsTheFeatureTheCallerAskedWith() {
        var asked = feature();
        var event = grow(asked, e -> assertSame(asked, e.getFeature()));
        assertSame(asked, event.getFeature());
        assertEquals(Event$Result.DEFAULT, ForgeApi1201.eventGetResult(event));
    }

    @Test
    void aHandlersFeatureTakesItsPlace() {
        var other = feature();
        assertSame(other, grow(feature(), e -> e.setFeature(other)).getFeature());
    }

    @Test
    void aStoppedGrowthIsDeniedAndKeepsItsFeature() {
        var asked = feature();
        var event = grow(asked, e -> e.setCanceled(true));
        assertEquals(Event$Result.DENY, ForgeApi1201.eventGetResult(event));
        assertSame(asked, event.getFeature());
    }

    @Test
    void noFeatureStaysNone() {
        assertNull(grow(null, e -> {}).getFeature());
    }
}
