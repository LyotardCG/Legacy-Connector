package org.kylebeep.legacyconnector.v1_14_4.migrate;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import net.minecraft.SharedConstants;
import net.minecraft.core.BlockPos;
import net.minecraft.server.Bootstrap;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.RandomPatchConfiguration;
import net.minecraft.world.level.levelgen.feature.configurations.SimpleBlockConfiguration;
import net.minecraft.world.level.levelgen.placement.HeightmapPlacement;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.kylebeep.legacyconnector.v1_17_1.world.DecoratedFeature1171;
import org.kylebeep.legacyconnector.v1_17_1.world.Features1171;

/** 1.14's plant and tree constants are the game's configured features of today; a mod's flower feature needs only its flower. */
class Plants1144Test {
    @BeforeAll
    static void bootstrap() throws Exception {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        dist.set(null, net.neoforged.api.distmarker.Dist.DEDICATED_SERVER);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        }
        SharedConstants.tryDetectVersion();
        Bootstrap.bootStrap();
    }

    private static ConfiguredFeature<?, ?> made(String name, FeatureConfiguration config) {
        return Features1171.configured(Plants1144.feature(name), config);
    }

    @Test
    void everyConstantWithoutAConfigurationIsOneOfTheGamesFeatures() throws Exception {
        var same = Plants1144.class.getDeclaredField("SAME");
        same.setAccessible(true);
        for (Object name : ((Map<?, ?>) same.get(null)).keySet()) {
            ConfiguredFeature<?, ?> f = made((String) name, NoneFeatureConfiguration.INSTANCE);
            if (f.config() instanceof DecoratedFeature1171.Config inner) f = inner.feature().value();
            assertFalse(f.feature() == Feature.NO_OP || f.feature() instanceof Features1171.SelfConfigured, name + " is " + f);
        }
        assertSame(Feature.TREE, made("SAVANNA_TREE", NoneFeatureConfiguration.INSTANCE).feature());
    }

    @Test
    void aPlantOfAStateIsAPatchOfIt() {
        BlockState fern = Blocks.LARGE_FERN.defaultBlockState();
        ConfiguredFeature<?, ?> f = made("DOUBLE_PLANT", new BlockStateConfiguration(fern));
        RandomPatchConfiguration patch = assertInstanceOf(RandomPatchConfiguration.class, f.config());
        assertEquals(64, patch.tries());
        SimpleBlockConfiguration block = assertInstanceOf(SimpleBlockConfiguration.class, patch.feature().value().feature().value().config());
        assertSame(fern, block.toPlace().getState(net.minecraft.util.RandomSource.create(1), BlockPos.ZERO));
    }

    @Test
    void grassGoesDownToTheGround() {
        DecoratedFeature1171.Config f = assertInstanceOf(DecoratedFeature1171.Config.class, made("GRASS", new BlockStateConfiguration(Blocks.FERN.defaultBlockState())).config());
        assertInstanceOf(HeightmapPlacement.class, f.placement().get(0));
        assertEquals(128, ((RandomPatchConfiguration) f.feature().value().config()).tries());
    }

    @Test
    void aConfiguredFeatureMadeOnTheConstantItselfIsTheGamesFeatureInABiome() {
        @SuppressWarnings({"unchecked", "rawtypes"})
        ConfiguredFeature<?, ?> raw = new ConfiguredFeature(Plants1144.flower("SWAMP_FLOWER"), NoneFeatureConfiguration.INSTANCE);
        assertSame(Feature.FLOWER, Features1171.placed(raw).value().feature().value().feature());
        assertSame(Plants1144.flower("SWAMP_FLOWER"), Plants1144.flower("SWAMP_FLOWER"));
    }

    @Test
    void aModsFlowerFeatureSetsItsFlower() {
        FlowerFeature1144 flowers = new FlowerFeature1144(d -> NoneFeatureConfiguration.INSTANCE) {
            @Override
            public BlockState getRandomFlower(Random random, BlockPos pos) {
                return Blocks.STONE.defaultBlockState();   // stays anywhere, without tags
            }
        };
        Map<BlockPos, BlockState> blocks = new HashMap<>();
        InvocationHandler world = (proxy, method, args) -> switch (method.getName()) {
            case "isEmptyBlock" -> !blocks.containsKey(args[0]);
            case "setBlock" -> {
                blocks.put(((BlockPos) args[0]).immutable(), (BlockState) args[1]);
                yield true;
            }
            default -> InvocationHandler.invokeDefault(proxy, method, args);
        };
        WorldGenLevel level = (WorldGenLevel) Proxy.newProxyInstance(getClass().getClassLoader(), new Class<?>[] {WorldGenLevel.class}, world);
        assertTrue(flowers.place(level, null, new Random(3), new BlockPos(0, 70, 0), (FeatureConfiguration) NoneFeatureConfiguration.INSTANCE));
        assertTrue(blocks.size() > 40 && blocks.keySet().stream().allMatch(p -> Math.abs(p.getX()) <= 7 && Math.abs(p.getY() - 70) <= 3), blocks.toString());
    }
}
