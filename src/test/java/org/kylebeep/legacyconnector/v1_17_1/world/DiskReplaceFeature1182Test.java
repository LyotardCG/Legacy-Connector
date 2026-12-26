package org.kylebeep.legacyconnector.v1_17_1.world;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.lang.reflect.Field;
import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.util.valueproviders.ConstantInt;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.blockpredicates.BlockPredicate;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.DiskConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.RuleBasedBlockStateProvider;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.Fluids;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

/** 1.18.2's disk placed nothing outside water: a mod's ore disks lay on dry meadows without the check. */
class DiskReplaceFeature1182Test {
    @BeforeAll
    static void boot() throws ReflectiveOperationException {
        var dist = net.neoforged.fml.loading.FMLLoader.class.getDeclaredField("dist");
        dist.setAccessible(true);
        if (dist.get(null) == null) dist.set(null, net.neoforged.api.distmarker.Dist.CLIENT);
        if (net.neoforged.fml.loading.LoadingModList.get() == null) {
            net.neoforged.fml.loading.LoadingModList.of(List.of(), List.of(), List.of(), List.of(), Map.of());
        }
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();
    }

    /** Runs the disk with {@code there} at its origin and stone everywhere below; answers the names of the level calls it made. */
    private static List<String> calls(BlockState there, boolean[] placed) {
        BlockPos origin = new BlockPos(0, 64, 0);
        List<String> calls = new ArrayList<>();
        WorldGenLevel level = (WorldGenLevel) Proxy.newProxyInstance(DiskReplaceFeature1182Test.class.getClassLoader(), new Class<?>[] {WorldGenLevel.class}, (p, m, a) -> {
            calls.add(m.getName());
            if (m.getName().equals("getFluidState")) return (a[0].equals(origin) ? there : Blocks.STONE.defaultBlockState()).getFluidState();
            if (m.getName().equals("getBlockState")) return a[0].equals(origin) ? there : Blocks.STONE.defaultBlockState();
            throw new UnsupportedOperationException(m.getName());
        });
        DiskConfiguration config = new DiskConfiguration(RuleBasedBlockStateProvider.simple(Blocks.CLAY), BlockPredicate.matchesBlocks(Blocks.DIRT), ConstantInt.of(2), 1);
        placed[0] = DiskReplaceFeature1182.INSTANCE.place(new FeaturePlaceContext<>(Optional.empty(), level, null, RandomSource.create(1L), origin, config));
        return calls;
    }

    @Test
    void onDryLandItOnlyAsksForTheFluid() {
        boolean[] placed = new boolean[1];
        assertEquals(List.of("getFluidState"), calls(Blocks.AIR.defaultBlockState(), placed));
        assertFalse(placed[0]);
        assertEquals(List.of("getFluidState"), calls(Blocks.LAVA.defaultBlockState(), placed));
    }

    @Test
    void inWaterTheGamesDiskRuns() throws ReflectiveOperationException {
        // no tags are bound in a unit test
        Holder.Reference<Fluid> water = Fluids.WATER.builtInRegistryHolder();
        Field tags = Holder.Reference.class.getDeclaredField("tags");
        tags.setAccessible(true);
        Object before = tags.get(water);
        List<String> calls;
        try {
            tags.set(water, Set.of(FluidTags.WATER));
            calls = calls(Blocks.WATER.defaultBlockState(), new boolean[1]);
        } finally {
            tags.set(water, before);
        }
        // radius 2: 13 columns, three blocks each
        assertEquals(39, calls.stream().filter(c -> c.equals("getBlockState")).count(), calls.toString());
    }
}
